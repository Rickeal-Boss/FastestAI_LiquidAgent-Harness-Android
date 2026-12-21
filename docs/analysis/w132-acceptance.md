# W132 验收物 — UI 大改合并波（A/B/C/D 四线合并解冲突 + 本地真机复验 + 推送 CI）

## 一、四线验收（逐项）

| 线 | 项 | 判据 | 结论 |
|---|---|---|---|
| A 柔光 | 双层光内核（ShadowHalo + 双 pass + inflate 预算 + halo α 乘链） | `GlassGlowTest` 12 + `GlassLayerBudgetInflateTest` 3（变异全必红） | ✅ JVM 全绿；真机静态观感 `shot_w132_chat_glow`（逐档调参 ⚠️） |
| A 柔光 | 通透渐变 0.92→0.88 + 容器色 `#1D4ED8`/`#B42A2A` + sRGB 逐分量 | `GlassTintPairTest` 9（两端断言 + 旧值负控；Compose Oklab lerp 陷阱订正） | ✅ |
| B 对比度 | `ChatParamsSheet` 就地读 overlay 色（外层浅色快照根因修复） | `OverlayDialogCaptureTest` 3（作用域敏感扫描 + provider 契约）；`OverlayContrastMathTest` 3 | ✅ JVM + 真机浅/深双主题 `shot_w132_params_dialog(_dark)`；像素采样 ≈9.9:1 / ≈18.5:1 |
| C 端点 | A′ 行内展开档位（收起=标题+当前值+箭头；展开=6 档+✓+箭头旋转；二段删平铺） | `CapExpandRowStructureTest` 3 | ✅ JVM + 真机 `shot_w132_endpoint_cap_collapsed/expanded` + `shot_w132_endpoint_config_section` |
| C 端点 | B1 去压暗（删 LiquidPopup 全屏 scrim，保留外点关闭）+ C1 触发钮动效 + C2 入场位移轴 | `PopupDimmingRemovedTest` 2 + `GlassTriggerFxTest` 6 | ✅ JVM；真机 `shot_w132_popup_no_dim` 背景亮度 241.00 vs 241.00（零压暗）；触发钮/入场动画中段帧未捕到（如实） |
| D 消隐 | 顶栏条带前景重绘（`foregroundRepaintEnabled` 三闸 + clipRect 条带 drawContent） | `OverlayBlurMathTest` 7（含新四断言） | ✅ JVM 变异必红 + 真机 `shot_w132_drawer_mid_reveal`（右侧顶栏区域模糊消隐） |
| 合并 | build.yml 冲突三次解（1269→1270→1276→1287）、feature-chat 超限 3 行修复回 3520 | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；fulltest **1287/0/0/0** | ✅ |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W132 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数硬顶 | **46823/49999（余 3176）**；相对 BASE 新增 +670 / 删除 −178 / 净增 +492；core-design-liquid 4377/4400（余 23）、core-design 9584/12600、feature-chat 3520/3520（贴线）、feature-settings 3325/3500、app 1599/1600、core-overlay 745/900、core-chat-state 1417/1500、core-chat-history 413/600、core-chat 549/680 |
| 2 | tip run 递归死结 | W131 末批 `afe656d` 双 run（Build `50022665194` / Secret `50022665372`，success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 同波登记；本波收尾批 tip run 由下一波首笔补登（契约㉒） |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图 9 张裁切/马赛克脱敏入仓（端点列表行与顶栏胶囊端点副标题马赛克；端点编辑页/账号字段未入仓） |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `afe656d` / commit=pending；收尾批回填唯一 Build 绿提交 + 终态绿纸；CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **304/670 = 45.4%** ⚠️（<70%：四线 KDoc 密集件拉高分母，逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（2026-12-16 ⓐ 形态登记，非清账）；A–E 核销状态不变 |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46823/49999** | `g1` |
| fulltest | **1287/0/0/0**（+35：A +17 / B +6 / C +11 / D +1） | `g3` |
| selftest | **52/52 PASS**（独占；head=BASE 本地 clone + 工作树 overlay） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **72063428** B；`17b69367e2b20727e93be6e777e8d953d5a6c323c707f8bb590b775304417c71`；装机逐字节一致 | `g4` |
| w55 / w46 | 14 锚点 / 22 认领 / 11 哨兵（持平）；三路 0（scanned=2308） | `g2` / `g7` |
| verify | manifests=75 rows=999 rc=0（终态见收尾批绿纸） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **304/670 = 45.4%** ⚠️ | `g9` |

**机器对账锚句（number-reconcile target 用）**：`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**46823/49999（余 3176）**；`fulltest` **1287/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2308）；APK **72063428** B；Python **203** 条；功能占比 **45.4%**。

## 四、真机行使（9 张裁切/马赛克脱敏截图）

- `shot_w132_chat_glow.png`：对话页柔光静态观感（顶栏钮/输入胶囊/底栏光晕；胶囊端点副标题马赛克）。
- `shot_w132_popup_no_dim.png`：溢出菜单打开、背景零压暗（像素实测 241.00 vs 241.00）。
- `shot_w132_params_dialog.png`：对话参数弹窗浅色 — 白族文字可读。
- `shot_w132_params_dialog_dark.png`：同弹窗深色。
- `shot_w132_endpoint_cap_collapsed.png`：端点弹窗一段 — 上下文档位行内展开行（收起）。
- `shot_w132_endpoint_cap_expanded.png`：展开 6 档 + ✓ 1M + 箭头向上。
- `shot_w132_endpoint_config_section.png`：二段仅思考强度。
- `shot_w132_drawer_open.png`：抽屉全开、状态栏浅色图标。
- `shot_w132_drawer_mid_reveal.png`：抽屉滑出中段顶栏消隐。
- 未捕到 / 未行使（如实）：C1/C2 动画中段帧（瞬态 ~200ms）；A 线逐档 halo 数值真机调参；journal 本波无新 run（mtime 未推进）；未回灌整段 logcat。

## 五、如实订正

1. B 线过程证据移入 `evidence/raw/w132/lines-b/`（顶层证据面按终态实跑重生成，避免与 ⑩″ 时间线锚/MANIFEST 冲突）。
2. `output/C.md` 的 worktree 本机路径脱敏为 `<workspace>/wt-w132-C`（w46 首跑红因）。
3. feature-chat 合并后 3523/3520 超限，按先例 KDoc 压缩 3 行回 3520（未调上限）；根因系 B 线注释净值 +3。
4. 未代裁：胶囊截断 / 预设差异弱 / 指示胶囊未染色 / 发送键对比度 / C 级语义色 / SandboxFilesScreen 同型违规 / 逐档真机校准维持 ⓓ/ⓒ。
