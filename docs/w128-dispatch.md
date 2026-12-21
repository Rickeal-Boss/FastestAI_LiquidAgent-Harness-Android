# W128 派单卡 — UI 大改波修复波（外审回馈 + 用户三项界面回馈）

> **波次定性**：用户字面「现在执行 UI大改波修复波（外审有了回馈）……老规矩进行本地功能 adb调试（工作空间里编译工具），UI 可边视觉看边改准确；老规矩推仓库及 CI 构建」；随后追加三项界面回馈：设置页顶栏去 Liquid（只留文字 + 顶微模糊，居中 → 下滚左对齐）、玻璃三档预设要改 Tab 下方通透率、上下垂直拉伸恢复停留过长。
> **BASE = `eb3dfde`（W127 收尾批 tip）**；W127 收尾批双 run（Build `49550540352` / Secret `49550540259`）本波主批补登 w105 §五。
> 终态 **45944/46000（余 56）**；`@Test` 1206 → **1212**（+6），Python 单测 **203** 条；功能占比 **298/390 = 76.4%**。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W128 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（绝对硬顶） | 只拆不拓 | **45944/46000（余 56）**；app 1560/1600、core-design 8825/12600、core-design-liquid 4343/4400、core-overlay 715/900、feature-chat 3494/3520、feature-settings 3338/3500；相对 BASE 净增 +10（新增 +390 / 删除 −380，仅 KDoc/注释压缩收敛，功能代码未回退） |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W127 收尾批 `eb3dfde` 双 run（Build `49550540352` success / Secret `49550540259` success）本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由本波收尾批同波登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；截图 6 张裁切脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head = BASE = `eb3dfde`、commit = pending；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能波 | 本波新增行功能占比 **298/390 = 76.4%** ✅（≥70%）；累计口径 ⚠️ 待字面（周期/截止波/补救不代裁） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销） | **用户显式继续派修复波**（路径 B 续用）；不等于 A–E 核销 |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| 外审反馈修复 | 「执行 UI大改波修复波（外审有了回馈）」 | 功能面：端点切换/窗口档位写盘后回调刷新 ChatViewModel（P1-1）、窗口档位切换同走 W7 守卫（P2-1）、抽屉宽度接 `DRAWER_WIDTH` 并按比例重锚（P2-2）；判据补强 6 条；视觉面：溢出菜单定位/clamp/实底、弹窗实底、skill 面板宽/实底、抽屉 scrim 与缝隙、底缘 veil 覆盖坞带、对比度等 |
| 设置页顶栏 | 「去除这个 Liquid 此处只保留文字（保留顶的微模糊），并同步改为这种动效（顶上则是居中文字向下滑动则渐变为文字左对齐）」 | `GlassTopBar` 增 `titleGlass` / `collapseProgress`；设置页无玻璃大标题 + 顶部 `ProgressiveVeil`（录滚动视口、面积守卫 ≤4,000,000 px）+ 滚动 72dp 标题从居中平移到左对齐、副标题淡出；真机两态截图 |
| Tab 预设通透率 | 「玻璃三档预设没有更改此 Tab 下方的通透率」 | `LiquidTabLayers` 三层 blur/lens 随预设 `blurK`/`refractionK` 乘算，面板/回显底色 alpha 再乘 `alphaK`（通透 0.23 / 均衡 0.36 / 浓郁 0.56）；真机通透 vs 浓郁两档截图 meanRGB 差均值 3.58 |
| 垂直拉伸恢复 | 「上下垂直拉伸态到恢复停留过长的问题仍未解决」 | `pressLayerBlock` 拉伸项 tanh 饱和（上限 ≈ maxScale/控件高 ≈ 8%）；`PressSpring` 0.65/480、`OffsetSettleSpring` 0.72/540；真机按住上拖 560px 按钮 148×146 → 161×170，松手即帧恢复 148×146 |
| 本地 adb 调试 | 「工作空间里编译工具……边视觉看边改准确」 | 本地构建 APK **71998088** B `2f92049e…ec862`，`pm path` → `exec-out cat` sha256 逐字节一致；6 张裁切脱敏截图 |
| 推送 / CI | 「老规矩推仓库及 CI 构建」 | 主批（代码 + 证据 + 文档 + build.yml 常量）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸）；release `spec-w128` 资产主批前上传、收尾批更新 |
| 收尾契约 | 「收尾契约验收物」 | index 五段 + 三术语 + 证据链 + 台账 W128 段 |

## 二、修复清单（外审回馈 + 用户三项）

