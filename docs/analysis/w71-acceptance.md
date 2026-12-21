# W71 验收物 — 三份 W70 外审分歧裁决 / 39734 终值 / 红态自证 / app 微修

## 步 1 · 分歧裁决（对应 `docs/w71-dispatch.md` 9 条）

| # | 分歧 | 裁决 | 依据 | 落地 |
|---|---|---|---|---|
| 1 | 报告③ P0 翻案「N-1 事实基座不成立」 | **不成立，维持 W70 终局**；登记第 16 次承 | 五点取证前四点与实树逐项相反：`:68` 全称、Python True/False、测试 :248 全称、台账 :946 全称；第五点一致但方向反支持 | `w71-dispatch.md` 裁 1；W71 段 |
| 2 | 39733 vs 39734（报告① P1-2 / 报告② P3） | **成立，采纳**：39734 终值订正 | 终态实跑 G10 = 39734（core-engine 1700）；g2 取证早于 KDoc 第三处补行 | handoff §四 / 验收物步 4 / W70 段三处订正 + `g2_arch_guard_w71_terminal.txt` |
| 3 | luminance 缺必红（报告① P1-3） | **成立，采纳**：红态自证 | W69 裁 6c 纪律；合成缺陷样本必 RED + 双好样本 PASS | `evidence/raw/w71/luminance_redstate_*` |
| 4 | 销账 7 行追认 | **维持 W70 待用户字面**；W71 不动状态列 | 三份外审一致确认正当可逆；自检回归已跑 | W70 §八第 7 条；8 行 W71 注记 |
| 5 | app 传递依赖（报告① P2-1） | **采纳微修**：显式 :core-design | app 直接 import，不靠传递 | `app/build.gradle.kts` |
| 6 | drawer strings 双侧同步（报告① P2-2） | **采纳单源化**：删 app 侧 8 条死资源 | app .kt 零引用；core-overlay 唯一定义 | `app/strings.xml` + `core-overlay/strings.xml` |
| 7 | 机械映射收尾契约缺行（报告① P2-3） | **采纳**：W71 起 handoff §九列入 | 执行 ✅ / 契约缺行 | W71 handoff §九 |
| 8 | 第 0 车 0 run 未登记（报告① P2-4） | **登记零动作**（W29 降级不逐号累计） | 一次性终止口径 | `w71-dispatch.md` 裁 8 |
| 9 | 抽屉深度行使（报告③建议 4） | **采纳入真机** | W70 只做点击开一档 | 步 5 D-drill |

## 步 2 · N-1 第 16 次承（实树取证逐点）

| 报告③主张 | 实树 | 判定 |
|---|---|---|
| `:68` = `parallel_`（短称） | Read 直读 `"parallel_tool_calls"` 全称 | 相反 |
| Python `'parallel_tool_calls' in keys = False` | 本机复跑 True；`'parallel_' in keys` = False | 相反 |
| 测试断言 `parallel_=false` | `EndpointCapabilitiesTest.kt:248` 断言全称 | 相反 |
| 台账 W67 段原文短称 | `:946` 原文全称 | 相反 |
| W9-00 后白名单零变更 | 一致（`git log` 仅 `3fcd45e` / `ace64de`） | 一致但方向反支持 |

## 步 3 · 代码微修

- `app/build.gradle.kts`：`implementation(project(":core-design"))` + 注释（不再靠 core-overlay 的 `api` 传递）。
- `app/res/values/strings.xml`：删 8 条零引用 `drawer_*`；`core-overlay/strings.xml` 成唯一定义、注释订正为单源化。
- `EXPECTED_TESTS` **928 不变**（零 @Test 增删）；无状态列改动。

## 步 4 · 闸门

