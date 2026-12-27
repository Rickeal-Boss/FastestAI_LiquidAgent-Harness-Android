package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.internal.recordLayer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 覆盖层背景深度模糊（2026-09-27 用户需求；同日二次迭代为「缩略图管线」）。
 *
 * ## 需求原文与落点
 *
 * 「覆盖层打开时都需要把除了覆盖层以外的**整个背景**完全加入深度模糊（**随动画逐渐加强度**）」
 * —— 用户给的三个实例是：会话抽屉（本地工作区）、对话框（添加附件）、推理参数面板。
 * 追加反馈：「更多级别的过渡」（也可直接使用**非常多级缩略图播放**以提高性能）。
 *
 * ## 为什么要一个「共享状态 + 修饰符」而不是各自为政
 *
 * 三类覆盖层的**宿主层级完全不同**，不能用同一处代码一刀切：
 *
 * | 覆盖层 | 与「要模糊的那块背景」的关系 | 模糊施加点 |
 * |---|---|---|
 * | 会话抽屉 | `ModalNavigationDrawer` 的 `drawerContent`，是 body 的**兄弟** | 外壳 body（[OverlayBlurScope.SHELL]） |
 * | 对话框 | **独立窗口**（`androidx.compose.ui.window.Dialog`），压在整个应用之上 | 外壳 body（[OverlayBlurScope.SHELL]） |
 * | 推理参数面板 | 活在 `ChatScreen` 里、**在 NavHost 内部**（是 NavHost 的孩子） | 本屏 `GlassScaffold`（[OverlayBlurScope.PANEL]） |
 *
 * 关键约束：**Compose 里没有「反模糊」** —— 一旦父节点挂了 `RenderEffect`，子树全部跟着糊，
 * 没法在子节点上把它撤销。所以施加点必须选在「覆盖层刚好在它外面（绘制序在其后）」的那一层：
 *  - 抽屉与对话框都在 NavHost **外面/之上** ⇒ 模糊整个 `MainShell` body 是安全的；
 *  - 参数面板在 NavHost **里面** ⇒ 外壳那层模糊会把它自己也糊掉，只能由 `ChatScreen`
 *    模糊自己的 `GlassScaffold`（面板是它的兄弟节点，绘制序在后 ⇒ 不被糊），
 *    同时**单独**通知外壳把底部页签条也糊上（否则会剩一条清晰的玻璃页签浮在糊背景上，
 *    与本需求「整个背景」矛盾 —— 页签是 NavHost 的兄弟、在 ChatScreen 管辖范围之外）。
 *
 * ## 强度「随动画逐渐加强度」怎么来
 *
 * 两条路，按覆盖层的动画宿主选：
 *  - **抽屉**：直接把抽屉自身的位移映射成进度（`drawerState.currentOffset`），**完全跟手**，
 *    拖拽 / 开合动画全程逐帧同步，比任何自绘动画都准；
 *  - **对话框 / 面板**：由 [rememberOverlayBlurProgress] 起一个弹簧，
 *    在覆盖层出现 / 消失时驱动 0→1 / 1→0（规格与覆盖层自身进出场弹簧同源
 *    `LocalLiquidMotion`，所以观感是同一步调）。
 *
 * ## 缩略图管线（为什么 + 取舍）
 *
 * 旧实现把 `BlurEffect` 直接挂在目标节点的全屏 `graphicsLayer` 上：高斯成本 ∝ 半径 × 面积，
 * 每改一次半径就是一次**全屏**离屏重建，所以只能把半径量化到粗台阶（约 10 级），
 * 级跳肉眼可辨 —— 这正是用户追加反馈要改的两件事。
 *
 * 新管线：**降采样捕获一次 + 缩小空间里做廉价逐帧模糊 + 放大铺回**。
 *  - 面积比 scale²（256px 上限、夹在 1/16..1/4，典型手机宽 1080px ⇒ scale≈0.24，
 *    缩略图面积约为全屏的 1/18）—— 高斯在这么小的空间里逐帧重做也近乎免费，
 *    于是半径可以**逐帧连续**变化，0.25px 台阶换算回屏幕空间 ≈ 1px（@3x ≈ 0.35dp），
 *    20dp 满量程约 55~60 级过渡，级跳不可辨（用户要的「更多级别」）；
 *  - 附带第二重收益：p 超过「覆盖阈值」（见 [coverThresholdOf]）后缩略图完全盖住内容，
 *    可以**跳过一次全量内容绘制**（深度模糊下背景本来就糊到看不清细节，放大后的
 *    缩略图与真模糊视觉等价）—— 这条是逐帧成本的大头，W89 真机实测它值 ~17ms/帧；
 *  - **取舍（用户提案的既定语义）**：捕获的是**激活瞬间的静态背景** —— 覆盖层开着期间
 *    背景内容变化（如流式输出）不重录；p 回 0 作废捕获标记，下次激活重新捕获。
 *
 * ## 性能纪律（本文件最重要的部分）
 *
 * 1. **进度只在 draw 阶段读**（`drawWithContent {}` 的 block），绝不在组合期读 ——
 *    否则每帧都会重组 `MainShell`（连带 NavHost 与整屏）。这正是 `LiquidAgentApp` 里
 *    `DrawerBackHandler` 的 KDoc 记着的那类事故（在 MainShell 里读抽屉派生状态 ⇒
 *    每帧重组整屏）；这里把读取**下沉到 draw 阶段**，同类需求一律照此办理。
 *    （该符号在 `app` 模块，本文件在 `core-design` 不依赖它 ⇒ 写成文字引用而非 KDoc 链接。）
 * 2. **进度为 0 时零成本** —— `renderEffect = null`、不画缩略图，只多一个空跑的 draw block。
 * 3. **同一像素值复用同一个 `BlurEffect` 实例**（RenderEffect 是引用比较，每帧新建
 *    「数值相同」的实例会触发图层重建）。缓存与「已捕获尺寸」都住在 `remember` 的
 *    [ThumbPipelineCache] 里而不是 lambda 捕获的 `var`：draw block 的闭包随重组重建，
 *    跨帧状态必须由 remember 承载（上一轮审查明确的纪律）。
 *    ⚠️ 在仓记载（`DrawBackdropModifier`）：手动 create/remember 的图层改 renderEffect
 *    **不会自动触发重绘** —— 本设计不依赖它：重绘由 draw block 里的 `progress()` 读取驱动
 *    （p 每变一次 draw block 重跑、renderEffect 随之重设），因果闭环。
 * 4. 受 [GlassConfig.enableBackdropBlur] 总闸门控 —— 它与玻璃背景模糊是同一类开销
 *    （设置页「背景模糊」就是为这类开销准备的开关），关掉后覆盖层只剩 scrim 压暗。
 */
