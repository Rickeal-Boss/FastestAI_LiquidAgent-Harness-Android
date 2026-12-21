# W134 验收物 — 五份外审核实修复波（条带底缘渐隐 / 汇聚可见窗+胶囊融合 / 手势方向锁+排除区拆分+状态栏 scrim / 遗留判据 + 真机复验 + 推送 CI）

## 一、逐项验收（五报告核实面）

| 项 | 判据 | 结论 |
|---|---|---|
| 条带底缘硬切亮线（R1 P2-1 / R2 P2 / R3 §一） | `bandFadeAlpha` 纯函数（端点/单调/退化，`OverlayBlurMathTest` +2）；实现 = saveLayer + 纵向梯度 DST_IN（底部 12dp 线性让位） | ✅ JVM 全绿 + 真机：旧帧 y=306 硬跳 +8.7 → 新帧同区域最大行差 ≤1.0（`shot_w134_drawer_band_mid`） |
| 汇聚可见窗不可达 + 非单一胶囊（R3/R4 P1-1） | `revealConvergeProgress`（p/0.55）+ `revealConvergeFadeOut` + `revealTopBarGeometry`（`DrawerRevealTest` +4：可见窗映射 / p=0 等价旧 Row 逐项 0/168/552/360 / 可见窗终点三段中心重合+titleW=168 / 淡出端点单调） | ✅ JVM 全绿 + 真机：p≈0.40 胶囊清晰收窄、p≈0.55 融合成形（`shot_w134_drawer_converge_mid1/2`） |
| 手势方向锁（R4 P2-2） | `drawerDragDirectionLocked`（\|dx\|>\|dy\| 严格，`LiquidDrawerShellTest` +1 八例） | ✅ JVM 全绿 + 真机：x=100 斜向（dy 主导）抽屉不开、横向开 |
| 排除区/起拖带拆分 + 措辞（R1 P3-1 / R4 P2-4） | `GESTURE_EXCLUSION_HEIGHT=200dp` 顶部矩形；KDoc/判据改「效果随系统而异」 | ✅ 代码 + ⛔ 本机不可正控（三探测点被系统层截走，如实登记） |
| 64dp 带宽判据（R1 P3-2） | `EDGE_SWIPE_WIDTH` internal + `edgeSwipeUsablePx`（64−24=40 ≥40；负控 40dp→16） | ✅ JVM 全绿 + 真机有效带 72..192px 复测一致 |
| 汇聚接线行为判据（R1 P3-3 / R3 P2-2） | 布局算式抽 `revealTopBarGeometry`；`GlassSplitStructureTest` 形态钉收回函数区间（revealTopBarGeometry / convergeFade=true / drawerRevealContentFade） | ✅（变异 p=0f 不再全绿：p=0 等价旧 Row 为逐项断言） |
| 状态栏右侧 1.82:1（R2 P2 遗留） | `DRAWER_STATUS_BAR_SCRIM_ALPHA=0.5f` + `StatusBarScrimOverlay`；WCAG 判据含 1.82 负控 | ✅ JVM 全绿 + 真机 5.37:1（`shot_w134_drawer_open`） |
| inflate 预算判据空转（R1 P3-5） | `GlassLayerBudgetInflateTest` 补 `ShadowModifier` 源码形态钉（allows(size+pad)）+ v1 形态负控；删虚假 `GlassGlowCallSitesTest` 注释 | ✅（变异改回节点尺寸必红） |
| 禁用态只算中端（R1 P3-6 部分） | `GlassTintPairTest` 禁用态补三端（顶/中/底全 ≥4.5） | ✅（既有用例扩断言） |
| W133 两图端点副标题残字（R4 P2-V2） | 从原图重盖马赛克（chat_bubbles y228-270 / converge_mid1 y190-245）；MANIFEST_w133 两行重算 | ✅ verify rc=0（manifests=76 rows=1017） |
| 汇聚 p 标注不符（R1 P3-4） | 旧锁件不回改（W131 先例）；订正值登记本波文档 | ✅ 登记（mid1 实为 ≈0.37 / mid2 ≈0.54） |
| 条带/汇聚性能面（R3 P2-1 / R4 P2-3） | 真机 gfxinfo 慢拖量化 | ✅ 50th 18ms / 99th 23ms / Janky 0.76%——无可见回归（如实：非因果证明，量级判定） |
| 档位守卫链差一格（R3 P2-3） | 真机选档 1M→192K→确认→复读 | ✅ 全链行使（`shot_w134_cap_readback`） |
| 染色滑条域 V6（README 线 P2 第三波催办） | 三选项均涉产品行为变更 | ⓓ 不代裁（呈用户：染色件同跳 intensity / 判据按滑条域验算 / 滑条 <1 钳上限） |
| N3 色温 / N5 末卡渐隐 / V4 截断 / V7 开关玻璃底 / 发送键对比度 | 延续/新观察 | ⓓ/ⓒ 维持（N3 第五波；发送键用户已裁决维持） |
| `output/C.md`、`D.md` 移出 + `w132c` 并入（R1 P3-6） | 移动将击穿已锁 MANIFEST_w132 行（删除行违反 ⑯-d） | ⓒ 证据治理专项（不代裁、不冒险） |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W134 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数硬顶 | **47247/49999（余 2752）**；相对 BASE 新增 +348 / 删除 −66；app 1598/1600（余 2）、feature-chat 3516/3520（余 4）、core-design 9878/12600、core-design-liquid 4377/4400（余 23）、core-overlay 880/900（余 20）、feature-settings 3325/3500 |
| 2 | tip run 递归死结 | W133 收尾批 `2e13e24` 双 run（Build `50252744403` / Secret `50252744462`，success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记；本波收尾批 tip run 由下一波首笔补登（契约㉒） |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；W133 两图补脱敏 + 本波 8 张新图裁切/马赛克脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `2e13e24` / 无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **173/348 = 49.7%** ⚠️（<70%：判据 + KDoc 密集；逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账）；A–E 核销状态不变 |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**47247/49999（余 2752）** | `g1` |
| fulltest | **1306/0/0/0**（EXPECTED_TESTS '1306' 同笔；+10） | `g3` |
| selftest | **52/52 PASS**（1608s 独占） | `g6` |
| 编译/装机 | APK **72079748** B `1613cfb9…b67a`；装机逐字节一致 | `g4` |
| w55 / w46 | 14 锚点 / 22 认领 / 11 哨兵；三路 0（scanned=2342） | `g2` / `g7` |
| verify | manifests=77 rows=1036 rc=0（含 w134 18 rows；w133 补脱敏复验亦 rc=0） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **173/348 = 49.7%** ⚠️ | `g9` |

