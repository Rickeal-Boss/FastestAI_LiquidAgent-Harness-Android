# W132 派单卡 — UI 大改合并波（A/B/C/D 四线合并解冲突 + 本地真机复验 + 推送 CI）

> **波次定性**：用户字面「现在启动下一 UI大改波，对刚才的 A B C D 进行全面分析及合并解冲突、跑测试、修失败；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建」。老规矩本地编译 + 真机 adb 视觉行使 + 推送 CI。
> **BASE = `afe656d`（W131 收尾批4 / 最终证据树）**；W131 末批双 run（Build `50022665194` / Secret `50022665372`，均 success，`created` 2026-12-17T09:38:52Z）本波主批首笔补登 w105 §五。
> 终态 **46823/49999（余 3176）**；`@Test` 1252 → **1287**（+35）；Python 单测 **203** 条；功能占比 **304/670 = 45.4%** ⚠️（四线 KDoc 密集，≥70% 核算周期仍 ⓓ 待字面）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W132 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数硬顶 | **49999（第四次扩容延续）** | **46823/49999（余 3176）**；相对 BASE 新增 +670 / 删除 −178 / 净增 +492；core-design-liquid 4377/4400（余 23）、core-design 9584/12600、feature-chat 3520/3520（贴线）、feature-settings 3325/3500、app 1599/1600、core-overlay 745/900、core-chat-state 1417/1500、core-chat-history 413/600、core-chat 549/680；不结转、触顶只拆不拓 |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W131 末批 `afe656d` 双 run（Build `50022665194` success / Secret `50022665372` success）本波主批首笔补登 w105 §五；本波收尾批含 evidence ⇒ 主批 tip 双 run 由本波收尾批同波登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；截图 9 张裁切/马赛克脱敏入仓（端点列表行与顶栏胶囊端点副标题马赛克；端点编辑页/账号字段未入仓） |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head = BASE = `afe656d`、commit = pending；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 合并波实算 | 本波新增行功能占比 **304/670 = 45.4%** ⚠️（<70%：四线 KDoc 密集——GlassGlow/ShadowHalo 双层光论证、GlassTriggerFx 规格、OverlayBackdropBlur 前景重绘三闸、B 线作用域判据说明等；逐波登记不掩盖）；累计口径 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（2026-12-16 ⓐ 形态登记，非清账） | 本波为 UI 大改合并波（用户字面启动）；A–E 核销状态不变 |

## 一、四线分析与合并（A → D → B → C）

### 1.1 四线交付摘要（各自分支原样）

| 线 | 分支 tip | 内容 | 判据 |
|---|---|---|---|
| A 柔光 | `3723cd5` → `c5957e8` | W135 v2 九裁决：`ShadowHalo` 双层光（contact 暗影 + accent 蓝 halo，单 record 双 pass，预算按 inflate 后判）、`GlassGlow.kt` 八档表 + sRGB 逐分量渐变、`liquidGlass(glow=true)` 默认 + `rememberGlassShadowState`、0.92→0.88、浅容器色 `#1D4ED8`/`#B42A2A`、GlassSurface/SettingRow/Segmented/TabLayers/Dialog 接线 | `GlassGlowTest` 12 + `GlassLayerBudgetInflateTest` 3 + `GlassTintPairTest` +2 = +17 |
| B 对比度 | `156c6e0` → `da86401` → `a90553a` | `ChatParamsSheet` 删 provider 外浅色快照 val、content 4 处 Text 就地读 `LocalGlassColors.current.onGlassMuted`；作用域敏感扫描器 + 对比度复合判据 | `OverlayDialogCaptureTest` 3 + `OverlayContrastMathTest` 3 = +6 |
| C 端点菜单 | `9cc4a50` | W134 三需求：`CapExpandRow` 内联档位（animateContentSize + ✓ + 箭头旋转，二段删平铺只留思考强度）、`GlassTriggerFx.kt` 触发钮 spring 动效、`LiquidPopup` 删全屏 scrim（保留外点关闭）+ `entryTranslationY` 位移轴 | `GlassTriggerFxTest` 6 + `CapExpandRowStructureTest` 3 + `PopupDimmingRemovedTest` 2 = +11 |
| D 消隐修复 | `5dcf384` | W129 顶栏消隐视觉未生效根因修复：`OverlayBackdropBlur` 缩略图覆盖管线在 `coverFrom≈0.07` 后跳过 drawContent ⇒ 顶栏条带前景重绘（`foregroundRepaintEnabled` 三闸 + clipRect 条带 drawContent） | `OverlayBlurMathTest` +1 = +1 |

