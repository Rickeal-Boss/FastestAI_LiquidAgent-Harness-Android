# W132 / D 线 — W129 顶栏消隐"视觉未生效"修复结论

> worktree `wt-w132-D`（分支 `w132-D`，BASE `afe656d`）。**本线不跑真机**（真机留新会话主批）。
> 结论均指到相对 `文件:行`（不带盘符）。

## 一、根因（✅ 源码级已证）

W130-H 把顶栏三段消隐接线全做对了，但视觉不生效——**绘制层序错误**，不是接线错误：

1. 进度通道在 `core-overlay/src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt:224-226`：
   `LocalDrawerRevealProgress provides { state.blurProgress }`；
2. 三段消费在 `core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassTopBar.kt:74/97/137`：
   `Modifier.drawerReveal(index, count)`，draw 阶段现读进度（`DrawerReveal.kt:135-155`）；
3. **但**整个 `ShellContent` 被 `app/src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt:165-173`
   的 `overlayBackdropBlur(progress={max(drawerBlurProgress(), shellBlurProgress())})` 包裹；
4. 缩略图管线 `core-design/src/main/java/com/rickeal/liquidharness/core/design/OverlayBackdropBlur.kt:385-393`
   在 `cover==1` 时 `if (cover < 1f) drawContent()` **跳过真实子树**、改画 256px 缩略图
   （`:346-364` 仅在激活首帧捕获一次，顶栏被冻结在清晰态），且缩略图盖在内容之上；
5. 覆盖阈值 `coverThresholdOf`（`:257-260`）= clamp((1/scale)/radiusPx, 0.03, 0.35)：
   物理宽 1080px ⇒ scale=256/1080≈0.237、radius=20dp×3=60px ⇒ **coverFrom≈0.070**；
6. 错峰 `DRAWER_REVEAL_STAGGER=0.12`（`core-design/.../DrawerReveal.kt:61`）使二/三段起步阈值
   0.12/0.24 > coverFrom，覆盖时刻三段进度=[0.092, 0, 0] ⇒ 模糊=[0.83dp, 0, 0dp]，
   第二段起完全无消隐。

**"测试全绿≠口径被验证"活证据**：`core-design/src/test/.../OverlayBlurMathTest.kt:33-36` 旧注释
把 radius 写成 19dp/57px/0.074（现默认 20f），口径过时但断言自洽、测试全绿——从没验证过
"覆盖后顶栏还能不能动"。

## 二、修复（方案席裁决 + 主理人收紧，✅ 已实现并静态验证）

**顶栏条带前景重绘**：背景模糊要"缩略图在上"、顶栏消隐要"内容在上"——同一节点不可兼得，
改为**空间分离**（仅顶栏那一条带在缩略图之上重绘）：

- `core-design/src/main/java/com/rickeal/liquidharness/core/design/OverlayBackdropBlur.kt:278-309`：
  新增纯函数 `foregroundRepaintEnabled(hasDrawerReveal, reveal, cover) = hasDrawerReveal && reveal > 0f && cover > 0f`，
  三闸分别堵：无 provider 原序零改动 / 对话框驱动不重绘（守 W89 与"整背景一起糊"）/ cover=0 零成本；
- 同文件 `:360-371`：组合期取 `LocalDrawerRevealProgress` 引用 + `LocalDensity` + `WindowInsets.statusBars`
  现算顶栏条带高（statusBars + `topBarHeight` 56dp + `TOP_BAR_BAND_EXTRA_DP` 12dp）；
- 同文件 `:445-456`：在 `drawLayer(thumbLayer)` **之后**，`clipRect(top=0, bottom=topBarBandPx)`
  内 `this@drawWithContent.drawContent()` 重绘顶栏条带，让 `drawerReveal` graphicsLayer 按当前进度重绘。
  `reveal` 在 draw 阶段现读（`:452`，符合"进度只在 draw 阶段读"纪律），精确区分抽屉/对话框驱动。

**主理人收紧的一处设计决策**（覆盖方案席原文的内部矛盾）：
方案席原判据 `assertTrue(foregroundRepaintEnabled(true, 0f))` 与其函数定义 `cover > 0f` 自相矛盾。
裁决为四断言（见下），并且发现 `LocalDrawerRevealProgress` 在真机由 LiquidDrawerShell 恒提供非 null
⇒ 单靠 `hasReveal` 无法区分对话框场景（会让清晰顶栏浮在糊背景上，同型回归），故增加 `reveal > 0f` 闸。
`app` 模块（仅余 1 行）零改动。

## 三、判据与验证（JVM 静态，✅）

