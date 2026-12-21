# W128 验收物 — UI 大改波修复波（外审回馈 + 用户三项界面回馈）

## 一、功能验收

| 项 | 判据 | 结论 |
|---|---|---|
| 端点切换刷新（P1-1） | `ModelEndpointSheet` 写盘后 `onEndpointChanged` → `ChatRoute` 调 `refreshEndpoint()`（顶栏 / 徽标 / contextLimit 同刷） | ✅ 上会话真机：切端点确认后顶栏名称与输入栏徽标同步刷新 |
| 窗口档位守卫（P2-1） | 二段上下文档位切换走 `evaluateSwitch` + `decideSwitch`：BLOCKED 原因上屏、CONFIRM 弹 `EndpointConfirmDialog`；无活跃端点直接写 | ✅ 真机 32K/128K 二次确认框；G22 `evaluateSwitch` 赋值调用 = 2 保持 |
| 抽屉宽度接线（P2-2） | `LiquidDrawerState.onWidthChanged(DRAWER_WIDTH px)` + 已初始化按宽比例重锚 | ✅ 真机拖拽阈值行为正常；`LiquidDrawerShellTest` 对齐 |
| 判据补强 | `GlassMaterialPresetTest` 4 条 + `LiquidPopupTest` 2 条（+6）；`TiltTransitionTest` / `LiquidDrawerShellTest` 对齐实现 | ✅ fulltest **1212/0/0/0**（`EXPECTED_TESTS '1212'` 同笔） |
| 设置页大标题（用户回馈） | 去掉顶栏 Liquid 玻璃胶囊，只留文字 + 顶部 `ProgressiveVeil` 微模糊；滚动 72dp 标题由居中平移到左对齐、副标题淡出 | ✅ 真机初始/折叠两态（`shot_w128_settings_top` / `shot_w128_settings_folded`） |
| Tab 三档预设通透率（用户回馈） | `LiquidTabLayers` 三层 blur/lens 随 `blurK`/`refractionK` 乘算，底色 alpha 再乘 `alphaK` | ✅ 真机通透 vs 浓郁坞展开（`shot_w128_preset_translucent` / `shot_w128_preset_rich`），面板区域 meanRGB 差均值 3.58 |
| 垂直拉伸恢复（用户回馈） | `pressLayerBlock` 拉伸项 tanh 饱和 + 归位/按压弹簧加快 | ✅ 真机拖动中 148×146 → 161×170，松手即帧 148×146（`shot_w128_drag_mid` / `shot_w128_drag_recovered`） |
| 视觉修复（外审回馈） | 溢出菜单屏内 clamp（16dp）/实底 0.96/scrim；弹窗遮罩保底 0.9；skill 面板 256dp + 实底 + 随坞让位；抽屉 scrim 0.24 + 段缝实底；底缘 veil 覆盖坞带 + tintAlpha 保底 0.16；遮罩文字对比度提高；空态/副标题文案 | ✅ 真机与截图（上会话 + 本波）；`LiquidPopupTest` +2 |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W128 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | **45944/46000（余 56）**；`app` 1560/1600、`core-design` 8825/12600、`core-design-liquid` 4343/4400、`core-overlay` 715/900、`feature-chat` 3494/3520、`feature-settings` 3338/3500；相对 BASE 净增 +10（+390 / −380） |
| 2 | tip run 递归死结 | W127 收尾批 `eb3dfde` 双 run（Build `49550540352` / Secret `49550540259`，均 success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 收尾批同波登记；本波收尾批 tip run 由 W129 首笔补登 |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图 6 张裁切脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `eb3dfde` / commit=pending；收尾批回填主批 sha + 终态绿纸；CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **298/390 = 76.4%** ✅；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销）—— 用户显式派修复波（路径 B 续用） |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45944/46000** | `g1` |
| fulltest | **1212/0/0/0**（+6：GlassMaterialPresetTest 4 / LiquidPopupTest 2） | `g3` |
| selftest | **52/52 PASS**（独占；BASE 克隆 + 工作树内容） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71998088** B；`2f92049e…ec862`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2183） | `g2` / `g7` |
| verify | manifests=70 rows=916 rc=0（W128 MANIFEST 入链） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **298/390 = 76.4%** ✅ | `g9` |

## 四、真机行使（6 张裁切脱敏截图）

- `shot_w128_settings_top.png`：设置页初始态（无玻璃胶囊、标题居中 + 副标题）。
- `shot_w128_settings_folded.png`：滚动后标题左对齐、副标题淡出、顶部微模糊保留。
- `shot_w128_preset_translucent.png` / `shot_w128_preset_rich.png`：通透 / 浓郁档页签坞展开（面板区域 meanRGB 差均值 3.58）。
- `shot_w128_drag_mid.png` / `shot_w128_drag_recovered.png`：拖动中 161×170 / 松手恢复 148×146。
- 未捕到 / 未行使（如实）：弹簧恢复逐帧曲线未高速录屏；顶微模糊强度未做 ≥6dp 像素梯度测量；流式中压缩项置灰与对话生成未行使。