enum class OverlayBlurScope {
    /**
     * 覆盖层在**外壳 body 之外**（抽屉 / 独立窗口对话框）⇒ 模糊整个 `MainShell` body
     * （NavHost + 悬浮页签一起糊）。
     */
    SHELL,

    /**
     * 覆盖层在 **NavHost 内部**（`ChatParamsSheet`）⇒ 由覆盖层所在屏自己模糊自己的
     * `GlassScaffold`；外壳只补一轮「仅悬浮页签」的模糊。
     */
    PANEL,
}

/**
 * 覆盖层模糊的**占用登记表**。
 *
 * 一个覆盖层可能在壳层任意深度被 `LiquidDialog` 拉起（14 个调用点），也可能在别的窗口
 * （Dialog 的独立窗口）里 —— 它们没法通过参数把「我开了」传给 `MainShell`，
 * 只能共用一个状态对象（经 [LocalOverlayBlurState] 下发；`Dialog` 是子组合，
 * `CompositionLocal` 会照常继承进来）。
 *
 * 用**登记表**而不是一个 `Boolean`：对话框可能叠对话框、面板与对话框可能同时在，
 * 用计数语义（占位集合）才能保证「谁先释放都不会误清」。
 * 释放一律挂在 `DisposableEffect` 的 `onDispose` 上，覆盖层离开组合即自动归还 ——
 * 不留「卡在模糊」的僵尸状态。
 *
 * 读这两个派生值会订阅整张表（[mutableStateMapOf]），但**只在 draw 阶段的 lambda 里读**
 * （见 [rememberOverlayBlurProgress] 的用法），所以订阅触发的只是绘制失效，不是重组。
 */
@Stable
class OverlayBlurState {
    private val holders = mutableStateMapOf<Any, OverlayBlurScope>()

