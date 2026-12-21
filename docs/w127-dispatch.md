# W127 派单卡 — UI 大改波（A/B/C/D 四线合并批）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在启动下一 UI大改波，对刚才的 A B C D 进行全面分析及合并解冲突、跑测试、修失败；老规矩进行本地功能 adb调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建……回灌脱敏（现在可进行截图与回灌脱敏截图）deviceLogTail 以及脱敏截图，不回灌整段 logcat，不回灌凭据/未打码账号字段。收尾契约验收物」。
> **本波 = 四线合并批**：把并行四分支 `w127-A`（底栏拆分 + 尺寸弹簧基建 + ⑥⑧）、`w127-B`（④ 页签坞收口）、`w128-C`（玻璃视觉修正 + 溢出菜单接入）、`w129-D`（3D 透视转场 + 读侧判据）合并进 `main`，解冲突、收行数、跑全量闸门与真机巡检。
> **BASE = `e361916`（W126 文档批 tip）**。四线合并后触顶（46619/46000，超 619；app 1696/1600，超 96）⇒ 按硬顶只拆不拓：仅压缩本波新增/修改文件的 KDoc 与注释（功能代码与判据锚点零改动），终态 **45934/46000（余 66）**、app 1552/1600。
> `@Test` 1172 → **1206**（+34）；Python 单测 **203**（持平）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W127 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（绝对硬顶） | 触顶只拆不拓 | **45934/46000（余 66）**；四线合并峰值 46619 ⇒ KDoc 压缩回落后净增 +372（新增 +2001 / 删除 −1629）；`app` 1552/1600、`core-design` 8805/12600、`core-overlay` 705/900、`feature-chat` 3503/3520 |
| 2 | tip run 递归死结 | 执行口径维持 | W126 收尾批 `b8ded6e` 双 run（Build `49454713226` / Secret `49454713365`）与本波 BASE `e361916` 的 Secret 单 run（`49457722408`，纯 docs 既定口径）本波首笔补登（w105 §五）；本波 tip 由下一波首笔补 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波截图 7 张脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能波 | 本波新增行分类 **1504/2001 = 75.2%** ✅（本波 ≥70% 达标）；累计口径仍 ⚠️（周期/截止波/补救待字面，不代裁） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销） | **用户显式越过**（路径 B，W125/W126 同款形态续用）；不等于 A–E 核销 |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| 合并四线 | 「对刚才的 A B C D 进行全面分析及合并解冲突、跑测试、修失败」 | 四个分支 `--no-ff` 依次并入 `main`（仅 `build.yml` 冲突，按四线测试增量求和解决）；全量闸门与真机巡检逐一收口 |
| 本地 adb 调试 | 「老规矩进行本地功能 adb调试（工作空间里编译工具），UI 可边视觉看边继续改准确」 | 本地构建 debug APK（装机 sha256 逐字节一致）+ 7 张脱敏截图 + 行使清单（§三） |
| 推送与 CI | 「老规矩推仓库及 CI 构建」 | 主批 + 收尾批 + release `spec-w127` 资产（主批前上传） |
| 收尾 | 「收尾契约验收物」 | index 五段 + 三术语 + 证据链 + 台账段 |
| 隐私 | 「回灌脱敏（现在可进行截图与回灌脱敏截图）deviceLogTail 以及脱敏截图，不回灌整段 logcat，不回灌凭据/未打码账号字段」 | 截图 7 张入仓（无本机路径/凭据/账号字段/设备型号）；deviceLogTail 6 行（journal 形态安全）；未回灌整段 logcat |

## 二、四线并入与冲突处置

| 线 | 分支 tip | 并入内容 | 判据/验证 |
|---|---|---|---|
| A 线 | `af01566` | W2U-2 拆分 `LiquidBottomTabs` → 壳/Geometry/DragHost/Layers 四文件 + `SpringSize` 三档 + ⑥ panelOffset 4→12dp + ⑧ rim 柔化 + 例外摘除/selftest 控件改写 | `SpringSizeTest` 8；arch-guard G10/G11 复测 |
| B 线 | `80adcc9` | 批0 瘦身 + `LiquidTabDockState` 三态机 + `TabDockHost` 壳层浮层 + `twoStageBack` 外提 + `dockLeadingInset` 输入栏让位 | `LiquidTabDockStateTest` 9；真机页签坞全链 |
| C 线 | `c1cb256` | 按钮拆开 v2（GlassTopBar/LiquidDialog/ConversationDrawer/ChatTopBar）+ `LiquidPopup` 4 缺口 + 溢出菜单接入 + 结构判据 | `LiquidPopupTest` +6 / `GlassSplitStructureTest` 2 / `PressOnlyZeroHitTest` 1；真机溢出菜单/弹窗/抽屉 |
| D 线 | `743a12e` | 3D 透视转场 `TiltTransition`（CHAT/Diagnostics 两页）+ `BranchReturnOpsTest` 读侧 characterization 判据 1 | `TiltTransitionTest` 7（7/7 必红变异）；真机页面切换正常 |