| 项 | 结果 | 证据 |
|---|---|---|
| 新增判据 | `core-design/src/test/.../OverlayBlurMathTest.kt:85-99` `cover满格后抽屉前景重绘不得关闭`，四断言：cover=1 必重绘 / cover=0 否 / 无 provider 否 / reveal=0 否 | — |
| EXPECTED_TESTS | `build.yml:323` 1252 → **1253**（同笔 +1） | — |
| 阈值注释订正 | `OverlayBlurMathTest.kt:33-38` 19dp→20dp、0.074→0.070，同步 `OverlayBackdropBlur.kt:254` | — |
| 定向单测（正控） | `:core-design:testDebugUnitTest --tests OverlayBlurMathTest` **BUILD SUCCESSFUL rc=0** | `_w132-d-scratch/test_pos.log`（仓外） |
| 变异必红 | 把实现临时改 `cover < 1f`（缺陷版）⇒ `cover满格后抽屉前景重绘不得关闭 FAILED`，7 tests/1 failed，**rc=1** | `test_mut.log`（仓外） |
| 还原校验 | 精确 Edit 还原后 sha256 `7f41110f…53310e` 逐字节一致；复跑正控 rc=0 | `orig.sha` + `test_restore.log`（仓外） |
| arch-guard | `PASS ok=28 vacuous=1 violation=0 fault=0`（G19 空转基线不变） | `g1_archguard.log`（仓外） |
| 行数 | 全仓 main 46331 → **46399 / 49999（余 3600）**；core-design +68（余量充足）；G11 `overlayBackdropBlur` ~84 → ~109 行 < 120（审查席 sed 355-463 实测，含多行签名） | 本文件 §一/§二落点 |

判据**刻意不钉具体 coverFrom 数值**（0.07/0.21 的设备口径争议），只钉"覆盖后仍重绘"的结构性事实。

## 四、四态与未决

- ✅ 源码已证：根因链、修复落点、判据真响/变异真红/还原一致、arch-guard PASS、行数对账。
- ⚠️ 需真机（**本轮不做，留新会话主批**）：
  1. 起拖即播/放开倒放（T1-T3）；顶栏三段错峰可见（T2 判别性 lapvar）；
  2. 顶栏条带 clipRect 无双重曝光/无底缘清晰线（TOP_BAR_BAND_EXTRA_DP 真机微调）；
  3. 条带重绘性能（gfxinfo 前 50 帧无新增 jank，对照 W89 的 17ms/帧优化不回退）；
  4. 对话框/面板场景无回归（reveal=0 闸生效，清晰顶栏不浮在糊背景上）。
- ⛔ 不成立：D-2 简单开洞（顶栏重绘仍被缩略图盖住）、D-3 单独改进度（快照冻结在首帧）、
  D-1 经 app 结构外提（app 仅余 1 行、跨 feature 屏成本爆表）。
- **ⓓ 待字面**：TOP_BAR_BAND_EXTRA_DP=12dp 为起步值，真机观感可微调（未代裁）。

## 五、如实边界

- 全程只在 wt-w132-D 内改码，未碰主仓与其他 worktree（停后 `git status` 复核：主仓净；
  wt-w132-A/B/C 的写入属其他并行会话，本线零触碰）。
- 未跑真机、未跑 selftest/fulltest（用户字面禁真机；selftest 需 HEAD=BASE clone，留主批）。
- 变异注入与还原均在仓内精确 Edit，sha256 逐字节比对通过；变异/正控日志落仓外 scratch，未入仓 MANIFEST。

## 六、独立审查结论（审查席严质衡回传 + 主理人复核）

> 流程如实：主理人一度以为审查席卡住而 TaskStop（消息延迟送达），其后审查席完整结论回传；
> 磁盘复核确认审查席全程只读、零写入，结论有效并采纳。审查对象 `afe656d..7c3a1d9`
> （本文件 §六/§三 G11 订正后 amend 为 `cbe2ead`，代码改动不变）。

**结论：通过 — 无 P0/P1 阻断，3 条 P2 建议（不采纳亦可，见下）。**

| 审查项 | 结论 | 锚点 |
|---|---|---|
| 账实一致 | ✅ 只改 4 白名单文件；app 模块 **0 文件改动**（余 1 行红线守住）；git blob 纯 LF、工作树与 blob 逐字节一致；增行隐私特征码 0 命中 | `git diff --name-only afe656d..HEAD` |
| 判据非空转 | ✅ `foregroundRepaintEnabled` 定义 `OverlayBackdropBlur.kt:305-309`、生产调用 `:457`（drawLayer 后、cover 分支内），实参在作用域内非摆设；四断言 `:92/94/96/98` 互相独立（正例 + 三闸各自单独置 false），属"证伪敏感"而非 `A and not A` 恒绿；变异真红 rc=1 / 正控 rc=0 / 还原 sha256 一致 | §三验证表 |
| 守卫 | ✅ G11 方法体 ~109 行 < 120（sed 355-463 实测）；G10 core-design +68 余量足、无新模块/边界/DI ⇒ 无需同步 selftest；EXPECTED_TESTS 1253 = 全仓严格行首 `@Test` 实测数，+1 对账成立；arch-guard 引用主理人实跑 PASS 28/1/0/0（审查席独立复跑后台 2m34s 超时 kill，未取到输出，如实注明未独立复跑成功） | `build.yml:323` / `g1_archguard.log` |
| 正确性 | ✅ `this@drawWithContent.drawContent()` 显式限定符正确（clipRect receiver=DrawScope，同 `:414` recordLayer 口径，先例 `LayerBackdropModifier.kt:66`）；条带高 statusBar+56+12dp 源码层够；drawContent 二次调用 cover=1 时全屏跳过、仅条带一次（修复目标态正确）；reveal draw 阶段现读不触发重组（同 `DrawerReveal.kt:136` 纪律），对话框 reveal=0 前景关闭、顶栏随缩略图一起糊，逻辑自洽 | `OverlayBackdropBlur.kt:371-374/456-460` |
| 四态如实 | ✅ D.md §四无 ⚠️ 写成真机通过；⛔ 三案标注合理；明确本轮不跑真机/selftest/fulltest | §四/§五 |
| 隐私/纪律 | ✅ 无本机路径/设备型号/端点标识；commit 身份 noreply；工作树净 | commit `cbe2ead` |