### 1.2 合并顺序与冲突解决

顺序 **A → D → B → C**（最紧模块优先原则的逆序：A 最大最稳先入，C 最后对 feature-chat 余量），四批均 `--no-ff`：

| 合并批 | 提交 | build.yml 冲突解决 |
|---|---|---|
| A | `256de2a` | 无冲突（EXPECTED_TESTS 1252 → 1269） |
| D | `d2f0699` | build.yml EXPECTED_TESTS：A 1269 + D 1 = **1270** |
| B | `4d0b4e4` | build.yml EXPECTED_TESTS：1270 + 6 = **1276**；B 线证据件移入 `evidence/raw/w132/lines-b/`（见 §1.4） |
| C | `aa7324c` | build.yml EXPECTED_TESTS：1276 + 11 = **1287**；CURRENT_WAVE 131 → **132**（C 线已带） |

- **语义交叉复核**：A∩C 不撞文件（A 对 `LiquidPopup.kt` 零改动，C 删 scrim + 位移轴）；B 的扫描器覆盖 7 文件 / 9 调用点，C 未新增/移动 `LiquidDialog` 调用点；A 的容器色重定只影响 `GlassTintPairTest`（A 已同笔订正两端断言与旧值负控）；四线测试文件零重名、主源文件零同 hunk 冲突。
- **合并后修复**：G10 实测 feature-chat **3523/3520**（B 线 +3 行根因注释净值）⇒ 按 W130/E 先例压缩 `ChatParamsSheet` 根因注释 4→1 行（行为/判据零改），回 **3520/3520**，提交 `329cc40`；arch-guard 复跑 PASS ok=28 vacuous=1 violation=0 fault=0。
- **`@Test` 对账**：实测严格行首 `@Test` = **1287** = EXPECTED_TESTS；`fulltest` **1287/0/0/0**（+35）。

### 1.3 合并后改动清单（相对 BASE 关键点）

| 面 | 改动 | 判据/证据 |
|---|---|---|
| 柔光内核 | `Shadow.kt` +`ShadowHalo`/`lerp`；`ShadowModifier.kt` 双 pass + inflate 预算 + halo α 乘链；`GlassGlow.kt` 新（档位表 / tintHaloColor / sRGB 渐变） | `GlassGlowTest`、`GlassLayerBudgetInflateTest` |
| 柔光接线 | `LiquidGlassModifier.kt`（glow 默认开 + 渐变 + 0.88 + 噪点缓存外提）、`GlassColorScheme` 容器色、`GlassSurface/GlassSettingRow/GlassSegmented/LiquidTabLayers/LiquidDialog` | `GlassTintPairTest`（新增两端断言 + 旧值负控） |
| 弹窗对比度 | `ChatParamsSheet.kt` 就地读 overlay 色（W133 写法一）+ 2 新测试 | `OverlayDialogCaptureTest`（作用域敏感扫描）、`OverlayContrastMathTest` |
| 端点弹窗 | `ModelEndpointSheet.kt` `CapExpandRow` + 二段精简；`ChatTopBar.kt` `.liquidTriggerFx(active = expanded)`；`LiquidPopup.kt` 删 scrim + `entryTranslationY`；`GlassTriggerFx.kt` 新；6 件 feature-chat KDoc 压缩腾行 | `GlassTriggerFxTest`、`CapExpandRowStructureTest`、`PopupDimmingRemovedTest` |
| 顶栏消隐 | `OverlayBackdropBlur.kt` `foregroundRepaintEnabled` + 条带 clipRect 重绘；`OverlayBlurMathTest` 四断言 + 阈值注释订正 | `OverlayBlurMathTest` 7 tests |
| 常量 | EXPECTED_TESTS '1287'、CURRENT_WAVE '132'、`RECONCILE_SPEC_SHA` 随 numbers.json 重算 | build.yml / numbers.json |

### 1.4 如实订正三处

1. **B 线证据件归档**：`evidence/raw/w132/` 顶层证据纸受 ⑩″ 时间线锚（每张 g*.txt 须带 `at = ` 与时间线自洽）与最终 MANIFEST 口径约束；B 线 9 件过程证据（g1/g3/XML/变异）移入 `evidence/raw/w132/lines-b/` 留存，不占顶层证据面；W132 终态证据在顶层重新实跑生成。
2. **output/C.md 路径脱敏**：分支提交带入的 worktree 本机路径 1 处改为 `<workspace>/wt-w132-C`（w46 首跑红因，脱敏后三路 0）。
3. **B 线最终判据以合并后树实跑为准**：`OverlayDialogCaptureTest` 的 deferred 登记（SandboxFilesScreen 同型违规留待后修）在合并树保持原样；未新增违规。

