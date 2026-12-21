# W132-C 线 — 证据件清单（分支线交付，未推远端）

> 基线：worktree `wt-w132-C`（分支 `w132-C`，自 `afe656d` W131 收尾批4 起）。
> 本线 = W134 三需求：A′ 端点弹窗内联档位 / C1 触发钮动效 / B1 去压暗（+C2 入场位移轴）。
> 真机判据**留主批**（用户字面：本阶段不试真机）；本线交付 = 代码 + JVM 判据 + 本地闸门链。

## 一、与本线主批对账

| 项 | 本线数值 | 备注 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0 | g1 纸 |
| fulltest | 1263/0/0/0（W131 基线 1252 + 本线 +11） | g3 纸 |
| w55 | 14 锚点命中 / 22 认领 / 11 哨兵（持平） | g2 纸 |
| w46 | scanned=2273 三路 0 | g7 纸 |
| verify | manifests=73 rows=972 rc=0（本线证据件未入 MANIFEST，见 §三） | verify 纸 |
| 编译 | `app:assembleDebug` BUILD SUCCESSFUL；APK 70093652 B | g4 纸 |

行数终态（arch-guard G10 口径）：全仓 46488/49999（余 3511）；
core-design 9283/12600（+114：GlassTriggerFx 主体 + LiquidPopup C2/C2 纯函数）；
**feature-chat 3520/3520（+43，贴线零余——KDoc 压缩腾行 32 行，未调上限）**；
app 1599/1600（未动）。

## 二、需求落点（file:line）

1. **A′ 内联档位**（ModelEndpointSheet.kt）：一段加 `CapExpandRow`（收起=标题+当前值+箭头；
   展开=动画撑开 6 档位行+✓，箭头 −90° 旋转，选档后不收）；二段删平铺只留思考强度；
   W7 守卫 → 二次确认 → writeCap 链路原样保留（`onPickCap` 未动）。
2. **C1 触发钮动效**（GlassTriggerFx.kt 新件 + ChatTopBar.kt）：`liquidTriggerFx(active=expanded)`
   = spring 放大 1.12 + 下移 2.5dp + 高光扫过（peak 0.25 中段，snap reduceMotion 直达）；
   graphicsLayer 不改布局边界 ⇒ 锚点稳定。
3. **B1 去压暗**（LiquidPopup.kt：265-269 区）：删 `.background(glassShadow.copy(alpha=0.28f))`
   全屏 scrim（保留外点关闭 clickable + 面板实底 0.96）；单调用点零扩散。
4. **C2 入场位移轴**（LiquidPopup.kt 面板 graphicsLayer）：`entryTranslationY` 纯函数
   （scale SCALE_FLOOR→1 映射 driftPx→0，与 scale 同源弹簧）。

## 三、判据与变异（本线 JVM 侧）

- `GlassTriggerFxTest`（core-design）：高光端点/单峰/夹钳 ×2、弹簧规格 ×1、
  源码形态 ×3（触发钮绑定/Popup 位移轴/含 ChatTopBar 调用点钉子读跨模块源）。
- `CapExpandRowStructureTest`（feature-chat）：CapExpandRow 存在且在一段 ×1、
  二段不含 CAP_PRESETS 负控 ×1、animateContentSize+rotationZ 绑定 ×1、
  CAP_PRESETS 唯一定义+settings 零镜像 ×1。
- `PopupDimmingRemovedTest`（core-design/popup）：全屏根保 dismiss clickable+面板实底、
  全屏根不含 glassShadow ×1、全模块 0.28f 命中 ×1。

未跑变异留真机前主批复核（导出 diff 对照即可复算判据形态）。

## 四、如实边界

- 本线**未跑真机**（用户字面裁决：真机待新会话主批）；
- 本线证据件 `evidence/raw/w132c/` **未入 MANIFEST 链**（分支线交付物，避免与 W131 终态
  73/972 冲突；合并期由主波重新编号 regen）；
- 交付锚：本线 `output/C.md` 指到 文件:行（在 worktree 根 output/ 下）；
- 本线无 CI 推送（分支不推远端，合并由主波统一处理）。
