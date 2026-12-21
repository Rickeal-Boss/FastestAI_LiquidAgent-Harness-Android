# W130 证据索引 — UI 大改波合并（E/F/G/H 四线合并解冲突 + merge 订正 + 真机复验）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = 58a87f6717baaa44dff12f802aac6ac40318ec5b
code_tree = 0c4793cd6227a1977abeb73b6ae3b68d39433f9f
final_evidence_tree = pending
prev_final_evidence_tree = 58a87f6717baaa44dff12f802aac6ac40318ec5b

## ① 基线

- BASE（上一批真 tip）= `58a87f6`（W129 收尾批 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W129 收尾批 `58a87f6` 双 run
  `49607893405`（Build，五 job 全 success）/ `49607893680`（Secret scan，success），
  `created` 2026-12-15T17:52:49Z，入 w105 §五。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `58a87f6`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **四线合并（`--no-ff` 分批，H → F → E → G）**：
  1. w130-H `a4bf3b4`：抽屉顶栏消隐完整形态（Tier 2 三段错峰）+ 全仓硬顶第四次扩容 46000→49999（用户 2026-12-16 字面）+ 证据。
  2. w130-F `6eff519`：坞按钮 56dp 与输入栏等高 + 双源收口 + 双侧判据。
  3. w130-E `ac2a237`：翻页 1:1 整页平移（零 fadeIn/fadeOut）+ TabGlide 慢速胶囊 + 坞自动展开。
  4. w130-G `45a83c0`：GlassTint 染色管线（`liquidGlass(tint:)`）+ 15 调用点语义着色（蓝 9 / 橙 2 / 红 4）+ 扩容同源双落。
- **合并冲突三处**：`build.yml` EXPECTED_TESTS 三次冲突按累加记法合并（1221+2=1223 → +11=1234 → +11=1245）；G/H 两分支独立落地同一扩容（`scripts/arch-guard.sh` / `scripts/arch-guard-selftest.sh` / `docs/notes/w101-line-budget-ruling.md` / `docs/01-architecture.md`）⇒ 取 G 版（`git diff w130-H w130-G` 逐行核对同源）。
- **merge 订正三处（合并后测试/真机暴露 ⇒ 修复 + 判据）**：
  1. pop 双重取反：`AppNavHost` `popEnter`/`popExit` 删 `-slideDirection(` 负号（pop 的 initial/target 已是「被弹出页 → 归来页」，`slideDirection` 自身即反向）；四处转场一律直接读。
  2. 点选切页坞误重开：`shouldAutoExpand` 增 `dockActive` 参（点选同帧 `dockTarget=false` 但 `dockState.active=true` ⇒ 不重触发展开，保住「选完即收」）。
  3. W114 历史纸 fixture 单行漂移同步：G10 CASE 描述 46000→49999 致 `test_real_w114_paper_passes_full_chain` 漂移 ⇒ 测试内同步 + `assertIn` 锚守卫（锁件纸不回改，其余 51 行仍验真实原文）。
- **判据 +2**：`AppNavigationTest.popTransitionsReuseSlideDirectionWithoutDoubleNegation`（无 `-slideDirection(` + 恰 4 处 `val dir = slideDirection(`）+ `DockAutoExpandTest.switchingWhileDockActiveNeverAutoExpands`（负控）；`@Test` 1245 → **1247**。
- **行数**：相对 BASE 新增 +453 / 删除 −79 / 净增 +374；终态 **46225/49999（余 3774）**、app 1600/1600、core-design 9129/12600、core-design-liquid 4343/4400、core-overlay 725/900、feature-chat 3477/3520、feature-settings 3278/3500、core-chat-state 1417/1500。
- **真机行使**：7 张裁切脱敏截图 + 24 帧转场联系表（选完即收 / 返回自动展开 / 抽屉消隐中段与全开 / 设置页滚动态；端点副标题与端点管理行马赛克）。

## ③ 已裁决常量与判据谱系

- 硬顶：**49999**（第四次扩容，用户 2026-12-16 字面「现在批准全仓硬顶拓展至 49999 为上限」，取代 W114「第 3 次也是最后一次」封顶）；不结转、触顶只拆不拓纪律延续。
- pop 方向：`slideDirection(initial, target)` 在 pop 转场中已含方向（initial=被弹出页、target=归来页）⇒ push/pop 四转场统一直读，禁止再取负。
- 坞自动展开：`shouldAutoExpand(previous, next, placement, dockTarget, dockActive) = placement == Bottom && !dockTarget && !dockActive && previous != next`。
- 判据谱系：`AppNavigationTest` +1｜`DockAutoExpandTest` +1；`@Test` 1245 → **1247**（+2）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w130.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**46225/49999（余 3774）**；app 1600/1600；core-design 9129/12600；core-design-liquid 4343/4400；core-overlay 725/900；feature-chat 3477/3520；feature-settings 3278/3500；core-chat-state 1417/1500 |
| `g3_fulltest_w130.txt` | **1247/0/0/0**（EXPECTED_TESTS '1247' 同笔；+2） |
| `g6_selftest_w130.txt` | **52/52 PASS**（独占；BASE 克隆 + 工作树内容；纸 head = BASE = index base） |
| `g4_build_w130.txt` | BUILD SUCCESSFUL；APK **71141056** B；`bbcec6c17ea47f1e9c77a52f0ad1e2a0837ed94b9e7bf27fd55ccb5dd8da108e`；装机 sha256 逐字节一致 |
| `g5_device_w130.txt` | 7 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 + 未捕到如实 |
| `g2_w55_w130.txt` / `g7_secretgate_w130.txt` | 22 认领持平；三路 0（scanned=2231） |
| `g9_funcshare_w130.txt` | 新增行分类 **242/453 = 53.4%** ⚠️（<70%，合并波 KDoc 密集件；逐波如实登记） |
| `g10_python_tests_w130.txt` | **203** 条（fixture 漂移同步后全绿） |
| `verify_manifests_w130.txt` | manifests=72 rows=952 rc=0（终态见收尾批绿纸） |
| `shot_w130_*.png/jpg` ×7 | 脱敏截图（无本机路径/凭据/账号字段/设备型号/端点标识；端点副标题/端点管理行马赛克） |
| `MANIFEST_w130.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节） |

## ⑤ 外审与用户意见回执

- 用户字面「对刚才的 E F G H 进行全面分析及合并解冲突、跑测试、修失败」：四线全并、冲突三处解清、测试红三处（pop 方向 / 坞重开 / fixture 漂移）全修 ✅。
- 用户字面「老规矩进行本地功能 adb 调试……UI 可边视觉看边继续改准确」：真机复验「选完即收 / 返回自动展开 / 抽屉消隐」全链正常，24 帧联系表存证 ✅。
- 用户字面「老规矩推仓库及 CI 构建」：主批 + 收尾批 + `spec-w130` 资产（主批前上传、收尾批更新）⏳。
- 如实未行使：1:1 平移中段帧未捕到（设备端采样率慢于转场时长）；GlassTint 逐色相轮巡未做；端点管理/编辑页未入仓（含端点标识）；对话生成与端点切换刷新链路未重跑；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销待字面。