| 闸 | 结果 | 证据 |
|---|---|---|
| 0 `3b-ext` 三路 | route1/2/3 全 0（含 mixed-separator 临时路径脱敏补漏） | `evidence/raw/w71/g0_secret_gate.txt` |
| 1 `assembleDebug` | `DET_1=PASS`（双编同 hash）、`DET_2=PASS`（装机=交付） | `evidence/raw/w71/g1_assemble_deterministic.txt` |
| 2 `arch-guard` | `PASS ok=27 vacuous=1 violation=0 fault=0`（终态 39734） | `evidence/raw/w71/g2_arch_guard_w71_terminal.txt` |
| 3 `selftest` | **31/31** | `evidence/raw/w71/g3_selftest_w71.txt` |
| 4 `fulltest` | **928 / 0 / 0 / 0**（15/16 模块有测试源） | `evidence/raw/w71/g4_fulltest_w71.txt` |

交付 APK sha256 `a0c94660aaee841c8b679fef1fccf3b6f3aac3c075766ef265d0be4cd2086e37`。

## 步 5 · 真机（深度回归 + 冒烟）

| 格 | 形态 | 判定 | 证据 |
|---|---|---|---|
| D-drill 1 | 手势滑出抽屉（左缘→右） | ✅ UI dump 7 条 `drawer_*` 文案上屏 | `dev_w71_drawer_masked.png` |
| D-drill 2 | 手势关闭抽屉（右→左） | ✅ 关闭后抽屉文案 0 命中、主界面正常 | UI dump 现场 |
| D-drill 3 | 抽屉打开时点页签 | ✅ 模态拦截，未穿透（预期） | UI dump 现场 |
| D4 | 设置页签切换（迁出 GlassNavBar） | ✅ | UI dump 现场 |
| D5 | 回声 ping→思考→pong（1.8k in/289 out） | ✅ | `dev_w71_echo_masked.png` |
| D6 | journal started/settled 配对（frozenMs=0） | ✅ | `deviceLogTail.txt` + 现场读 |
| D7 | MCP 端到端 | ⛔vacuous | 用户指令只理论推演 |
| D8 | 1M 满窗真压 | ⛔vacuous | 未行使；R4 永久不得写通过 |
| D9 | doze 强杀恢复 | ⛔vacuous | 路径 (b) 本期不做 |

脱敏截图：应用栏 y125..330 全宽打码，221400 像素零彩色 / 零亮泄漏（端点名零残留）。

## 步 6 · 台账

- 216 行 / **52 CLOSED / 154 OPEN / 10 CARRIED**（本波不动）；段数 45 → **46**；零 `W71-` 行。
- 8 行补 W71 行内留痕：`W24-01`（维持 OPEN）/ 销账 7 行（维持 CLOSED）/ `W16-03`（维持 OPEN）——行级留痕 ≠ 销账。
- 机械校验：`check-row-annotations.sh 71` rc=0（2 ID 全覆盖）、`70` rc=0（回归）；`72` rc=2（段不存在 FAULT，空命中语义）。

## 步 7 · 收尾计数

一次性终止口径：交付判据 = 含代码终态 `c1ac6c7` 后那组双 run（Secret scan `46283892954` success / Build `46283892879` success，`head_sha` `999f40f` 公开 API 实取），不逐号累计、不宣称某个提交是 tip。三提交形态：docs 第 0 车 `4dd3f05` + fix 代码批 `c1ac6c7` + evidence 批 `999f40f`。三处同值（本节 / W71 段 / handoff §九）。

## 边界（不写成通过）

1. N-1 第 16 次承 = 实树证伪登记，非「重测通过」；报告③的翻案无字节级证据，不再受理同型重测。
2. 销账 7 行追认、`W16-03`/`W24-01` 二选一、F6 归属、两版《我的裁决》定版、1M/MCP 终局表述——维持 W70 §八 7 条待用户字面。
3. 前台服务按路径 (b) 不做（范围 3/4）；MCP ⛔vacuous；1M 真压 R4 永久不得写通过。
4. 3b-ext 同型脱敏漏（本次为 mixed-separator 临时路径形态）在提交前复扫拦下并修复——如实登记，不隐去。
