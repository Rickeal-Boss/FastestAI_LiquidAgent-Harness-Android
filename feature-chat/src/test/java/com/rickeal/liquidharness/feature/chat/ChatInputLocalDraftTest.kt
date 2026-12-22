package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W144-F2 打字性能判据：输入栏打字本地态（每键不写 VM）。
 *
 * 根因：draft 持有在 ChatUiState（VM 级 StateFlow），每键 `state.copy(input = text)` ⇒
 * ChatScreen 整页重组（消息列表 / 顶栏 / 状态行 / 输入栏全部重执行）—— 真机打字 p90
 * 27-36ms 的主因（W143-ⓒ-1「玻璃 offscreen 重合成」定性被 W144-F1 证伪：effectsKey +
 * effectOutput 缓存生效后 p90 不降，归因转向重组面）。
 *
 * 修复 = ChatInputBar 内部本地态：打字 0 次 VM 写；VM 只在发送 / 失焦时同步；外部回填
 * （skill 选中 / 会话切换 / 恢复默认）经 draft 跟随。本件钉本地态三件套 + 同步时机 +
 * 本地 canSend 派生纯函数。
 */
class ChatInputLocalDraftTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ChatInputBar.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    /** 跨模块源码读：候选含仓根与模块相对两种 cwd 口径（不因工作目录不同静默跳过）。 */
    private fun readRepoFile(rel: String): String {
        val candidates = listOf(rel, "../$rel")
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "$rel 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun typingKeptInLocalState() {
        // 核心行为：BasicTextField 的 value/onValueChange 必须接本地 text（不接 VM draft）。
        val source = readSource()
        assertTrue(
            source.contains("var text by rememberSaveable(inputEpoch) { mutableStateOf(draft) }"),
            "必须有本地打字态 text = rememberSaveable(inputEpoch)（直连 VM draft = 每键整页重组必红；" +
                "W153：普通 remember 在旋转/切页签重建后丢草稿必红；空→空重置须刷新本地态）",
        )
        val tfIdx = source.indexOf("BasicTextField(")
        assertTrue(tfIdx > 0, "BasicTextField 必须存在")
        val tfEnd = source.indexOf(")", tfIdx)
        val tf = source.substring(tfIdx, tfEnd)
        assertTrue(tf.contains("value = text"), "BasicTextField.value 必须接本地 text")
        assertTrue(
            tf.contains("onValueChange = { text = it }"),
            "onValueChange 必须只写本地 text（写 onDraftChange = 每键 VM copy 必红）",
        )
    }

    @Test
    fun draftBackfillFollowsExternalChanges() {
        // 外部回填（skill 选中 / 会话切换 / 恢复默认）：draft 变 → 本地跟随。
        val source = readSource()
        val le = source.indexOf("LaunchedEffect(draft, inputEpoch)")
        assertTrue(le > 0, "必须有 LaunchedEffect(draft, inputEpoch) 回填（空→空重置也须重启）")
        val nextFn = source.indexOf("LaunchedEffect(", le + 10)
        val body = source.substring(le, if (nextFn > le) nextFn else source.length)
        assertTrue(body.contains("text = draft"), "draft 变化必须回写本地 text（外部回填断档必红）")
    }

    @Test
    fun focusLossSyncsVm() {
        // 失焦同步：打字未发送就切会话时，草稿经失焦写回 VM（否则 VM 里是旧值）。
        val source = readSource()
        assertTrue(
            source.contains("collectIsFocusedAsState"),
            "必须监听输入框聚焦态（无失焦同步 = 切会话丢草稿）",
        )
        val le = source.indexOf("LaunchedEffect(inputFocused)")
        assertTrue(le > 0, "必须有失焦同步 LaunchedEffect")
        val nextFn = source.indexOf("LaunchedEffect(", le + 10)
        val body = source.substring(le, if (nextFn > le) nextFn else source.length)
        assertTrue(
            body.contains("onDraftChange(text)"),
            "失焦且 text != latestDraft 必须写回 VM（删 = 草稿丢失必红）",
        )
    }

    @Test
    fun sendSyncsVmBeforeSend() {
        // 发送同步：onSend 前先把本地 text 写 VM（state.update 同帧生效，onSend 读到新草稿）。
        val source = readSource()
        val sb = source.indexOf("SendButton(")
        assertTrue(sb > 0, "SendButton 必须存在")
        val nextFn = source.indexOf("private fun", sb)
        val body = source.substring(sb, if (nextFn > sb) nextFn else source.length)
        assertTrue(
            body.contains("if (text != latestDraft) onDraftChange(text)"),
            "发送前必须同步本地 text 到 VM（删 = 发的是旧草稿必红）",
        )
        assertTrue(body.contains("onSend()"), "同步后必须调用 onSend()")
    }

    @Test
    fun sendClearsLocalTextImmediately() {
        // W146-F1 回归钉：onSend() 之后必须立即置 text = ""。发送点击会让输入框失焦，
        // 失焦同步（LaunchedEffect(inputFocused)）与 VM 清空 input 后的 draft 跟随存在时序
        // 竞争——失焦同步先读到旧 text 会把草稿写回 VM（真机实摔：发送后输入框残留全文，
        // 且 draft==text 恒成立、LaunchedEffect(draft) 永不再清空）。删掉 text = "" 必红。
        val source = readSource()
        val sb = source.indexOf("SendButton(")
        assertTrue(sb > 0, "SendButton 必须存在")
        val nextFn = source.indexOf("private fun", sb)
        val body = source.substring(sb, if (nextFn > sb) nextFn else source.length)
        val onSendCall = body.indexOf("onSend()")
        assertTrue(onSendCall > 0, "onSend() 调用必须存在")
        assertTrue(
            body.contains("if (onSend()) text = \"\""),
            "onSend() 后必须立即按接受结果清 text = \"\"（删 = 发送后草稿残留必红；无条件清 = 被拒丢字）",
        )
        // 负控：置空必须在 onSend() 之后（之前置空会把空串发给 VM）；无条件调用不得复活。
        val clearIdx = body.indexOf("text = \"\"")
        assertTrue(clearIdx > onSendCall, "text = \"\" 必须在 onSend() 之后（顺序颠倒 = 发空串）")
        assertFalse(
            Regex("(?m)^\\s*onSend\\(\\)\\s*$").containsMatchIn(body),
            "onSend() 不得作为无条件独立语句（须消费返回值；被拒时保留本地草稿）",
        )
    }

    @Test
    fun rejectedSendKeepsLocalDraft() {
        // W152：send(): Boolean —— 被拒（canSend=false / CAS 抢输）不清本地草稿；
        // 输入栏只在 accepted 时清。删 Boolean 返回或恢复无条件清必红。
        val bar = readSource()
        assertTrue(bar.contains("if (onSend()) text = \"\""), "输入栏必须按 onSend() 返回值决定清空（W152）")
        val vm = readRepoFile("core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt")
        assertTrue(vm.contains("fun send(): Boolean"), "ChatViewModel.send 必须返回是否接受（Boolean）")
        val sendIdx = vm.indexOf("fun send(): Boolean")
        val nextFn = vm.indexOf("fun stop()", sendIdx)
        val body = vm.substring(sendIdx, if (nextFn > sendIdx) nextFn else vm.length)
        assertTrue(
            body.contains("if (!snapshot.canSend) return false") &&
                body.contains("if (!claimed) return false") &&
                body.contains("return true"),
            "send 必须在被拒分支返回 false、接受后返回 true（否则输入栏无法区分丢字）",
        )
    }

    @Test
    fun contextResetBumpsInputEpochAndResetsLocalDraft() {
        // W152-F1（P1-1）：新对话/分支/导入触发 resetForNewContext —— 代次自增，
        // 输入栏 remember(inputEpoch) 重置本地草稿（本地打字未同步时 VM draft 仍为 ""，
        // 只跟 draft 的效应不重启 ⇒ 旧草稿残留进新会话）。删任一环必红。
        val bar = readSource()
        assertTrue(bar.contains("var text by rememberSaveable(inputEpoch) { mutableStateOf(draft) }"), "本地草稿必须挂 inputEpoch（W153：rememberSaveable 才能跨重建恢复）")
        assertTrue(bar.contains("LaunchedEffect(draft, inputEpoch)"), "回填效应必须挂 inputEpoch")
        val screen = readRepoFile("feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt")
        assertTrue(screen.contains("inputEpoch = state.inputEpoch"), "ChatBottomArea 必须把 state.inputEpoch 传给输入栏")
        val state = readRepoFile("core-chat/src/main/java/com/rickeal/liquidharness/core/chat/ChatUiState.kt")
        assertTrue(state.contains("val inputEpoch: Int = 0"), "ChatUiState 必须有 inputEpoch 字段")
        val vm = readRepoFile("core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt")
        val resetIdx = vm.indexOf("private fun resetForNewContext()")
        assertTrue(resetIdx > 0, "resetForNewContext 必须存在")
        val nextFn = vm.indexOf("fun send()", resetIdx)
        val resetBody = vm.substring(resetIdx, if (nextFn > resetIdx) nextFn else vm.length)
        assertTrue(
            resetBody.contains("inputEpoch = it.inputEpoch + 1"),
            "resetForNewContext 必须自增 inputEpoch（同值/空值重置也须刷新本地草稿）",
        )
    }

    @Test
    fun localDraftSurvivesRecreationAndTabSwitch() {
        // W153（P2-1）：旋转 = Activity 重建、切页签 = NavHost SaveableStateHolder 只存 rememberSaveable。
        // 本地打字态必须是 rememberSaveable（返回 remember 必红）；且不得回退成 plain remember(inputEpoch)。
        val source = readSource()
        assertTrue(
            source.contains("var text by rememberSaveable(inputEpoch) { mutableStateOf(draft) }"),
            "本地草稿必须 rememberSaveable(inputEpoch)（旋转/切页签后草稿丢失必红）",
        )
        assertFalse(
            Regex("""var text by remember\(inputEpoch\)""").containsMatchIn(source),
            "不得保留 plain remember(inputEpoch)（SaveableStateHolder 不保存普通 remember）",
        )
        assertTrue(
            source.contains("import androidx.compose.runtime.saveable.rememberSaveable"),
            "必须导入 rememberSaveable（防止同形注释伪造）",
        )
    }

    @Test
    fun disposalSyncsLocalDraftToVm() {
        // W153（P2-1）：切页签时 ChatRoute 组合被销毁，失焦 LaunchedEffect 随组合取消（时序不保证触发）。
        // DisposableEffect.onDispose 兜底把本地草稿写回 VM —— 删 onDraftChange 调用必红；
        // 必须经 rememberUpdatedState 读当前 text（直接捕获 text 会吃到 inputEpoch 重建前的旧 State）。
        val source = readSource()
        val de = source.indexOf("DisposableEffect(Unit)")
        assertTrue(de > 0, "必须有 DisposableEffect(Unit) 销毁同步")
        val nextDecl = source.indexOf("val canSendNow", de)
        assertTrue(nextDecl > de, "结构漂移：DisposableEffect 后应接 canSendNow（截块锚点）")
        val block = source.substring(de, nextDecl)
        assertTrue(block.contains("onDispose"), "DisposableEffect 块必须含 onDispose")
        assertTrue(
            block.contains("if (latestText != latestDraft) onDraftChange(latestText)"),
            "onDispose 必须按 latestText != latestDraft 条件写回 VM（删 = 切页签丢草稿必红）",
        )
        assertTrue(
            source.contains("val latestText by rememberUpdatedState(text)"),
            "必须经 rememberUpdatedState 持最新本地草稿（直接捕获 text 跨 inputEpoch 会读到旧 State）",
        )
        assertTrue(
            source.indexOf("val latestText by rememberUpdatedState(text)") < de,
            "latestText 必须在 DisposableEffect 之前声明",
        )
    }

    @Test
    fun localCanSendDerivation() {
        // 行为级：canSendLocally 纯函数四态（与 ChatUiState.canSend 的 input 分支等价）。
        assertFalse(canSendLocally(canSendBase = false, text = "hi", hasAttachments = false))
        assertFalse(canSendLocally(canSendBase = true, text = "  ", hasAttachments = false))
        assertTrue(canSendLocally(canSendBase = true, text = "hi", hasAttachments = false))
        assertTrue(canSendLocally(canSendBase = true, text = "", hasAttachments = true))
        // 附件兜底：无文本但有附件仍可发（与 VM canSend 的 attachments 分支一致）。
        assertTrue(canSendLocally(canSendBase = true, text = "   ", hasAttachments = true))
    }

    @Test
    fun skillPickConsumesLocalText() {
        // skill 选中回填必须消费本地 text（VM 旧值会在打字未同步时丢字）。
        val source = readSource()
        assertTrue(
            source.contains("SkillMention.applySkillPick(text, name)"),
            "applySkillPick 必须消费本地 text（读 VM state.input = 未同步丢字必红）",
        )
    }

    @Test
    fun textFieldHasIsolatedLayer() {
        // W145-F1：BasicTextField 必须自带 graphicsLayer —— 打字/光标失效只重录文本层，
        // 不上溯重录玻璃层（玻璃层 record = backdrop 贴图 + 噪点 + 描边全量）。
        val source = readSource()
        val tfIdx = source.indexOf("BasicTextField(")
        assertTrue(tfIdx > 0, "BasicTextField 必须存在")
        val tfEnd = source.indexOf("decorationBox", tfIdx)
        assertTrue(tfEnd > tfIdx, "BasicTextField 调用体必须含 decorationBox（结构漂移）")
        val tf = source.substring(tfIdx, tfEnd)
        assertTrue(
            tf.contains(".graphicsLayer"),
            "BasicTextField modifier 必须含 .graphicsLayer（无层 = 每键上溯重录玻璃层必红）",
        )
    }

    @Test
    fun multiLineDraftHeightCappedWithInnerScroll() {
        // W154-F1（W140-ⓓ-1）：输入框高度封顶 + 内部滚动 —— 以前 BasicTextField 无上限，
        // 多行草稿把底栏顶到半屏、消息列表被挤没（W144 帧已显示 4 行撑高）。
        // 变异：删 heightIn(max) / 删 verticalScroll / 改小常量必红。
        val source = readSource()
        assertTrue(
            source.contains(".heightIn(min = 40.dp, max = InputFieldMaxHeight)"),
            "输入框容器必须 heightIn(max) 封顶（删 = 长草稿撑爆底栏必红）",
        )
        assertTrue(
            source.contains("private val InputFieldMaxHeight = 160.dp"),
            "必须显式声明高度上限常量（160dp ≈ 6 行，写死在判据里防悄悄放宽）",
        )
        val tfIdx = source.indexOf("BasicTextField(")
        assertTrue(tfIdx > 0, "BasicTextField 必须存在")
        val tfEnd = source.indexOf("decorationBox", tfIdx)
        assertTrue(tfEnd > tfIdx, "BasicTextField 调用体必须含 decorationBox（结构漂移）")
        val tf = source.substring(tfIdx, tfEnd)
        assertTrue(
            tf.contains(".verticalScroll(inputScroll)"),
            "BasicTextField 必须 verticalScroll 内部滚动（无 = 超出部分不可达必红）",
        )
    }

    @Test
    fun skillPanelItemsHaveButtonRole() {
        // W147-F1 a11y：skill 面板条目 clickable 必须带 role = Role.Button（TalkBack 念「按钮」；
        // 与 ConversationDrawer.DrawerEntryRow 同一口径）。变异删 role 必红。
        val source = readSource()
        val panelIdx = source.indexOf("private fun SkillMentionPanel(")
        assertTrue(panelIdx > 0, "SkillMentionPanel 必须存在")
        val nextFn = source.indexOf("private fun", panelIdx + 10)
        val body = source.substring(panelIdx, if (nextFn > panelIdx) nextFn else source.length)
        assertTrue(
            body.contains("clickable(role = Role.Button)"),
            "skill 面板条目必须 clickable(role = Role.Button)（无 role = TalkBack 无角色必红）",
        )
    }

    @Test
    fun skillPanelDismissResetsOnLocalText() {
        // W145 回归：dismiss 重置必须挂本地 text（W144-F2 后打字不改 draft，
        // 若仍只挂 LaunchedEffect(draft) ⇒ 收起面板后继续打字不再重弹）。
        val source = readSource()
        val resetIdx = source.indexOf("LaunchedEffect(text)")
        assertTrue(resetIdx > 0, "必须有 LaunchedEffect(text) 重置 dismissed")
        val nextLe = source.indexOf("LaunchedEffect(", resetIdx + 10)
        val resetBody = source.substring(resetIdx, if (nextLe > resetIdx) nextLe else source.length)
        assertTrue(
            resetBody.contains("skillMenuDismissed = false"),
            "本地 text 变化必须重置 skillMenuDismissed（dismiss 后续打不重弹必红）",
        )
        // 负控：LaunchedEffect(draft, inputEpoch) 只做回填，不得夹带 dismissed 重置（否则打字期仍不重置）。
        val draftLe = source.indexOf("LaunchedEffect(draft, inputEpoch)")
        assertTrue(draftLe > 0, "LaunchedEffect(draft) 回填必须保留")
        val nextAfter = source.indexOf("LaunchedEffect(", draftLe + 10)
        val draftBody = source.substring(draftLe, if (nextAfter > draftLe) nextAfter else source.length)
        assertFalse(
            draftBody.contains("skillMenuDismissed = false"),
            "dismissed 重置不得留在 LaunchedEffect(draft)（打字期不重启 = 回归）",
        )
    }

    @Test
    fun processDeathRestoredDraftIsWrittenBackNotCleared() {
        // W161 P3-3：进程重建时 VM 新建 draft 为空、text 由 rememberSaveable 恢复；首帧
        // LaunchedEffect 若无条件回填空 draft 会把恢复草稿抹掉。修复：首次同步发现
        // 「text 非空 + draft 空」时回写 VM，之后的外部重置仍照常 text = draft。
        val source = readSource()
        assertTrue(
            source.contains("var draftSynced by remember(inputEpoch) { mutableStateOf(false) }"),
            "必须有按 inputEpoch 重置的首次同步标记 draftSynced",
        )
        val le = source.indexOf("LaunchedEffect(draft, inputEpoch)")
        assertTrue(le > 0, "回填效应必须存在")
        val nextLe = source.indexOf("LaunchedEffect(", le + 10)
        val body = source.substring(le, if (nextLe > le) nextLe else source.length)
        assertTrue(
            body.contains("if (!draftSynced && draft.isEmpty() && text.isNotEmpty()) {"),
            "首次同步必须识别进程重建恢复态（删 guard = 恢复草稿被空 draft 覆盖必红）",
        )
        assertTrue(
            body.contains("onDraftChange(text)"),
            "恢复态必须把 saveable 草稿回写 VM（否则失焦/销毁又会用旧 draft 覆盖）",
        )
        assertTrue(
            body.contains("} else if (draft != text) {") && body.contains("text = draft"),
            "非恢复态仍须跟随 draft 回填（空→空重置 / 发送清空路径不得退化）",
        )
        assertTrue(body.contains("draftSynced = true"), "首次同步后必须落标记（否则外部清空被永久拒绝）")
    }
}