    /** 是否有 [OverlayBlurScope.SHELL] 级覆盖层占用（对话框 / 抽屉）。 */
    val shellActive: Boolean
        get() = holders.containsValue(OverlayBlurScope.SHELL)

    /**
     * 登记一个覆盖层。 [owner] 用 `remember { Any() }` 的令牌（身份比较，天然唯一）。
     * 重复登记同一 owner 幂等（覆盖 scope）。
     */
    fun acquire(owner: Any, scope: OverlayBlurScope) {
        holders[owner] = scope
    }

    /** 归还。未登记过的 owner 调用无副作用（可安全地「先释放再检查」）。 */
    fun release(owner: Any) {
        holders.remove(owner)
    }
}

/**
 * 覆盖层模糊状态的下发点。默认值是**无人消费的孤儿实例** ——
 * 没有 provider 时（Compose 预览 / 单测 / 首启闸门内部的对话框）覆盖层照常登记，
 * 只是没有任何节点去读它，零副作用。真正的 provider 在 `MainShell` 之上。
 */
val LocalOverlayBlurState: ProvidableCompositionLocal<OverlayBlurState> =
    staticCompositionLocalOf { OverlayBlurState() }

/**
 * 把「覆盖层开着没有」变成一条可喂给 [Modifier.overlayBackdropBlur] 的进度曲线（0..1）。
 *
 * 返回的是 **lambda 而不是 Float**：调用点把它塞进 draw block，
 * 于是弹簧每帧的变化只失效绘制，**不会重组外壳**（`animateFloatAsState` 会把值读回组合期，
 * 在这个量级的节点上是不可接受的 —— 见 `MainShell` 里 `DrawerBackHandler` 的同类记载）。
 *
 * [active] 也刻意是 lambda：`snapshotFlow` 在协程里读它，`MainShell` 连
 * 「覆盖层开了」这件事都不会因订阅而重组。
 *
 * [GlassConfig.reduceMotion] 打开时直接 `snapTo` —— 减少动效的用户要的是「立刻到位」，
 * 而不是「慢慢糊上来」。
 *
 * @param enabled false 时**不起协程**（归零后直接 return）：关掉「背景模糊」总闸后没有
 *   节点消费进度，让弹簧空转纯属白烧 CPU；开关翻回 true 时 LaunchedEffect 重启、从 0 起算。
 */
@Composable
fun rememberOverlayBlurProgress(
    active: () -> Boolean,
    enabled: Boolean = true,
): () -> Float {
    val motion = LocalLiquidMotion.current
    val reduceMotion = LocalGlassConfig.current.reduceMotion
    val anim = remember { Animatable(0f) }
    val currentActive by rememberUpdatedState(active)
    LaunchedEffect(motion, reduceMotion, enabled) {
        if (!enabled) {
            // 总闸关闭：归零 + 不订阅（否则弹簧会在无人消费的情况下每帧跑）。
            anim.snapTo(0f)
            return@LaunchedEffect
        }
        snapshotFlow { currentActive() }
            .distinctUntilChanged()
            .collect { open ->
                val target = if (open) 1f else 0f
                if (reduceMotion) {
                    anim.snapTo(target)
                } else {
                    // 与 LiquidDialog / LiquidBottomTabs 同一套弹簧规格（LocalLiquidMotion），
                    // 所以模糊的渐强与覆盖层自身的进出场是同一步调。
                    anim.animateTo(target, LiquidMotion.floatSpring(motion))
                }
            }
    }
    return remember(anim) { { anim.value } }
}

/**
 * 缩略图最大宽度（px）。全屏宽被压到不超过它（同时夹在 1/16..1/4 缩放比内）：
 * ≤256px 宽的图层做高斯在低端机也是亚毫秒级，这是「逐帧连续改半径」的成本前提。
 */
private const val THUMB_MAX_WIDTH_PX = 256f

/**
 * 缩略图空间的模糊量化台阶（px）。0.25px 在缩略图空间经 1/scale 放大后 ≈ 屏幕空间 1px
 * （宽 1080px 手机 scale≈0.24；@3x ≈ 0.35dp），20dp 满量程约 55~60 级过渡 ——
 * 旧全屏管线的 2dp 台阶只有 ~10 级且级跳可见。
 * 量化只用于 [BlurEffect] 实例复用（引用比较省重建），级差本身已不可辨。
 */
private const val THUMB_BLUR_STEP_PX = 0.25f

