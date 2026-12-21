# W71 交接 — 三份 W70 外审分歧裁决（N-1 第 16 次承）+ 39734 终值 + 红态自证 + app 微修

## 一、本波做了什么（一段话）

按用户「进入 W70 续作、读三份外审、深度裁决分歧及方向、先本地/真机测试再推仓 CI」推进。三份 W70 外审 9 条分歧逐条裁决：**核心 P0 翻案（报告③称 N-1 事实基座不成立）经实树逐点证伪、不成立**——其五点取证前四点与实树逐项相反，登记第 16 次承、维持 W70 终局；39733→39734 终值订正（g2 取证早于 KDoc 第三处补行）；luminance 判据补红态自证；app 显式依赖 `:core-design` + drawer strings 单源化（外审 P2-1/2）。真机深度回归：抽屉手势开/关双通、单源化 7 条文案正确上屏、模态拦截语义正确、设置页签、回声 pong、journal 配对。四闸门全绿、双 run 全绿。

## 二、分歧裁决（逐条给值）

1. **报告③ P0 翻案不成立，N-1 维持 W70 终局，第 16 次承**：其五点取证前四点与实树逐项相反（`:68` 全称 / Python True-False / 测试 :248 全称 / 台账 :946 全称）；第五点（W9-00 后零变更）一致但方向反支持 W70。不再接受无字节级证据（文件 sha256 + 行号原文）的同型重测。
2. **39734 终值订正**（报告① P1-2 / 报告② P3 成立）：三处文档订正 + 终态取证入仓；g2 历史证据按 W29 不回改。
3. **luminance 红态自证**（报告① P1-3 成立）：合成缺陷必 RED + 双好样本 PASS；不动 MANIFEST_w70 覆盖内脚本。
4. **销账 7 行追认维持 W70 待用户字面**：三份外审一致确认正当可逆；销账后台账自检回归已跑（216 行全量重扫、CARRIED 链头未断）。
5. **app 显式依赖 :core-design**（报告① P2-1）：不再靠 core-overlay 的 api 传递。
6. **drawer strings 单源化**（报告① P2-2）：删 app 侧 8 条零引用死资源，core-overlay 唯一定义。
7. **机械映射收尾契约补行**（报告① P2-3）：本波起 §九列入。
8. **第 0 车 0 run 登记**（报告① P2-4）：W29 降级不逐号累计，零动作。
9. **抽屉深度行使**（报告③建议 4）：手势开/关 + 模态拦截 + 重建恢复，真机 ✅。

## 三、代码（逐处给因果）

1. `app/build.gradle.kts`：`implementation(project(":core-design"))` + 2 行注释——app 直接 import `core.design.*`，此前靠传递；core-overlay 改 api→implementation 或再拆分不再隐性编译红。
2. `app/res/values/strings.xml`：删 8 条 `drawer_*` 零引用死资源（app .kt 零命中），core-overlay 侧成唯一定义；行为零变化（删前 app 同名优先、两侧同值；删后运行时取 core-overlay 值）。
3. `core-overlay/strings.xml`：过时「双侧同步」注释订正为单源化表述。
4. **无 @Test 增删**（`EXPECTED_TESTS` 928 不变）；无状态列改动。

## 四、账本与守恒

- 测试 **928** = W70 928 + 0（本波零 @Test 增删，微修均非测试面）。
- 行数：app **1141**/1600、core-overlay **506**/900、全仓 **39734**/42500（39733 = g2 取证时点值，差额 = `RemoteLlmEngine.kt` 第三处 KDoc 补行，本波三处文档订正）。模块 **16**。
- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED**（本波不动），段数 45→**46**，零 `W71-` 行。
- 8 行补 W71 行内留痕（行级留痕 ≠ 销账，状态列不变）；`check-row-annotations.sh 71` rc=0（2 ID 全覆盖）、`70` rc=0、`72` rc=2 FAULT（空命中语义真行使）。

## 五、改动面

- 修改：`docs/w71-dispatch.md`（新）、`docs/06-deferred-ledger.md`（W71 段 + 8 行注记 + 39734 订正）、`docs/analysis/w70-acceptance.md` / `docs/handoff-20261129-wave70.md`（39734 订正）、`app/build.gradle.kts`、`app/src/main/res/values/strings.xml`、`core-overlay/src/main/res/values/strings.xml`。
- 新增：`evidence/raw/w71/`（16 件：闸门 g0–g4、DET 出包双轮、终态 G10 取证、红态自证脚本 + 3 张合成 PNG + 结果、w70 原脚本复跑、脱敏截图 ×2、deviceLogTail）。
- 三提交：`4dd3f05`（docs 第 0 车）→ `c1ac6c7`（fix 代码批）→ `999f40f`（evidence 批）。