判据增量对账：OverlayBlurMathTest +2 / DrawerRevealTest +4 / LiquidDrawerShellTest +3 / GlassLayerBudgetInflateTest +1 = **+10** ✓；GlassSplitStructureTest、GlassTintPairTest 为既有用例扩断言（±0 @Test）。

## 四、真机行使（8 张裁切/马赛克脱敏截图 + 量化）

见 `evidence/raw/w134/g5_device_w134.txt`：条带逐行剖面（旧 +8.7 → 新 ≤1.0）、汇聚 p≈0.40/0.55 两帧（可见窗内融合）、状态栏 5.37:1、方向锁斜向/横向对、有效带 72..192px、排除区三探测点如实 ⛔、档位守卫链 192K 全链、gfxinfo 50th 18ms。

## 五、如实订正与边界

- R2 与 R4 对「C 条带是否复现」结论相反：以 R1 逐行复算（296-304 vs 306-310 = 201.1 vs 207.9）+ 本波真机剖面（旧帧 +8.7 硬跳）裁决——**复现成立，已修**；R4 的 13 行均值窗口把 5px 亮线稀释（两报告同病）。
- W133 汇聚语义在本波的落地解释：标题段不再消隐（胶囊 = 终态可见物）、nav/actions 边汇聚边淡出、标题文字渐隐，终态 = 56dp 居中小胶囊。如与用户本意不符（例如胶囊内保留文字）为一次性 alpha 链改动，待字面。
- 斜向滚动测试的判别性边界：列表内容不足一屏，滚动本身未验证；断言 = 抽屉未开（旧实现会开）。
- 排除区：申报保留（顶部 200dp 矩形），本机三探测点均被系统层截走 ⇒ 效果不可正控，如实登记；可用性主修复独立成立。
- ⓓ/ⓒ 维持清单见派单卡 §四；零销账、零新增挂账号。