**3 条 P2（均不阻断，真机待验留主批）**：
1. `drawContent()` 二次调用合法（先例 `LayerBackdropModifier.kt:66`），但 Compose clipRect 只裁剪像素、**不跳过绘制遍历**——cover∈(0,1) 时顶栏条带被画两次（半透明玻璃观感可能偏实）；真机 gfxinfo 前 50 帧无新增 jank 才确认 W89 ~17ms/帧优化不回退。
2. `TOP_BAR_BAND_EXTRA_DP=12dp` 起步余量，真机若见条带底缘清晰线则微调（ⓓ 未代裁，见 §四）。
3. 判据只测纯函数，未静态钉"生产调用点存在"（KB §9 被调用判据）。本线已由审查席逐行核实调用点 `:457` 且变异实测联动，不新增静态守卫；若未来内联改写致判据与实现脱钩，主批可补一条 grep 形态判据（不计本线范围）。

## 七、深度自审（用户字面"先深度审查自己的改动"，2026-12-17 20:4x）

主理人与审查席（code-quality-reviewer）**双路独立深挖 7 个深水区**，结论一致：**未发现新 P0/P1，上一轮"通过"结论稳固**。主理人自检脚本 `_w132-d-scratch/deep_review_math.py`（cover 曲线 × 双层模糊叠加）、审查席源码复核互不依赖。

| 深水区 | 结论 |
|---|---|
| ① 修复是否空转（最关键） | ✅ **静态可证非空转**：`graphicsLayer{}` 是 draw 期 lambda、每次 draw pass 绘制该节点都执行，现读 `provider()` 重算（`DrawerReveal.kt:139-155`）；前景 `clipRect{ drawContent() }`（`OverlayBackdropBlur.kt:458-460`）二次遍历子树 ⇒ 再次 draw 到该节点、按当前 reveal 重算。仓内决定性先例 `OverlayBackdropBlur.kt:101-103`（"图层改 renderEffect 不自动重绘，靠 draw block 的 progress() 读驱动"）+ W130 真机曾捕中段帧同向。最终像素观感 ⚠️ 真机。 |
| ② 判据与实现脱钩 | P2，不升级：纯函数真值表非空转（四断言独立、非恒真），未钉分支存在属"未来回归"风险非当前缺陷。补强先例 `GlassSplitStructureTest`。 |
| ③ 双重绘制窗口 | P2，不收紧到 `cover>=1f`：cover∈(0,1) 仅 p<0.07，前景与全屏那遍同内容、画在缩略图之上；收紧反丢该段被半透明缩略图稀释的消隐可见性。 |
| ④ 残余可见性 | P2 真机观感：cover 刚满（p≈0.07）缩略图冻结顶栏仅糊 1.4dp、前景也近清晰（主理人脚本实算）；但 p→1 底下冻结顶栏也随缩略图糊到 p×20dp，与前景错峰是"叠加增强"非稀释。错峰可辨性真机 T2 判。 |
| ⑤ clipRect 覆盖 | ✅ 无问题：原点=全屏 Box 顶（`AppScaffold.kt:147/165`），ChatTopBar 经 GlassScaffold topBar+statusBarsPadding 落在条带内；drawerReveal 仅 GlassTopBar 三段消费、抽屉手势仅 CHAT 启用（`AppScaffold.kt:136-137`）。 |
| ⑥ 更简正解 | 无更优：缩略图 clip 掉顶栏要改 recordLayer 捕获窗、破坏"静态首帧"单一快照语义；renderEffect 并入缩略图每帧重算与 cover==1 跳过 drawContent 的 W89 17ms 优化对撞。当前空间分离是代价最小解。 |
| ⑦ 兜底 | ✅ 全通过：4 白名单文件、app 0 改动、EXPECTED_TESTS 1253 对账、G11 ~109<120、隐私特征码 0 命中、commit 身份 noreply。 |

**保留 ⚠️ 全为真机观感项**（起拖即播 / 错峰判别 / 条带底缘 / 性能 / 对话框回归），本轮按用户字面禁真机未验，留新会话主批。
