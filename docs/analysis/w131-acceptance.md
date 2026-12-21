# W131 验收物 — 外审修复波（六份外审逐条核实 + P1/P2 修复 + 判据 + 真机复验）

## 一、修复验收（P1/P2 逐条）

| 项 | 判据 | 结论 |
|---|---|---|
| 折叠标题叠影（P1） | `SettingsHeader` 顶部 `WallpaperFade` 实底渐隐（壁纸同色 `wallpaperSolid` 单源；照片壁纸不发射） | ✅ 真机 `shot_w131_settings_scrolled`：折叠态「设置」下方无残字（对照 w130 同状态压「MCP 服务器」整行） |
| 底部坞带压字（P1/P2） | 底部 `WallpaperFade(VeilEdge.Bottom)` + 列表底垫 24→32dp | ✅ 真机 `shot_w131_settings_bottom`：正文进坞带前淡出，56dp 齿轮钮不压可读正文 |
| 0f 标题居中（P2） | `collapseLineShift` 逐行偏移 `(maxW−w)×0.5×(1−p)` | ✅ 真机 `shot_w131_settings_top` 标题中心 ≈540（副标题 539 同基准） |
| 副标题「上下文」（P2） | `settings_subtitle` 删枚举项 | ✅ 真机副标题「端点 · 外观 · 关于」 |
| 禁用态对比度（P2） | 内容色 onGlass；`GLASS_TINT_DISABLED_INTENSITY=0.6f` 单源；复合判据 | ✅ `GlassTintPairTest.disabledTintedFillCompositeContrastMeetsAa` 六组 ≥4.5（浅 7.45/9.91/7.04，深 5.62/4.70/5.69）；真机像素填充 #82A3E7 / 文字 #10121A |
| 坞自动展开竞态（P2） | 来源判别 `previousDockTarget && !dockTarget` + 返回显式补展开 `shouldExpandDockOnBack` | ✅ 真机「选完即收 / 返回自动展开」回归通过；reduceMotion 竞态随来源判别一并修掉（无动画窗时点选收起不再被误判为真切换） |
| 抽屉状态栏（P2） | `APPEARANCE_LIGHT_STATUS_BARS` 随 isOpen 切换 | ✅ 真机 `shot_w131_drawer_open` 白图标；关闭恢复深字 |
| H 线中段证据（P2） | 长按拖拽 40% 处捕获 | ✅ `shot_w131_reveal_mid` 顶栏三段错峰模糊可见（W130 中段帧确实落在 p≈0，外审指认成立，本帧补证） |
| E 线中段证据（P2） | 转场 ~180ms 捕获 | ✅ `shot_w131_transition_mid` 两页拼接缝在屏宽 ~57%，无交叉淡入 |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W131 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数硬顶 | **46331/49999（余 3668）**；app 1599/1600、core-design 9169/12600、core-design-liquid 4343/4400、core-overlay 745/900、feature-chat 3477/3520、feature-settings 3325/3500、core-chat-state 1417/1500；相对 BASE 净增 +106（+206 / −100）；app 触顶按 W130/E 先例 KDoc 压缩腾行（未调上限） |
| 2 | tip run 递归死结 | W130 收尾批 `535e83d` 双 run（Build `49974814058` / Secret `49974814063`，均 success）本波主批补登；本波三批连环 红红绿（主批 `bbd37c1` 五 FAULT 红因 / 订正批 `cf80338` RUN_ID_RE 红因，均如实登记 w105 §五），订正批2 `cf11b8a` 双 run 由收尾批同波登记（**唯一 Build 绿提交 = 代码树锚**）；本波收尾批 tip run 由 W132 首笔补登 |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图 9 张裁切脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `535e83d` / commit=pending；收尾批回填唯一 Build 绿提交 `cf11b8a` + 终态绿纸；CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **76/206 = 36.9%** ⚠️（<70%：修复波 KDoc 密集件拉高分母，逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（2026-12-16 ⓐ 形态登记，非清账）；A–E 核销状态不变 |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46331/49999** | `g1` |
| fulltest | **1252/0/0/0**（+5：禁用态复合 1 / count 边界 1 / 返回补展开 1 + 接线形态钉 1 / pop 符号行为 1） | `g3` |
| selftest | **52/52 PASS**（独占；head=BASE 工作树直跑） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71160304** B；`25e1ecb752a3cd6d7e90ed34f15ccba6ef3177e5df6d0d94eaf489a619019b81`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2264） | `g2` / `g7` |
| verify | manifests=73 rows=972 rc=0（终态见收尾批绿纸） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **76/206 = 36.9%** ⚠️ | `g9` |

**机器对账锚句（number-reconcile target 用）**：`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**46331/49999（余 3668）**；`fulltest` **1252/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2264）；APK **71160304** B；Python **203** 条；功能占比 **36.9%**。

## 四、真机行使（9 张裁切脱敏截图）

- `shot_w131_settings_top.png`：0f 居中标题 + 副标题「端点 · 外观 · 关于」（端点管理行已马赛克）。
- `shot_w131_settings_scrolled.png`：折叠态「设置」左对齐、实底渐隐下无残字（P1 修复正控）。
- `shot_w131_settings_bottom.png`：底部渐隐带 + 齿轮钮不压正文（P1 修复正控）。
- `shot_w131_drawer_open.png`：抽屉全开、状态栏白图标（P2 修复正控）。
- `shot_w131_back_expand.png`：设置页系统返回 ⇒ 对话页 + 坞自动展开（顶栏端点副标题已马赛克）。
- `shot_w131_endpoint_disabled.png`：端点编辑禁用态按钮区裁切（保存键浅填充 + 墨字；校验红字可见）。
- `shot_w131_preset_balanced.png`：均衡档选中胶囊淡染蓝。
- `shot_w131_reveal_mid.png`：H 线长拖 40% 顶栏三段错峰模糊（端点副标题已马赛克）。
- `shot_w131_transition_mid.png`：E 线 1:1 平移中段（两页拼接缝 ~57%）。
- 未捕到 / 未行使（如实）：坞展开中段矩形硬边亮区未复现（保留 ⚠️）；端点管理列表页 / 编辑页表单字段未入仓；弹簧归位逐帧曲线、≥6dp 像素梯度逐像素测量未做；screenrecord 本机不可用，中段帧以拖拽/转场中途 screencap 替代取得。

## 五、外审分歧订正（对外审报告的核实结论）

1. **dockActive 竞态的可达窗**：现状审查 P2-1 称「收起动画 180ms 窗口内返回可达」——逐行核实：返回键在 `dockState.active=true` 期间被坞 BackHandler 拦截（只收坞不导航），真实竞态窗 ≈ active 翻 true 前的 ~1 帧。本波仍修（返回路径显式补展开 + 来源判别），但可达窗订正为 ~1 帧，不沿用 180ms 表述。
2. **「中段帧=常态帧」**：入仓图片审查 P2-1 的像素量化成立（W130 中段帧 p≈0）；本波以新帧补证，W130 锁件证据不回改。
3. **「选完即收在 reduceMotion 下被抵消」**：深审 P3-1 问题 2 成立（snapTo 无动画窗 ⇒ dockActive 恒 false ⇒ 误重开）；来源判别一并修掉。
4. **胶囊截断 / 预设差异弱 / 指示胶囊未染色 / 发送键对比度**：设计取舍或用户裁决维持，列 ⓓ 待字面，不代裁。