/**
 * 「缩略图完全盖住内容」的进度阈值**上限/下限**（见 [coverThresholdOf]）。
 * 推导给出的是连续值，夹在区间内只防两个退化：半径极小时阈值趋近 1（等于永不覆盖）、
 * 半径极大时阈值趋近 0（覆盖得太早，交叉淡入的两端差异变大）。
 */
private const val COVER_FROM_MIN = 0.03f
private const val COVER_FROM_MAX = 0.35f

/**
 * 交叉淡入结束、缩略图开始**完全替代**内容的进度阈值。
 *
 * ## 为什么必须有这条曲线（W89 真机实测）
 *
 * 旧实现在 `p < 1` 的整个区间里既 `drawContent()` 又叠一层 `alpha = p` 的缩略图。
 * 两个后果，一个观感、一个性能：
 *  - **观感**：`p = 0.5` 时是「50% 清晰 + 50% 模糊」的双重曝光，读者看到的是
 *    幽灵重影而不是"逐渐糊"；再往后清晰层淡出，中间会有一段被读成"强度突变"。
 *  - **性能**（真机 `dumpsys gfxinfo`，10s 慢拖参数面板）：
 *    `Total frames 764 / Janky 741 (96.99%) / 50th 36ms`。同一手势把
 *    「背景模糊」总闸关掉后是 `950 / 16 (1.68%) / 19ms` ⇒ **每帧多付 ~17ms**，
 *    全部花在 `drawContent()` 上：它让整棵子树（壁纸 layerBackdrop 全屏离屏录制 +
 *    每个玻璃节点的 backdrop 采样）逐帧重画，而缩略图管线本来的意义恰恰是
 *    "不用再画内容"。
 *
 * ## 阈值怎么定
 *
 * 交叉淡入只在 `p ∈ [0, coverFrom]` 内做，之后 `alpha = 1`、不再 `drawContent()`。
 * `coverFrom` 取「模糊半径正好等于缩略图**降采样自身**的软化量」的那个点：
 * 双线性放大 1/scale 倍的分辨率损失 ≈ `0.5/scale` 屏幕 px，取 2 倍作为"已可辨"的界，
 * 于是 `coverFrom = (1/scale) / radiusPx`。默认 20dp @3x = 60px、scale≈0.237 ⇒ ≈0.070。
 * 物理含义：**交叉淡入的两端（清晰 vs 该半径下的模糊）在视觉上已经等价**，
 * 所以切换点本身不可辨；半径调大时阈值自动变小（大半径下更早覆盖），
 * 半径调小时阈值自动变大（小半径下更晚覆盖），不需要按档位手调。
 */
internal fun coverThresholdOf(scale: Float, radiusPx: Float): Float {
    if (radiusPx <= 0f || scale <= 0f) return COVER_FROM_MAX
    return ((1f / scale) / radiusPx).coerceIn(COVER_FROM_MIN, COVER_FROM_MAX)
}

/**
 * 缩略图的不透明度：`p ∈ [0, coverFrom]` 上做 smoothstep 淡入，之后恒为 1。
 *
 * 抽成纯函数是为了能被 JVM 单测钉住三条性质（[OverlayBlurMathTest]）：
 * 端点精确（p=0 ⇒ 0、p≥coverFrom ⇒ 1）、区间内单调不减、`coverFrom ≤ 0` 时退化安全。
 * 这三条任一被改坏，表现都是"背景在某个进度上闪一下"——**没有任何报错**，
 * 只能靠单测拦住。
 */
