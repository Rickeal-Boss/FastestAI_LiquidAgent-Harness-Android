# W132-C 线交付 — 端点弹窗内联档位 + 溢出菜单触发钮动效 + 去压暗

> worktree `wt-w132-C` / 分支 `w132-C` / 基线 `afe656d`（W131 收尾批4）。
> 对应探路件 `_w134-endpoint-menu-probe/W134-端点弹窗内联档位与溢出菜单动效_探路件.md`。
> 本线交付 = 代码 + JVM 判据 + 本地闸门链全绿；**真机判据留主批**（用户字面：本阶段不试真机）。

---

## 一、一句话

W134 三需求全部按探路件推荐方案落地：A′ 档位可展开行放一段（二段删平铺只留思考强度、
选档链路 W7 守卫不动）、C1 触发钮 spring 放大+位移+高光扫过（外提 core-design 守 feature-chat
预算）、B1 删 LiquidPopup 全屏 scrim（保留外点关闭+面板实底）；附 C2 弹窗入场位移轴。
11 个 JVM 判据新增（1263 全绿）；feature-chat 3520/3520 贴线（KDoc 压缩腾行 32，未调上限）。

## 二、需求落点（file:line，worktree 内）

| 需求 | 落点 | 证据 |
|---|---|---|
| **A′ 内联档位** | `feature-chat/.../ModelEndpointSheet.kt`：`CapExpandRow`（收起=标题 `endpoint_sheet_cap_title` + 当前值副标题 + ChevronRight；展开=`animateContentSize` 撑开 6 档位行 + ✓ accent、箭头 `rotationZ` −90° 旋转、选档后不收）；二段 `ConfigSection` 删平铺只留思考强度；onPickCap/W7 守卫/二次确认/writeCap 链路零改动 | CapExpandRowStructureTest ×4 |
| **C1 触发钮动效** | `core-design/.../GlassTriggerFx.kt`（新件）：`TriggerFxSpec`（SCALE_DELTA 0.12 / DRIFT_DP 2.5 / HALO_PEAK 0.25 / 临界阻尼 stiffness 260）+ `triggerHaloAlpha`（4·p·(1−p)·PEAK 单峰）+ `Modifier.liquidTriggerFx(active)`（graphicsLayer scale/translationY + drawWithContent 高光扫过 + reduceMotion snap）；调用点 `feature-chat/.../ChatTopBar.kt`（溢出钮 `.liquidTriggerFx(active = expanded)`，锚点不受形变影响） | GlassTriggerFxTest ×5 |
| **B1 去压暗** | `core-design/.../popup/LiquidPopup.kt`：删全屏 `.background(colors.glassShadow.copy(alpha = 0.28f))`（保留全屏 clickable 外点关闭 + 面板 0.96 实底）；单使用点零扩散 | PopupDimmingRemovedTest ×2 |
| **C2 入场位移轴** | `LiquidPopup.kt`：`entryTranslationY(scale, driftPx)` 纯函数 + 面板 graphicsLayer 调用（SCALE_FLOOR→1 映射 8dp→0，与 scale 同源弹簧） | GlassTriggerFxTest.popupPanelHasEntryTranslationAxis |

## 三、判据与变异（JVM，本线已跑绿）

- **GlassTriggerFxTest**（core-design，@Test ×6）：
  高光端点/峰值/对称（haloAlphaEndpointsAndPeakArePinned）、单峰+夹钳（haloAlphaIsClampedAndSinglePeaked）、
  弹簧规格域（triggerSpecIsCriticallyDampedWithinStiffnessBand）、
  `liquidTriggerFx` 形态（liquidTriggerFxBindsGraphicsLayerHaloAndReduceMotion）、
  ChatTopBar 调用点钉子（chatTopBarOverflowTriggerWearsTheFx，跨模块读源）、
  C2 位移轴（popupPanelHasEntryTranslationAxis，纯函数端点+形态）。
- **CapExpandRowStructureTest**（feature-chat，@Test ×3）：
  CapExpandRow 在一段 + 二段不含 CAP_PRESETS（负控）、
  animateContentSize + rotationZ 绑定 expanded、
  CAP_PRESETS 唯一定义 + settings 零镜像（G6 契约）。
- **PopupDimmingRemovedTest**（core-design/popup，@Test ×2）：
  全屏根保 dismiss clickable + 面板实底且不含 glassShadow、
  全模块 `glassShadow.copy(alpha = 0.28f)` 零命中。

变异集（主批复核用）：删 `animateContentSize` ⇒ 红二段块；删 `rotationZ` 绑定 ⇒ 红；
删 `liquidTriggerFx` 调用 ⇒ chatTopBar 用例红；恢复 scrim ⇒ PopupDimming 红；
删 `entryTranslationY` 调用 ⇒ popupPanel 用例红；`stiffness` 越界 ⇒ spec 用例红。

## 四、行数与预算

| 模块 | 终态 | 增量 | 备注 |
|---|---|---|---|
| feature-chat | **3520/3520** | +43（ModelEndpointSheet +70、ChatTopBar +5、KDoc 压 −32） | 贴线零余；未调上限 |
| core-design | 9283/12600 | +114（GlassTriggerFx 主体 + LiquidPopup C2/C2） | |
| app | 1599/1600 | 0 | |
| 全仓 | **46488/49999** | +157 | 余 3511 |

## 五、闸门链（本线实跑，证据件 `evidence/raw/w132c/`）

| 闸 | 结果 |
|---|---|
| arch-guard | **PASS ok=28 vacuous=1 violation=0 fault=0**（g1） |
| fulltest | **1263/0/0/0**（W131 基线 1252 +11；g3） |
| w55 | 14 锚点 / 22 认领 / 11 哨兵（持平 g2） |
| w46 | scanned=2277 三路 0（g7，证据件已脱敏 `<workspace>`） |
| 编译 | `app:assembleDebug` SUCCESSFUL，APK 70093652 B（g4） |
| verify | manifests=73 rows=972 rc=0（本线 MANIFEST 未入主链，合并期重编号） |
| build.yml | EXPECTED_TESTS 1252→**1263**、CURRENT_WAVE 131→**132**（本地常量；远端_w132c 分支不推） |

## 六、如实边界与未决

- 本线**未跑真机**（用户字面：真机待新会话主批）；真机判据 = 探路件 §六（展开跟手 / 无压暗
  观感 / 按钮动效 / 小屏触顶转滚动）。
- B2（LiquidDialog 窗口 dim 参数化）未做——探路件标 ⓓ（需运行时探测），并入主批复核。
- 与 A 线（W135 柔光）同碰 `LiquidPopup.kt`：本线只删 scrim + 加位移轴，A 线在其上加面板 glow
  （+1~2 行，不同 hunk），合并且预期自动合并。
- `evidence/raw/w132c/` 证据件与 `output/C.md` 为**分支线交付物**，不入 W131 终态主链，
  不推远端；合并期由主波 regen/定稿。
- W131 末批 `afe656d` 的 CI run 四字段补登 = 主波（W132）首笔职责，本线不涉及。

## 七、交付锚

- 分支：`w132-C`（worktree `<workspace>/wt-w132-C`）
- 代码：见 §二 file:line
- 证据：`evidence/raw/w132c/`（index + g1/g2/g3/g4/g7/verify + MANIFEST 7 行）
- 本文件：`output/C.md`
