# W134 证据索引 — 五份外审核实修复波（条带底缘渐隐 / 汇聚可见窗+胶囊融合 / 手势方向锁+排除区拆分+状态栏 scrim / 遗留判据 + 真机复验 + 推送 CI）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = 2e13e24518a66bc8e54b0b77d40a13a0fcfcab23
code_tree = 6b7352e9ada48fbf922fb90a765420206937a8da
final_evidence_tree = pending
prev_final_evidence_tree = 2e13e24518a66bc8e54b0b77d40a13a0fcfcab23

## ① 基线

- BASE（上一批真 tip）= `2e13e24`（W133 收尾批 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W133 收尾批 `2e13e24` 双 run
  `50252744403`（Build，五 job 全 success）/ `50252744462`（Secret scan，success），
  `created` 2026-12-18T07:59:51Z，入 w105 §五。
- **CI 实况**：主批 `95465de` Build 红（index-anchors 承接链未登记，红 run 已登记 w105 §五）；修复批
  `6b7352e` Build 绿（run `50282706358`，五 job 全 success）＝**唯一绿 Build 代码提交**；收尾批回填
  `code_tree = 6b7352e` 并替换 spec-w134 资产（code_tree 回填版）。逐批登记见 w105 §五。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `2e13e24`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **五份外审核实修复**：
  - 条带底缘渐隐（三报告共识 P2）：`OverlayBackdropBlur` 条带重绘改 saveLayer + 纵向梯度
    DST_IN，底部 12dp 线性让位（`bandFadeAlpha` 纯函数）——W133「未复现」结论系 13 行均值
    稀释了 5px 亮线，本波判定复现并修复。
  - 汇聚可见窗 + 胶囊融合（两报告 P1-1）：`DRAWER_REVEAL_CONVERGE_WINDOW_P=0.55` +
    `revealConvergeProgress` / `revealConvergeFadeOut` / `revealTopBarGeometry`；`GlassTopBar`
    nav/actions `convergeFade`、标题段去消隐（胶囊=终态可见物）、标题文字 `drawerRevealContentFade`；
    终态 = 56dp 居中小胶囊（可见窗内完成融合）。
  - 手势方向锁（R4 P2-2）：`drawerDragDirectionLocked`（|dx| 严格 > |dy|）——斜向滚动不再误触。
  - 排除区/起拖带拆分（R1 P3-1 / R4 P2-4）：`GESTURE_EXCLUSION_HEIGHT=200dp` 顶部矩形 +
    `EDGE_SWIPE_WIDTH` internal + `edgeSwipeUsablePx`（≥40dp 判据）；措辞按「效果随系统而异」如实。
  - 状态栏右侧对比度（R2 P2 / W132 遗留）：`DRAWER_STATUS_BAR_SCRIM_ALPHA=0.5f` +
    `StatusBarScrimOverlay`（实色 statusBar + 12dp 渐隐；面板画在其后 ⇒ 只加深右侧露带）。
  - 遗留判据（R1 P3-5/P3-6）：`GlassLayerBudgetInflateTest` 补 `ShadowModifier` 源码形态钉
    （删虚假 `GlassGlowCallSitesTest` 注释）；`GlassTintPairTest` 禁用态补三端。
- **补脱敏**：W133 两张截图（chat_bubbles / converge_mid1 端点副标题残字）从原图重盖马赛克，
  MANIFEST_w133 两行 sha 重算，verify rc=0。
- **判据 +10**：`OverlayBlurMathTest` +2（bandFadeAlpha 端点/单调 + 退化不除零）、
  `DrawerRevealTest` +4（可见窗映射 / 几何解 p=0 等价旧 Row / 可见窗终点三段中心重合 / 淡出端点）、
  `LiquidDrawerShellTest` +3（方向锁 / 可用带 ≥40dp / 状态栏 WCAG 含 1.82 负控）、
  `GlassLayerBudgetInflateTest` +1（ShadowModifier 形态钉）；`GlassSplitStructureTest`、
  `GlassTintPairTest` 既有用例扩断言（±0 @Test）。`@Test` 1296 → **1306**。
- **行数**：相对 BASE 新增 +348 / 删除 −66；终态 **47247/49999（余 2752）**、
  app 1598/1600、feature-chat 3516/3520、core-design 9878/12600、core-design-liquid 4377/4400、
  core-overlay 880/900、feature-settings 3325/3500。