- **冲突**：仅 `.github/workflows/build.yml`（A/B/C/D 各自 `EXPECTED_TESTS` 与注释冲突），按 `1172 + 8 + 9 + 9 + 8 = 1206` 统一；其余 14 个文件无重叠冲突。
- **行数处置**：合并峰值 46619/46000 超 619、`app` 1696/1600 超 96 ⇒ 仅压缩本波新增/修改文件 KDoc 与注释（不改功能代码与结构判据锚点），终态 45934/46000（余 66）、app 1552/1600。
- **验证**：本地 `:app:compileDebugKotlin` / `arch-guard` / `fulltest` / `w55` / `w46` / `verify-manifests` / `selftest` 全绿；真机装机身份逐字节一致。

## 三、真机行使（装机身份核验后）

| 项 | 结果 |
|---|---|
| C 顶栏三段拆分 | ✅ 导航圆玻璃 / 标题玻璃条 / 溢出·沙箱·新建独立圆玻璃，段间 8dp（`shot_w127_topbar`） |
| C 溢出菜单 LiquidPopup | ✅ 锚点右对齐弹出 + 返回键关菜单不退页 + 点外关闭不穿透；⛔ 首帧 blob 逐帧/0.27s 时长未高速录屏（如实） |
| B 页签坞三态机 | ✅ 单按钮 → 展开两档面板（输入栏让位 48dp → 全宽联动）；2.5s 不自动收起；点设置两次点击切页并收；点外收起；返回键先收坞 |
| C 会话抽屉三段 | ✅ header 玻璃段 + 「新建对话」独立胶囊（白族）+ 列表玻璃段（`shot_w127_drawer`）；点 scrim 关闭 |
| C LiquidDialog actions 外置 | ✅ 切换端点确认弹窗：取消/切换胶囊在玻璃面板外 8dp（`shot_w127_dialog_actions`） |
| C 顶栏标题对齐 | ✅ 设置页无槽位时标题居中（fillMaxWidth 生效，`shot_w127_settings`） |
| D 3D 透视转场 | ✅ 对话 ↔ 设置导航正常；⚠️ rotationX 倾斜中间帧未捕到（screencap 慢于 300ms tween，连拍 6 帧未捕获） |

## 四、判据与证据（`evidence/raw/w127/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45934/46000（余 66）** | `g1` |
| fulltest | **1206/0/0/0**（EXPECTED_TESTS '1206' 同笔） | `g3` |
| selftest | **52/52 PASS**（独占；在 BASE 克隆 + 合并树内容上行使） | `g6` |
| 编译 | BUILD SUCCESSFUL；APK **71129804** B；`fee33d25…f2a2`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2165） | `g2` / `g7` |
| verify | manifests=69 rows=899 rc=0（W127 MANIFEST 入链） | `verify` |
| Python | **203** | `g10` |
| 功能占比 | 新增行 **1504/2001 = 75.2%** ✅ | `g9` |
| 真机 | 7 张脱敏截图 + journal 尾 6 行 + 行使清单 | `g5` |

## 五、未行使 / 如实边界

- 溢出菜单首帧 blob 逐帧与 0.27s 时长、3D rotationX 中间帧未高速录屏（screencap 时序限制）；≥6dp 像素梯度行未逐像素测量。
- 流式中「压缩上下文」置灰态、端到端对话生成未跑（本波 UI 形态合并批，不消耗模型额度）。
- `core-design-liquid` 封死未碰；`SizeBudgetHysteresis` 生产挂接未做（A 线如实边界）；D 线 P1-1/P2-1 生产修复仍挂账（读侧判据已补强）。
- 累计 ≥70% 口径 / 隐私历史重写 / 销账三件套等待字面，不代裁。