| 面 | 项 | 落点 | 验证 |
|---|---|---|---|
| 功能 P1-1 | 端点切换后顶栏/徽标/窗口上限不刷新 | `ModelEndpointSheet` 回写后回调 `onEndpointChanged` → `ChatRoute` `viewModel.refreshEndpoint()` | 真机切换确认后顶栏/徽标同步（上会话截图） |
| 功能 P2-1 | 模型配置段窗口档位绕开切换守卫 | `ModelEndpointSheet` 二段上下文档位走 `guard(target, value)`：BLOCKED 上屏原因、CONFIRM `EndpointConfirmDialog` 二次确认；无活跃端点直接写 | 真机 32K/128K 确认框；`evaluateSwitch` G22 调用点 = 2 |
| 功能 P2-2 | 抽屉宽度误接全屏根宽 | `LiquidDrawerShell` 回填 `DRAWER_WIDTH` px；`LiquidDrawerState.onWidthChanged` 按比例重锚 | `LiquidDrawerShellTest` 更新；真机拖拽（上会话 540px 阈值） |
| 功能/视觉 | 溢出菜单左缘裁 4dp + 透字 | `LiquidPopupProgress.placementOffsetTopEnd` 屏内 clamp（`SCREEN_MARGIN=16dp`）+ 实底 0.96 + scrim 0.28；`ChatTopBar` 锚点 `boundsInWindow` | `LiquidPopupTest` +2；真机菜单截图 |
| 视觉 | 双层弹窗透出下层文字 | `LiquidDialog` 遮罩 `maxOf(overlayOpacity, 0.9f)`、`LiquidPopup` 实底 | 真机切换端点确认框 |
| 视觉 | skill 面板裁角/透字/错位 | `ChatInputBar` 面板宽 256dp + 实底 0.96 + `dockLeadingInset` | 真机 `/` 触发 |
| 视觉 | 抽屉 scrim 过灰 + 段缝亮带 | `LiquidDrawerState.scrimAlpha` 0.32→0.24；`ConversationDrawer` 缝隙实底 0.5 | `LiquidDrawerShellTest` |
| 视觉 | 底缘 veil 在坞带上方硬截断 / 通透档标签不可读 | `AppScaffold` 底缘 `tintAlpha` 保底 0.16 + `veilHeight = overlay + 32dp` | 真机设置页底部 |
| 视觉 | 顶栏/遮罩文字对比度 | `GlassColorScheme` `onOverlayMuted` 0xB3→0xCC、`onOverlaySubtle` 0x8F→0xA6；`GlassTopBar` 左右 12→8dp | 截图可读性 |
| 视觉 | 设置页无玻璃大标题 + 顶微模糊 + 折叠动效（本波追加） | `GlassTopBar`（`titleGlass=false` / `collapseProgress`）+ `SettingsScreen` header 抽 `SettingsHeader` 守 G11 + 顶 `ProgressiveVeil` | 真机初始/折叠两态截图 |
| 视觉 | Tab 三档预设未改通透率（本波追加） | `LiquidTabLayers` 三层 blur/lens ×预设因子、底色 alpha ×alphaK² | 真机两档对比 meanRGB 3.58 |
| 手感 | 垂直拉伸过大且归位拖尾（本波追加） | `GlassPressLayer` tanh 饱和 + `InteractiveHighlight` 弹簧 0.65/480、0.72/540 | 真机拖动/松手尺寸对照 |
| 判据 | 功能面 6 条补强 | `GlassMaterialPresetTest` 4；`LiquidPopupTest` +2；`TiltTransitionTest`/`LiquidDrawerShellTest` 对齐实现 | fulltest **1212/0/0/0**（EXPECTED_TESTS '1212' 同笔） |
| 文案 | 空态/端点/设置副标题 | `chat_start_body`「回复边生成边显示」、config entry 短文案、设置副标题「端点 · 上下文 · 外观 · 关于」 | 截图 |

## 三、行数与判据

- 硬顶 46000：本波以 KDoc/注释压缩换空间（`GlassTopBar` / `SettingsScreen` / `InteractiveHighlight` / `GlassPressLayer` / `LiquidTabLayers`），终态 **45944/46000（余 56）**。
- 方法体积：`SettingsScreen` 主函数抽出 `SettingsHeader` 后 120 行（上限 120）、`GlassTopBar` 120 行；G11 例外 5 条不动。
- 判据新增：`GlassMaterialPresetTest` 4 条（预设单调性 / `of()` 乘算与 coerce / BALANCED 恒等 / `fromStorage` 回落）；`LiquidPopupTest` +2（`contentAlphaEndpointsHaveZeroSlope`、`placementOffsetTopEndClampsLeftEdgeIntoMargin`）。

## 四、闸门与证据（`evidence/raw/w128/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45944/46000（余 56）** | `g1` |
| fulltest | **1212/0/0/0**（EXPECTED_TESTS '1212' 同笔） | `g3` |
| selftest | **52/52 PASS**（独占；BASE 克隆 + 工作树内容） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71998088** B；`2f92049e…ec862`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2183） | `g2` / `g7` |
| verify | manifests=70 rows=916 rc=0（W128 MANIFEST 入链） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **298/390 = 76.4%** ✅ | `g9` |
| 真机 | 6 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 | `g5` |

## 五、未行使 / 如实边界

- 弹簧恢复逐帧曲线未高速录屏（仅拖动中/松手恢复两态截图对照，无专门弹簧数值 JVM 判据）；设置页顶微模糊强度未做 ≥6dp 像素梯度测量。
- 流式中「压缩上下文」置灰态、端到端对话生成未跑（不消耗端点额度）。
- `core-design-liquid` 仅改 `InteractiveHighlight` 弹簧常量；`SizeBudgetHysteresis` 生产挂接维持未做。
- 累计 ≥70% 口径 / 隐私历史重写 / 销账三件套等待字面，不代裁；`W128` 段零新增挂账号 / 零销账。

## 六、交外审制品

**唯一入口 = 仓内 `evidence/raw/w128/index.md`**（五段形态）。不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat /「建议下一链做什么」。