- **真机行使**：8 张裁切/马赛克脱敏截图（条带剖面帧、汇聚两帧、抽屉全开、对话气泡、
  档位展开、档位复读、x=72 边缘带正控）+ 逐项量化（见 g5）。

## ③ 已裁决常量与判据谱系

- 硬顶：**49999**（第四次扩容延续）；不结转、触顶只拆不拓。
- 条带：`TOP_BAR_BAND_EXTRA_DP=12` + `TOP_BAR_BAND_FADE_DP=12`；`bandFadeAlpha(y, fadeTop, bandBottom)`
  线性 1→0；`repaintTopBarBand` 单次 drawContent 重放 + 一层条带离屏合成。
- 汇聚：`DRAWER_REVEAL_CONVERGE_WINDOW_P=0.55`（300dp 抽屉 @3x=900px / 1080px 屏 / 中心 540
  被盖于 p≈0.6，留 margin）；`DRAWER_REVEAL_CONVERGE_FADE_START=0.6`；`DRAWER_REVEAL_MERGE_WIDTH_DP=56`；
  `revealTopBarGeometry` 钉 p=0 等价旧 Row（0/168/552/360 @ w=1032/nav144/act480/gap24）、
  可见窗终点三段中心重合 + titleW=融合宽。
- 手势：`drawerDragStartsAt`（按下点）+ `drawerDragDirectionLocked`（|dx|>|dy|）+
  `EDGE_SWIPE_WIDTH=64.dp`（internal）+ `GESTURE_EXCLUSION_HEIGHT=200.dp` + `edgeSwipeUsablePx`（≥40dp）。
- 状态栏：`DRAWER_STATUS_BAR_SCRIM_ALPHA=0.5f`；WCAG 判据（scrim 后 ≥4.5:1，旧态 1.82 负控）。
- 判据谱系：`OverlayBlurMathTest`｜`DrawerRevealTest`｜`GlassSplitStructureTest`｜
  `LiquidDrawerShellTest`｜`GlassLayerBudgetInflateTest`｜`GlassTintPairTest`；
  `@Test` 1296 → **1306**（+10）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w134.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；47247/49999 |
| `g2_w55_w134.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w134.txt` | fulltest 1306/0/0/0 |
| `g4_build_w134.txt` | BUILD SUCCESSFUL；APK 72079748 B；装机逐字节一致 |
| `g5_device_w134.txt` | 真机行使九项判定 + 8 张截图清单 + 未行使如实 |
| `g6_selftest_w134.txt` | selftest 52/52 PASS（1608s 独占） |
| `g7_secretgate_w134.txt` | w46 三路 0（scanned=2342） |
| `g9_funcshare_w134.txt` | 功能占比 173/348 = 49.7% ⚠️ |
| `g10_python_tests_w134.txt` | Python **203** 条 |
| `shot_w134_*.png` | 8 张真机截图（裁切/马赛克脱敏） |
| `numbers.json` | 8 指标 × 5 载体 = 40 targets |
| `MANIFEST_w134.txt` | 本波证据清单（终态随收尾批） |
| `verify_manifests_w134_final.txt` | 终态 verify 输出：manifests=77 rows=1036 rc=0（收尾批） |

## ⑤ 外审/用户意见回执

- 五份外审报告（R1 深度审查 / R2 图片UI复核 / R3 README 三波线 / R4 功能改造审查 / R5 功能与图片视觉）：
  逐条核实处置见 `docs/w134-dispatch.md` §1.1 主裁决表；反证两处（R1 的 64dp / p=0 变异主张均成立并已补判据）。
- R2 与 R4 条带结论相反 ⇒ 以逐行复算 + 真机剖面裁决（复现成立、已修）。
- 用户字面「完全融合为一个居中小胶囊」的落地解释（标题段终态化）见验收物 §五——待字面确认。
- ⓓ 待字面：V6 染色滑条域三选一（第三波催办）｜N3 抽屉色温（第五波）｜N5 末卡渐隐带｜
  V4 胶囊截断｜V7 开关玻璃底；ⓒ：output/C.md、D.md 移出 + w132c 并入（证据治理专项）｜
  OverlayDialogCaptureTest 扫描器；`SandboxFilesScreen` 同型违规按用户裁决「后面再修」。
