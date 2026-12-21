# W130 派单卡 — UI 大改波合并（E/F/G/H 四线合并解冲突 + merge 订正 + 真机复验）

> **波次定性**：用户字面「现在启动下一 UI大改波，对刚才的 E F G H 进行全面分析及合并解冲突、跑测试、修失败；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建」；沿用老规矩本地编译 + 真机 adb 视觉行使 + 推仓库及 CI 构建。
> **BASE = `58a87f6`（W129 收尾批 / 最终证据树）**；W129 收尾批双 run（Build `49607893405` / Secret `49607893680`）本波主批首笔补登 w105 §五。
> 终态 **46225/49999（余 3774）**；`@Test` 1245 → **1247**（+2），Python 单测 **203** 条；功能占比 **242/453 = 53.4%** ⚠️（合并波 KDoc 密集件，≥70% 核算周期 ⓓ 待字面）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W130 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数硬顶 | **49999（第四次扩容，用户 2026-12-16 字面「现在批准全仓硬顶拓展至 49999 为上限」）** | **46225/49999（余 3774）**；app 1600/1600、core-design 9129/12600、core-design-liquid 4343/4400、core-overlay 725/900、feature-chat 3477/3520、feature-settings 3278/3500、core-chat-state 1417/1500；相对 BASE 净增 +374（新增 +453 / 删除 −79）；不结转、触顶只拆不拓纪律延续 |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W129 收尾批 `58a87f6` 双 run（Build `49607893405` success / Secret `49607893680` success）本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由本波收尾批同波登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；截图 7 张裁切脱敏入仓（端点副标题/端点管理行马赛克；端点管理页与编辑页未入仓） |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head = BASE = `58a87f6`、commit = pending；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 合并波实算 | 本波新增行功能占比 **242/453 = 53.4%** ⚠️（<70%：DrawerReveal +152 行中 74 KDoc 等 KDoc 密集件拉高分母；逐波登记不掩盖）；累计口径 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（2026-12-16 ⓐ 形态登记，非清账） | 本波即 UI 大改合并波；A–E 核销状态不变 |

## 一、四线合并解冲突（时序 = H → F → E → G）

| 批 | 线 | 内容 | 冲突与解法 |
|---|---|---|---|
| 批1 `a4bf3b4` | w130-H | 抽屉顶栏消隐完整形态（Tier 2 三段错峰）+ 硬顶 49999 + 证据 | 无冲突（首并） |
| 批2 `6eff519` | w130-F | 坞按钮 56dp 等高 + 双源收口 + 双侧判据 | `build.yml` EXPECTED_TESTS 冲突（H +5 ⇒ 1221 vs F +2 ⇒ 1218）⇒ 合并记法 **1223** |
| 批3 `ac2a237` | w130-E | 翻页 1:1 平移 + TabGlide 慢速胶囊 + 坞自动展开 | `build.yml` EXPECTED_TESTS 冲突 ⇒ 1223 + 11 = **1234** |
| 批4 `45a83c0` | w130-G | GlassTint 染色管线 + 15 调用点 + 硬顶 49999（与 H 同源双落） | `build.yml`（1234 + 11 = **1245**）+ `scripts/arch-guard.sh` / `scripts/arch-guard-selftest.sh` / `docs/notes/w101-line-budget-ruling.md` / `docs/01-architecture.md` 四文件冲突（G/H 两分支独立落地同一扩容）⇒ 四文件取 G 版（内容同源），build.yml 手工合并 |

## 二、merge 订正（合并后真机/测试暴露 ⇒ 本波修复）

| # | 问题 | 根因 | 修复 | 判据 |
|---|---|---|---|---|
| 1 | pop 返回与推进同向左移 | `popEnter`/`popExit` 对 `slideDirection` **双重取反**：pop 的 initial/target 已是「被弹出页 → 归来页」，`slideDirection` 自身即反向，再取负把返回方向翻回推进方向 | `AppNavHost` 四处转场一律直接读 `slideDirection`，删两处负号；KDoc 同步订正 | `AppNavigationTest.popTransitionsReuseSlideDirectionWithoutDoubleNegation`（源码形态：无 `-slideDirection(` + 恰 4 处 `val dir = slideDirection(`） |
| 2 | 点选切页坞重开（「选完即收」被抵消） | `shouldAutoExpand` 只看 `dockTarget`：点选切页同帧 `dockTarget=false` 但 `dockState` 仍在展开/收起动画中（`active=true`）⇒ `LaunchedEffect` 误触自动展开 | `shouldAutoExpand` 增 `dockActive` 参；`AppScaffold` 传 `dockState.active` | `DockAutoExpandTest.switchingWhileDockActiveNeverAutoExpands`（负控） |
| 3 | Python 套件红 1 例 | G 线扩容同笔改写 G10 CASE 描述（「主值仍是 46000」→「49999」），W114 历史纸 fixture 单行漂移 | `test_real_w114_paper_passes_full_chain` 内对该单行做**已记录漂移同步**（assertIn 锚守卫；锁件纸不回改，其余 51 行仍验真实原文） | 全套 **203** 条 OK |

