# W131 证据索引 — 外审修复波（六份外审逐条核实 + P1/P2 修复 + 判据 + 真机复验）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = 535e83da53d3235d33a07147f278aae4fa2bc865
code_tree = cf11b8a9f746fac751842ecf45bc071c12753b9b
final_evidence_tree = pending
prev_final_evidence_tree = 535e83da53d3235d33a07147f278aae4fa2bc865

## ① 基线

- BASE（上一批真 tip）= `535e83d`（W130 收尾批 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W130 收尾批 `535e83d` 双 run
  `49974814058`（Build，五 job 全 success）/ `49974814063`（Secret scan，success），
  `created` 2026-12-17T04:19:54Z，入 w105 §五。
- **CI 实况（三批连环 红红绿）**：主批 `bbd37c1` 双 run（`50013534016` Build failure——五 FAULT
  证据纸锚 / `50013534437` Secret scan success，`created` 2026-12-17T08:47:02Z）；订正批 `cf80338`
  双 run（`50015877559` Build failure——`RUN_ID_RE` 4 字头正则不认 5 字头新代 run id / 
  `50015878131` Secret scan success，`created` 2026-12-17T09:00:51Z）；订正批2 `cf11b8a` 双 run
  （`50017411337` Build 五 job 全 success / `50017411351` Secret scan success，
  `created` 2026-12-17T09:09:28Z）——**本波唯一 Build 绿提交 = 代码树锚**；收尾批 `aae6b89`
  双 run（`50018993165` Build failure——绿纸缺 `at` 行 + g6 纸缺 `commit` 身份行 /
  `50018993233` Secret scan success，`created` 2026-12-17T09:18:15Z）；收尾批2 `6a017f0`
  双 run（`50020266337` Build failure——⑩ attest 纸锚 g6 缺 `selftest <p>/<t> PASS` 摘要行 /
  `50020266426` Secret scan success，`created` 2026-12-17T09:25:23Z）；**收尾批3 = 证据面终态
  `3b5270a` 双 run 全绿**（`50021536818` Build 五 job 全 success / `50021536839` Secret scan
  success，`created` 2026-12-17T09:32:32Z）；红 run 如实登记 w105 §五 不销不掩，纸面缺行按
  ⑯-d 身份行白名单 / 追加通道补齐。CI 日志实取 `attest-selftest: OK run=50017411337
  head=cf11b8a9f746`（⑩ 轻量形态 CI 全量路径行使通过）+ `spec-truth: OK wave=w131`
  （仓外真值源对账通过）——收尾契约全链闭合 ✅；本波实际末批 = 收尾批4（纯文档收口），
  其 tip run 由 W132 首笔按契约㉒ 补登记。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `535e83d`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **外审修复波**：六份外审（图片视觉 ×2 + 莫斯线 + 现状审查 + 图片复核 + 深度审查）逐条回源码 /
  入仓截图 / 像素实测核实；P1×2 + P2×7 全修或补证，P3 快赢八处，设计取舍四件列 ⓓ，验证链欠账维持 ⚠️。
- **修复面**：
  1. 设置页折叠标题叠影 → `SettingsScreen.WallpaperFade(VeilEdge.Top)` 壁纸同色实底渐隐
     （`GlassColorScheme.wallpaperSolid` 新字段单源；照片壁纸不发射）；
  2. 底部坞带压字 → `WallpaperFade(VeilEdge.Bottom)` + 列表底垫 24→32dp；
  3. 0f 标题居中 → `GlassTopBar.collapseLineShift` 逐行偏移（替换整列居中 + 列内 Start）；
  4. 副标题删「上下文」（`settings_subtitle`）；
  5. 禁用态对比度 → 内容色 onGlass + `GLASS_TINT_DISABLED_INTENSITY` 单源常量
     （实算六组 ≥4.5：浅 7.45/9.91/7.04、深 5.62/4.70/5.69）；
  6. 坞自动展开 → `DockAutoExpandOnSwitch` 来源判别（`previousDockTarget && !dockTarget` = 选完即收不重开）
     + `shouldExpandDockOnBack` 返回显式补展开；reduceMotion 竞态随来源判别一并修掉；
  7. 抽屉状态栏 → `LiquidDrawerShell` 内 `APPEARANCE_LIGHT_STATUS_BARS` 随开合切换（minSdk 31 框架 API）。
- **判据 +5**：`GlassTintPairTest.disabledTintedFillCompositeContrastMeetsAa`（禁用态复合）+
  `DrawerRevealTest.revealElementProgressCountNineBoundaryIsHonest`（count≥9 边界）+
  `DockAutoExpandTest.backFromSettingsExpandsDockExplicitly`（返回补展开）+
  `DockAutoExpandTest.autoExpandEffectUsesSelectionCollapseSourceGate`（接线形态钉）+
  `AppNavigationTest.popOffsetsMirrorPushForSameRoutePair`（pop 方向符号行为断言，抽 `slideOffsetPx` 纯函数）。