## 六、四闸门 + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | 全 0（提交前复扫拦下 mixed-separator 临时路径漏脱敏并修复） |
| 1 出包 | `DET_1=PASS`（双编同 hash `a0c94660…`）、`DET_2=PASS`（装机包=交付包） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`（终态 39734） |
| 3 selftest | **31/31** |
| 4 fulltest | **928 / 0 / 0 / 0**（15/16 模块有测试源） |

真机（唤醒三步法）：抽屉手势开/关双通（UI dump 7 条 `drawer_*` 文案上屏 / 关闭后 0 命中）、抽屉模态拦截语义正确（打开时点页签未穿透）、设置页签切换 ✅、回声 ping→思考→**pong**（1.8k in/289 out）、journal started/settled 配对（frozenMs=0）；脱敏截图 ×2（应用栏 221400 像素零彩色零亮泄漏）+ `deviceLogTail` 40 行。D7/D8/D9（MCP / 1M 满窗 / doze 强杀）⛔vacuous。

## 七、CI（公开 API 四字段）

交付判据 = 含代码终态 `c1ac6c7` 后那组双 run：**Secret scan `46283892954` success / Build `46283892879` success**（`head_sha` = `999f40f`，公开 API 实取）。此后 docs 提交按 W29 降级（不逐号累计、不宣称 tip）。

## 八、明确未做 / 待用户字面确认

**明确未做**：前台服务（路径 b）、`finishReason` 接诊断卡、MCP 端到端、1M 满窗真压、`W24-01` 余项四件与协作用例行为级。

**7 条待用户字面确认**（沿用 W70 §八，方向类已给值，其余不写「用户已确认」）：① `EXPECTED_TESTS` 受控新增态机制追认；② `W16-03` 销账二选一；③ `W24-01` 销账二选一；④ F6 结案行归属；⑤ 两版《我的裁决》定版；⑥ 1M/MCP 终局表述；⑦ W70 销账 7 行追认（逐行回 OPEN 两字符可逆）。**本波不代裁、不动状态列。**

## 九、收尾契约（一次性终止，不再累计）

交付判据 = 含代码终态 `c1ac6c7` 后那组双 run（Secret `46283892954` success / Build `46283892879` success，四字段公开 API 按 `head_sha` 实取），不逐号累计、不宣称某个提交是 tip。三提交形态：docs 第 0 车 + fix 代码批 + evidence 批。三处同值（本节 / 验收物步 7 / W71 段）。**收尾步骤（本波起常列）**：① `bash scripts/check-row-annotations.sh <wave>` rc=0；② 状态列 awk 实跑；③ 九类脱敏 tracked 复扫 + 三路 gate；④ MANIFEST 按 HEAD blob 复算。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：
1. `docs/handoff-20261129-wave71.md`（本波交接）
2. `docs/analysis/w71-acceptance.md`（验收物）
3. `docs/w71-dispatch.md`（9 条裁决 + N-1 五点实树取证表）
4. `docs/06-deferred-ledger.md` 的 W71 段 + 8 行注记 + 39734 订正
5. `evidence/raw/w71/` 全部（闸门 g0–g4、DET 出包、终态 G10、红态自证、脱敏截图 ×2、deviceLogTail）
6. 代码 diff：`app/build.gradle.kts`、`app/strings.xml`、`core-overlay/strings.xml`
7. 上波制品（W70 交接/验收物/裁决卡）在册，不重复附

**制品（不含）——硬边界**：
- 会话历史（任何对话原文/内部转写）
- 凭据（PAT、API key、keystore 口令、凭据文件名）
- 端点标识（型号名 / URL / provider 名一律脱敏为「端点 A–D」）
- 设备序列号 / SSID / 本机路径（盘符、挂载点、用户目录一律 `<workspace>` / `<tempdir>` 占位）
- 私人图片 / 整段 logcat（只回灌 deviceLogTail 脱敏尾部）
- 「建议下一链做什么」类前瞻指令

**边界声明（随制品）**：
- N-1 第 16 次承 = 实树证伪登记，非「重测通过」；报告③翻案无字节级证据，不再受理同型重测。
- 销账 7 行维持待用户追认、逐行可逆；本波未动状态列。
- 前台服务按裁决路径 (b) 不做（范围 3/4）；doze 强杀场景未构造。
- MCP 端到端 ⛔vacuous；1M 满窗真压 R4 永久不得写成通过。
- 3b-ext 同型脱敏漏（mixed-separator 临时路径形态）提交前复扫拦下并修复——如实登记。