## 三、改动清单（四线 + 订正）

| 面 | 项 | 落点 | 验证 |
|---|---|---|---|
| H 线 | 抽屉顶栏消隐完整形态（Tier 2 三段错峰） | `DrawerReveal.kt`（+152） | 真机中段/全开截图 |
| F 线 | 坞按钮与输入栏 56dp 等高 + 双源收口 | `GlassTopBar` / `TabDockHost` / `DockInsetTest` | 真机底部几何 + 判据 |
| E 线 | 翻页 1:1 整页平移（零 fadeIn/fadeOut）+ TabGlide 慢速胶囊 + 坞自动展开 | `AppNavHost` / `AppNavigation` / `LiquidMotion` | 真机转场联系表 + `DockAutoExpandTest` 5 条 + `LiquidMotionTabGlideTest` 4 条 |
| G 线 | GlassTint 染色管线（`liquidGlass(tint:)`）+ 15 调用点语义着色 | `GlassColorScheme` / `GlassButton` / `GlassChip` / `GlassSegmented` | `GlassTintPairTest` 6 + `GlassTintCallSitesTest` 5 |
| 订正 | pop 方向 + 坞 active 门 | `AppNavHost` / `AppNavigation` / `AppScaffold` | 判据 +2；真机复验 §四 |
| 常量 | `EXPECTED_TESTS '1247'`、`CURRENT_WAVE '130'`、`RECONCILE_SPEC_SHA` 随 numbers.json 更新 | `.github/workflows/build.yml` | CI 对账 |

## 四、本地 adb 调试与真机复验

- 构建：`bash scripts/localbuild.sh :app:assembleDebug` ⇒ APK **71141056** B `bbcec6c17ea47f1e9c77a52f0ad1e2a0837ed94b9e7bf27fd55ccb5dd8da108e`；`pm path` → `exec-out cat` sha256 与本地逐字节一致。
- 复验链：坞展开 → 点「设置」页签 ⇒ 同帧收起（订正 2 生效）；设置页系统返回 ⇒ 对话页 + 坞自动展开；抽屉边缘拖动中段顶栏消隐；24 帧联系表全链。
- 截图 7 张入仓（端点副标题/端点管理行马赛克；端点管理页/编辑页行使过但未入仓）。

## 五、闸门与证据（`evidence/raw/w130/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46225/49999（余 3774）** | `g1` |
| fulltest | **1247/0/0/0**（EXPECTED_TESTS '1247' 同笔；+2） | `g3` |
| selftest | **52/52 PASS**（独占；BASE 克隆 + 工作树内容） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71141056** B；`bbcec6c1…8da108e`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2231） | `g2` / `g7` |
| verify | manifests=72 rows=952 rc=0（W130 MANIFEST 18 rows 入链；终态绿纸随收尾批） | `verify` |
| Python | **203** 条（fixture 漂移同步后全绿） | `g10` |
| 功能占比 | **242/453 = 53.4%** ⚠️（<70%，合并波 KDoc 密集件；逐波如实登记） | `g9` |
| 真机 | 7 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 + 未捕到如实 | `g5` |

**机器对账锚句（number-reconcile target 用）**：`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**46225/49999（余 3774）**；`fulltest` **1247/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2231）；APK **71141056** B；Python 单测 **203** 条；功能占比 **53.4%**。

## 六、未行使 / 如实边界

- 1:1 平移中段帧未捕到（设备端采样率慢于转场时长）；以 24 帧联系表 + 前后态呈报，逐帧时间线未做。
- GlassTint 多色逐色相轮巡未做；端点管理/编辑页未入仓（含端点标识）。
- 对话生成/端点切换刷新链路未重跑（W128/W129 已验证）。
- 累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销等待字面，不代裁；`W130` 段零新增挂账号 / 零销账。

## 七、交外审制品

**唯一入口 = 仓内 `evidence/raw/w130/index.md`**（五段形态）。不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat /「建议下一链做什么」。