- **行数**：相对 BASE 新增 +206 / 删除 −100 / 净增 +106；终态 **46331/49999（余 3668）**、app 1599/1600
  （触顶按 W130/E 先例 KDoc 压缩腾行，未调上限）、core-design 9169/12600、core-design-liquid 4343/4400、
  core-overlay 745/900、feature-chat 3477/3520、feature-settings 3325/3500、core-chat-state 1417/1500。
- **真机行使**：9 张裁切脱敏截图（设置页三态 / 抽屉全开状态栏 / 返回自动展开 / 禁用态按钮区 /
  均衡档 / H 线中段消隐 / E 线平移中段；端点行与顶栏端点副标题马赛克）。

## ③ 已裁决常量与判据谱系

- 硬顶：**49999**（第四次扩容延续）；不结转、触顶只拆不拓纪律延续；app 触顶压缩 = KDoc 腾行（W130/E 先例），不调上限。
- 坞自动展开：`shouldAutoExpand(previous, next, placement, dockTarget, dockActive)` 不变；
  「选完即收」的压制改由**来源判别**承担（`previousDockTarget && !dockTarget`），dockActive 门只挡动画窗内非点选切换；
  返回键回对话页显式补展开（`shouldExpandDockOnBack(current) = current != CHAT`）。
- 禁用染色按钮：填充 = 容器色 × (0.92 × 0.6) 叠壁纸；内容色 = onGlass（浅=墨字/深=白字）——双主题三角色复合 ≥4.5。
- 折叠标题：逐行偏移 `(maxW − w) × 0.5 × (1 − p)`（0f 行内居中 → 1f 左对齐）。
- 判据谱系：`GlassTintPairTest` +1｜`DrawerRevealTest` +1｜`DockAutoExpandTest` +2｜`AppNavigationTest` +1；
  `@Test` 1247 → **1252**（+5）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w131.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**46331/49999（余 3668）**；app 1599/1600；core-design 9169/12600；core-design-liquid 4343/4400；core-overlay 745/900；feature-chat 3477/3520；feature-settings 3325/3500；core-chat-state 1417/1500 |
| `g3_fulltest_w131.txt` | **1252/0/0/0**（EXPECTED_TESTS '1252' 同笔；+5） |
| `g6_selftest_w131.txt` | **52/52 PASS**（独占；head=BASE 工作树直跑；纸 head = BASE = index base） |
| `g4_build_w131.txt` | BUILD SUCCESSFUL；APK **71160304** B；`25e1ecb752a3cd6d7e90ed34f15ccba6ef3177e5df6d0d94eaf489a619019b81`；装机 sha256 逐字节一致 |
| `g5_device_w131.txt` | 9 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 + 未捕到如实 |
| `g2_w55_w131.txt` / `g7_secretgate_w131.txt` | 22 认领持平；三路 0（scanned=2264） |
| `g9_funcshare_w131.txt` | 新增行分类 **76/206 = 36.9%** ⚠️（<70%，修复波 KDoc 密集件；逐波如实登记） |
| `g10_python_tests_w131.txt` | **203** 条 |
| `verify_manifests_w131.txt` | manifests=73 rows=972 rc=0（终态见收尾批绿纸） |
| `shot_w131_*.png` ×9 | 脱敏截图（无本机路径/凭据/账号字段/设备型号/端点标识；端点行/顶栏端点副标题马赛克） |
| `MANIFEST_w131.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节） |

## ⑤ 外审与用户意见回执

- 用户字面「深度分析外审报告并核实是否需要修复」：六份报告逐条核实 ✅（P1×2/P2×7 全修或补证；设计取舍四件列 ⓓ；欠账维持 ⚠️；处置表见派单卡 §一）。
- 用户字面「老规矩进行本地功能 adb 调试（工作空间里编译工具）」：真机 9 项行使全过（含 H 线中段帧与 E 线中段帧两张外审指认的缺证补齐）✅。
- 用户字面「老规矩推仓库及 CI 构建」：主批 + 订正批 ×2 + 收尾批 + `spec-w131` 资产（主批前上传、
  收尾批前替换 code_tree 回填版）；终态交付判据 = `cf11b8a` 双 run 全绿（Build `50017411337`
  五 job 全 success / Secret `50017411351` success）✅。
- 用户字面「收尾契约验收物按照新方式」：index 五段 + 三术语 + numbers.json 8×40 + spec 仓外真值源 ✅。
- 如实未行使：坞展开中段矩形硬边未复现（保留 ⚠️）；端点管理列表页/编辑页表单字段未入仓；弹簧归位逐帧曲线、≥6dp 像素梯度测量未做；screenrecord 本机不可用（中段帧以拖拽/转场中途 screencap 替代）；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销待字面。