internal fun thumbnailCoverAlpha(p: Float, coverFrom: Float): Float {
    if (coverFrom <= 0f) return 1f
    val t = (p / coverFrom).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * 顶栏条带的前景是否要在缩略图之上重绘（W132 / D 线修复点）。
 *
 * 根因：缩略图管线在 `cover == 1`（覆盖阈值之上）跳过 `drawContent()`，改画**激活瞬间
 * 的静态首帧**。顶栏三段 `drawerReveal` 的 graphicsLayer 虽然每帧现读消隐进度，但
 * 它们活在被跳过的子树里 —— 于是消隐被冻结在首帧，永远看不见。修复是覆盖分支之后
 * 把「顶栏条带」那一小条 `drawContent()` 重画一次（[Modifier.overlayBackdropBlur] 内
 * 的 clipRect 分支），让这条带内的 `drawerReveal` 按当前进度重绘。
 *
 * 三个判据各自堵一类回归（纯函数，JVM 可测，见 OverlayBlurMathTest）：
 *  - [hasDrawerReveal]：宿主未下发抽屉消隐通道（无 provider）⇒ 原序零改动；
 *  - [reveal]：`LocalDrawerRevealProgress` 闭包值（draw 阶段现读）。**> 0 才重绘** ——
 *    这是区分「抽屉驱动」与「对话框/面板驱动」的关键：本 modifier 的 progress 取
 *    `max(drawerBlurProgress, shellBlurProgress)`，抽屉没动而对话框弹出时 reveal==0，
 *    若仍重绘顶栏就会把**清晰玻璃浮在糊背景上**（与「整背景一起糊」语义冲突的同型回归，
 *    也是 W89 那 ~17ms/帧 优化要省的那次 drawContent）。真机上抽屉通道恒非 null，
 *    只有本条件能在对话框场景精确关掉前景分支；
 *  - [cover]：**>= 1f 才重绘**。`cover == 1` 恰是原路径 `if (cover < 1f) drawContent()`
 *    被跳过的时刻（缩略图已满格）；`cover ∈ (0,1)` 时原路径已画过顶栏，再补绘 = 双重叠画。
 *
 * 缺陷锚点：`cover == 1` 且 `reveal > 0` 时必须重绘（被冻结的正是这一刻）；任何把条件
 * 写成 `cover < 1` 的实现都会让修复失效，首条断言必红。判据刻意**不钉具体 coverFrom
 * 数值**（0.07 / 0.21 的阈值口径有设备争议），只钉「覆盖后仍重绘」的结构性事实。
 */
internal fun foregroundRepaintEnabled(
    hasDrawerReveal: Boolean,
    reveal: Float,
    cover: Float,
): Boolean = hasDrawerReveal && reveal > 0f && cover >= 1f

/**
 * 顶栏重绘条带在 `topBarHeight` 与状态栏之外的纵向余量（dp）。
 *
 * 覆盖 `GlassTopBar` 的 `padding(vertical = 6.dp)`（上下各 6dp）与液体玻璃折射/阴影的
 * 少量外溢。宁可多画几 dp（clipRect 内多画的仍是本节点子树，语义无损、只是条带略宽），
 * 不可少画（少画会在条带底缘留一条没被消隐的清晰线）。
 */
private const val TOP_BAR_BAND_EXTRA_DP = 12f

/**
 * 条带底缘**渐隐区**高度（dp，W134 P2-1）。
 *
 * W133 真机像素实测：`clipRect` 硬切在条带底缘留一条 5px 清晰亮带（条带内清晰页面底色
 * ≈(213,209,198)，条带外糊化缩略图 ≈202，台阶 Δ≈6.8~20）—— 条带重绘的是整个子树
 * （含列表背景），底缘从「清晰」硬切到「缩略图」必出亮线。修复：条带最下方这段高度
 * 内让清晰内容**线性让位**给缩略图（[bandFadeAlpha]），底缘无硬切。
 */
internal const val TOP_BAR_BAND_FADE_DP = 12f

/**
 * 条带底缘渐隐 alpha（W134 P2-1）：y 从渐隐区顶（=1，全清晰）到底（=0，完全让位给
 * 缩略图）线性衰减。抽成纯函数供 JVM 钉端点/单调/退化（[OverlayBlurMathTest]）。
 * W135：生产实现 [repaintTopBarBand] 直接消费本函数算渐隐色阶（不再另写一份）。
 */
internal fun bandFadeAlpha(y: Float, fadeTopPx: Float, bandBottomPx: Float): Float {
    if (bandBottomPx <= fadeTopPx) return 0f
    return ((bandBottomPx - y) / (bandBottomPx - fadeTopPx)).coerceIn(0f, 1f)
}

/**
 * 渐隐梯度的三段色标（W135 P2-1 生产接线）：[0, fadeTop/bandBottom, 1]；退化
 * （渐隐区覆盖整条带）时返回中性三段，alpha 由 [bandFadeAlpha] 全判 0。
 */
internal fun bandFadeStops(fadeTopPx: Float, bandBottomPx: Float): List<Float> {
    if (bandBottomPx <= 0f || fadeTopPx >= bandBottomPx) return listOf(0f, 0.5f, 1f)
    if (fadeTopPx <= 0f) return listOf(0f, 0.001f, 1f)
    return listOf(0f, (fadeTopPx / bandBottomPx).coerceIn(0f, 1f), 1f)
}

/**
 * [Modifier.overlayBackdropBlur] 的跨帧状态。draw block 的闭包随重组重建，
 * 「已捕获尺寸」与 BlurEffect 实例缓存必须住在 remember 的对象里才跨得住帧。
 */
private class ThumbPipelineCache {
    /** 最近一次捕获时缩略图的尺寸；null = 尚未捕获（或已因进度归零作废）。 */
    var capturedSize: IntSize? = null

    /** 最近一次赋给 [cachedEffect] 的缩略图空间半径（px），NaN = 尚未建过实例。 */
    var lastThumbRadiusPx: Float = Float.NaN

    /** 同一像素半径复用的同一个 BlurEffect 实例（RenderEffect 是引用比较）。 */
    var cachedEffect: RenderEffect? = null
}

/**
 * 给节点挂上「覆盖层背景深度模糊」（缩略图管线版，见文件 KDoc「缩略图管线」一节）。
 *
 * **为什么不用 `Modifier.blur`**：它的半径是普通参数，改一次半径要重走组合；
 * 而本需求要求半径逐帧随动画变化。`drawWithContent {}` 的 block 在 **draw 阶段**执行，
 * 状态读在里面的失效范围只有绘制本身 —— 这是「逐帧动画 + 零重组」的唯一写法。
 *
 * **为什么不再把 `BlurEffect` 挂在全屏 `graphicsLayer` 上**：全屏高斯每改一次半径
 * 就是全屏离屏重建，只能粗台阶量化（级跳可见）。新管线改为：draw 阶段把内容
 * 降采样录制进 [rememberGraphicsLayer] 的缩略图层（激活期内仅捕获一次），
 * 在缩略图上做廉价逐帧模糊，再放大铺回 —— 半径逐帧连续、成本可忽略，
 * 且 p 超过覆盖阈值后连全量内容绘制一起省掉（见 [coverThresholdOf]）。
 *
 * @param progress 0..1 的模糊强度，**只能在 draw 阶段读**（lambda 每次执行都在 draw 阶段）。
 *   0 表示不挂 RenderEffect、不录缩略图（零成本）。
 * @param radius 强度 1 时的模糊半径（dp，屏幕空间）。来自 [GlassConfig.overlayBlurRadius]。
 * @param enabled false 时**完全不挂这个修饰符**（不是「挂一个 0 半径的」）——
 *   设置页关掉「背景模糊」时连 draw block 一起省掉。
 */
@Composable
fun Modifier.overlayBackdropBlur(
    progress: () -> Float,
    radius: Dp,
    enabled: Boolean = true,
): Modifier {
    if (!enabled || radius.value <= 0f) return this
    // 生命周期由 remember 机制自管，不手动 release（在仓先例：liquid/backdrops/LayerBackdrop.kt
    // 的 rememberLayerBackdrop 默认参数用法）。
    val thumbLayer = rememberGraphicsLayer()
    val cache = remember { ThumbPipelineCache() }
    val bandMask = remember { BandMaskCache() }
    // W132 / D 线：组合期取抽屉消隐 provider 引用（被 remember 在 state 上，非逐帧值 ⇒
    // 读引用不重组外壳）；真正的进度在 draw 阶段现读。顶栏条带高度同为静态量，组合期
    // 现算一次，不在 draw 阶段反复求。状态栏高用 WindowInsets 现算，勿硬编码 px。
    val revealProvider = LocalDrawerRevealProgress.current
    val hasDrawerReveal = revealProvider != null
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density)
    val topBarBandPx = statusBarPx + with(density) {
        (LocalGlassTokens.current.topBarHeight + TOP_BAR_BAND_EXTRA_DP.dp).toPx()
    }
    return this.drawWithContent {
        val p = progress().coerceIn(0f, 1f)
        if (p <= 0f) {
            // 归零即零成本：摘掉效果，并作废「已捕获」标记 —— 下次激活重新捕获
            // 激活瞬间的静态背景（激活期背景变化不重录是既定取舍，见文件 KDoc）。
            thumbLayer.renderEffect = null
            cache.capturedSize = null
            drawContent()
            return@drawWithContent
        }
        if (size.width <= 0f) {
            // 首帧尚未布局：没有可降采样的尺寸，先照常画内容。
            drawContent()
            return@drawWithContent
        }
        val scale = (THUMB_MAX_WIDTH_PX / size.width).coerceIn(1f / 16f, 1f / 4f)
        // 尺寸必须 ceil 不能 floor（审查 P1-1）：铺回按 1/scale 放大，floor 的
        // ceil(w·s)/s ≤ w 会在右/底各欠 ~1/scale px（1080px 宽下 ≈4px）——p≥1 时
        // 那是一条没被糊住的清晰内容条，与「缩略图完全盖住内容」矛盾；ceil 后
        // 覆盖 ≥ w，多出的 ≤1/scale px 溢出节点边界（全屏场景即屏外），无害。
        val thumbSize = IntSize(
            ceil(size.width * scale).toInt().coerceAtLeast(1),
            ceil(size.height * scale).toInt().coerceAtLeast(1),
        )
        if (cache.capturedSize != thumbSize) {
            recordLayer(
                density = drawContext.density,
                layer = thumbLayer,
                size = thumbSize,
            ) {
                // 这里的 drawContent() 调用的是**外层 ContentDrawScope 的**，必须写
                // `this@drawWithContent.` 显式限定：recordLayer 的 block receiver 和
                // scale 的 lambda receiver 都是 DrawScope（带 @DrawScopeMarker DSL 标记），
                // Kotlin 禁止在标记过的内层接收者作用域里**隐式**访问外层接收者的成员
                //（CI 编译错 "cannot be called in this context with an implicit receiver"），
                // 显式限定即合法。机制上 record 内部共享同一个 drawContext（LayerRecorder
                // 手动换 density 正是这一事实的注脚），所以外层的 drawContent 会在 record
                // 画布上重放。同款在仓先例：LayerBackdropModifier 的 LayerBackdropNode.draw()
                // 同一 draw pass 里先 drawContent() 再经 backdrop.onDraw(this@draw) 二次调用。
                scale(scale, scale, Offset.Zero) { this@drawWithContent.drawContent() }
            }
            cache.capturedSize = thumbSize
        }
        // 屏幕空间期望半径 R_screen = p * radius；缩略图空间 R_thumb = R_screen * scale。
        // 缩略图上 0.25px 台阶放大回屏幕 ≈ 0.7dp，级差不可辨，却让 BlurEffect 实例可复用。
        val steppedThumbRadiusPx =
            (p * radius.toPx() * scale / THUMB_BLUR_STEP_PX).roundToInt() * THUMB_BLUR_STEP_PX
        if (steppedThumbRadiusPx != cache.lastThumbRadiusPx) {
            cache.lastThumbRadiusPx = steppedThumbRadiusPx
            cache.cachedEffect = if (steppedThumbRadiusPx <= 0f) {
                null
            } else {
                // TileMode.Clamp：图层被模糊到边缘时按边缘像素外推，
                // 不会出现「四周一圈半透明」的脏边（与 liquid/effects/Blur.kt 同口径）。
                BlurEffect(null, steppedThumbRadiusPx, steppedThumbRadiusPx, TileMode.Clamp)
            }
        }
        thumbLayer.renderEffect = cache.cachedEffect
        // ── 覆盖曲线（W89，见 coverThresholdOf 的推导）────────────────────────
        // p < coverFrom：内容照画，缩略图按 smoothstep 淡入（这一段是"清晰→该半径下的
        //   模糊"，两端视觉等价，所以淡入本身不可辨）；
        // p ≥ coverFrom：**不再 drawContent()** —— 缩略图完全盖住内容，每帧只剩
        //   "256px 图层做一次高斯 + 放大铺回"，这是本管线省掉那 17ms 的唯一开关。
        val coverFrom = coverThresholdOf(scale, radius.toPx())
        val cover = thumbnailCoverAlpha(p, coverFrom)
        thumbLayer.alpha = cover
        if (cover < 1f) drawContent()
        if (cover > 0f) {
            withTransform({ scale(1f / scale, 1f / scale, Offset.Zero) }) {
                drawLayer(thumbLayer)
            }
        }
        // ── 顶栏条带前景重绘（W132 / D 线；W134 P2-1 底缘渐隐）────────────────
        // 缩略图盖在内容之上后，顶栏三段的 drawerReveal 仍活在被跳过的子树里、被冻结
        // 在首帧。把顶栏那一条带**在缩略图之上**重画一次，drawerReveal 的 graphicsLayer
        // 会在这次 drawContent() 里现读消隐进度 ⇒ 消隐重新可见。clipRect 把代价与副作用
        // 限制在状态栏+顶栏那一条（对话框驱动时 reveal==0 关掉本分支，守 W89 全屏优化）。
        // reveal 在 draw 阶段现读（progress() 同款纪律，不触发重组）；用它精确区分
        // 「抽屉驱动」与「对话框/面板驱动」—— 后者不能把清晰顶栏画到糊背景上。
        // W134 P2-1：条带内是清晰子树、条带外是糊化缩略图，底缘硬切出 5px 亮带（真机
        // 实测 Δ≈6.8~20）⇒ 底部 12dp 渐隐让位（repaintTopBarBand）。整条带仍是
        // 一次 drawContent() 重放（次数与旧实现持平），只多一层条带大小的离屏合成。
        val reveal = revealProvider?.invoke() ?: 0f
        if (foregroundRepaintEnabled(hasDrawerReveal, reveal, cover)) {
            val fadePx = with(density) { TOP_BAR_BAND_FADE_DP.dp.toPx() }
            repaintTopBarBand(bandMask, topBarBandPx, fadePx)
        }
    }
}