## 二、改动清单（文件域）

- main 源集 22 个 .kt 文件改动（+670/−178/净 +492）；测试集 13 个 .kt 文件（新增 7 个测试文件）。
- 新增文件：`core-design/.../GlassGlow.kt`、`core-design/.../GlassTriggerFx.kt`、`core-design-liquid/.../GlassLayerBudgetInflateTest.kt`、`core-design/.../GlassGlowTest.kt`、`OverlayDialogCaptureTest.kt`、`OverlayContrastMathTest.kt`、`GlassTriggerFxTest.kt`、`PopupDimmingRemovedTest.kt`、`CapExpandRowStructureTest.kt`。

## 三、本地 adb 调试与真机复验

- 构建：`bash scripts/localbuild.sh :app:assembleDebug` ⇒ APK **72063428 B**，sha256 `17b69367e2b20727e93be6e777e8d953d5a6c323c707f8bb590b775304417c71`；`pm path` → `exec-out cat` sha256 与本地逐字节一致。
- 设备：Android 13（SDK 33）；1080x2400 / density 480（机型串属隐私边界，不复述）。
- 复验链（9 张裁切/马赛克脱敏截图入仓）：
  1. `shot_w132_chat_glow.png`：对话页 —— 柔光光晕静态观感（顶栏钮/输入胶囊/底栏）。
  2. `shot_w132_popup_no_dim.png`：溢出菜单打开 —— 零压暗（背景像素均值 241.00 vs 241.00，旧 0.28 scrim 应 ≈173）。
  3. `shot_w132_params_dialog.png`：对话参数弹窗浅色 —— 白族浅字可读（采样 ≈9.9:1）。
  4. `shot_w132_params_dialog_dark.png`：同弹窗深色（采样 ≈18.5:1）。
  5. `shot_w132_endpoint_cap_collapsed.png`：端点弹窗一段 —— 「上下文窗口档位 / 1M」行内展开行（收起）。
  6. `shot_w132_endpoint_cap_expanded.png`：同面板撑开 6 档（32K…1M ✓）、箭头旋转向上、下方内容推下。
  7. `shot_w132_endpoint_config_section.png`：二段仅「思考强度」；平铺档位已删。
  8. `shot_w132_drawer_open.png`：抽屉全开、状态栏浅色图标。
  9. `shot_w132_drawer_mid_reveal.png`：抽屉滑出中段 —— 右侧对话页顶栏区域模糊消隐（顶栏条带前景重绘正控）。
- 未捕到 / 未行使（如实）：C1/C2 动画中段帧（瞬态 ~200ms，单帧 screencap 采样率不足）；A 线逐档 halo 真机调向量化未做；journal 本波未发起新 run（mtime 未推进，尾 6 行沿用既有落盘）；未回灌整段 logcat。

## 四、闸门与证据（`evidence/raw/w132/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46823/49999（余 3176）**；feature-chat 3520/3520、core-design-liquid 4377/4400、core-design 9584/12600、app 1599/1600 | `g1` |
| fulltest | **1287/0/0/0**（EXPECTED_TESTS '1287' 同笔；+35；21 覆盖模块 / 22 含 1 豁免） | `g3` |
| selftest | **52/52 PASS**（独占；head=BASE 本地 clone + 工作树 overlay） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **72063428** B；`17b69367e2b20727e93be6e777e8d953d5a6c323c707f8bb590b775304417c71`；装机逐字节一致 | `g4` |
| w55 / w46 | 14 锚点 / 22 认领 / 11 哨兵（持平）；三路 0（scanned=2308） | `g2` / `g7` |
| verify | manifests=75 rows=999 rc=0（W132 MANIFEST 20 rows 入链；终态见收尾批绿纸） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **304/670 = 45.4%** ⚠️（KDoc 密集；逐波如实登记） | `g9` |
| 真机 | 9 张裁切/马赛克脱敏截图 + 行使清单 + 未捕到如实 | `g5` |

## 五、收尾契约（新方式）

- `evidence/raw/w132/index.md` 五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）；`code_tree` 主批 pending → 收尾批回填；`final_evidence_tree` 恒 pending 由下一波承接。
- `numbers.json` 8 指标 × 5 载体 = 40 targets；`RECONCILE_SPEC_SHA` 随波重算；spec-w132 资产主批前上传 release（verify_spec_truth 仓外真值源）。
- 主批（合并代码 + 修复 + 判据 + 证据 + 文档 + build.yml 常量 + spec 资产）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸）。