/**
 * 顶栏条带前景重绘（W132 / D 线；W134 P2-1 底缘渐隐版）。
 *
 * 条带内容画进一层离屏层后叠纵向梯度 DST_IN 掩码：渐隐区上方全清晰、最下方
 * [TOP_BAR_BAND_FADE_DP] 线性让位给已铺好的缩略图 —— 底缘无硬切亮线。必须显式
 * `this@repaintTopBarBand.drawContent()`：clipRect 的 lambda receiver 是 DrawScope
 * （带 @DrawScopeMarker），隐式访问外层 ContentDrawScope 成员会编译失败（同
 * recordLayer 处口径）。
 */
/**
 * W196：顶栏条带渐隐掩码的复用槽 —— `Paint` + `LinearGradientShader` + 3 个色标此前每帧重建
 *（抽屉跟手 / 对话框弹簧期间逐帧 drawWithContent）。键 =（条带高, 渐隐高），命中即复用同一掩码与
 * saveLayer 空 Paint；未命中才新建（尺寸变化 / 首次）。
 */
private class BandMaskCache {
    var key: Pair<Float, Float>? = null
    var mask: Paint? = null
    val layerPaint: Paint = Paint()
}

private fun ContentDrawScope.repaintTopBarBand(cache: BandMaskCache, topBarBandPx: Float, fadePx: Float) {
    val fadeTop = (topBarBandPx - fadePx).coerceAtLeast(0f)
    val key = topBarBandPx to fadePx
    val mask = cache.mask?.takeIf { cache.key == key } ?: Paint().apply {
        // W135 P2-2：色标/色阶全由同源纯函数生成 —— 改渐隐实现（色序 / DstIn / 色标）
        // 必先改 bandFadeAlpha·bandFadeStops（OverlayBlurMathTest 钉住本区间形态）。
        shader = LinearGradientShader(
            from = Offset(0f, 0f),
            to = Offset(0f, topBarBandPx),
            colors = listOf(
                Color.Black.copy(alpha = bandFadeAlpha(0f, fadeTop, topBarBandPx)),
                Color.Black.copy(alpha = bandFadeAlpha(fadeTop, fadeTop, topBarBandPx)),
                Color.Black.copy(alpha = bandFadeAlpha(topBarBandPx, fadeTop, topBarBandPx)),
            ),
            colorStops = bandFadeStops(fadeTop, topBarBandPx),
            tileMode = TileMode.Clamp,
        )
        blendMode = BlendMode.DstIn
    }.also { cache.key = key; cache.mask = it }
    drawIntoCanvas { canvas ->
        val bounds = Rect(0f, 0f, size.width, topBarBandPx)
        canvas.saveLayer(bounds, cache.layerPaint)
        clipRect(left = 0f, top = 0f, right = size.width, bottom = topBarBandPx) {
            this@repaintTopBarBand.drawContent()
        }
        canvas.drawRect(bounds, mask)
        canvas.restore()
    }
}
