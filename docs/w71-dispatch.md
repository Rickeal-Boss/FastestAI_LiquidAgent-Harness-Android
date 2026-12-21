# W71 派单卡（2026-11-29 深夜 → 11-30）

> **输入**：三份 W70 外审件（① 《W70深度审查-挂账分析与W71路线修补建议》② 《W70-深度审查-break零销账与app腾行及机械映射门禁核验》③ 《W70审查与挂账分析_20261129深夜》）。审查对象 = W70 四提交（`3cf5463`→`cad5aeb`→`a06157b`→`49ee17f`），交付锚 `a06157b` 双绿（Secret `46277609513` / Build `46277609303`）。
> **基线**：W70 终态。测试 **928**、app 1141/1600、core-overlay 506/900、全仓 **39734**/42500（终值实跑，见裁 2）、16 模块、台账 216/52/154/10、段数 45、零 `W70-` 行。
> **波次性质**：W70 后的文档/判据修补波 + 真机深度回归波。**不销账、不新开挂账号、不动状态列、不新增 G 编号、不改 EXPECTED_TESTS 机制**。老规矩：本波不做「判据升级→全空转→重新取证」的零改动循环——所有修补都有真实改动面。

## 一、三份外审的分歧裁决（逐条给值）

### 裁 1：报告③ P0 翻案「N-1 实树证伪的事实基座不成立」——**不成立，维持 W70 终局**

报告③声称（第 16 次承）：白名单 `EndpointAdvancedValidation.kt:68` 是**短称 `parallel_`**、全称 `parallel_tool_calls` 不在、测试 `parallelToolCallsPassesCombinedSaveChain` 断言短称、台账 W67 段原文短称，附"五点取证"。本主理人**实树逐点复验**（2026-11-29 深夜，工作树 = `49ee17f`）：

| 报告③的主张 | 实树证据 | 判定 |
|---|---|---|
| 「第 68 行 = `"parallel_"`（短称）」 | Read 直读：`68:    "parallel_tool_calls",` —— 全称 | **相反** |
| 「Python 判定式 `'parallel_tool_calls' in keys = False`」 | 本机复跑：`'parallel_tool_calls' in keys = True`、`'parallel_' in keys = False`（13 成员逐个打印） | **相反** |
| 「测试 :247/:248 断言 `parallel_=false`」 | `EndpointCapabilitiesTest.kt:248`：`parseExtraBody("parallel_tool_calls=false")` —— 全称 | **相反** |
| 「W67 段原文"N-1（外审称 `parallel_` …）"短称」 | 台账 `:946`：`N-1（外审称 \`parallel_tool_calls\` 保存链 BLOCKED、第 14 次承）` —— 全称 | **相反** |
| 「`git log` W9-00 后白名单零变更」（3fcd45e 最后变更） | 与实树一致——但方向支持 W70：**W67-W70 从未改过白名单**，即全称自 W8/W9-00 起即在册 | 一致，方向相反 |

**定谳**：报告③的「三重反证 + 附加」五点全部与实树相反——其"取证"每一条都指向实际不存在的工作树状态。这**不是分歧**（分歧需两边都有实据），是**转写虚构**（描述的树不是现役树）。W70 裁决 1「白名单含全称、外审引文截断键名」与实树一致，**维持终局不变**。报告③「A 案补丁依然有效」随之失效。报告①在同一位置明写「本环境核为 True（全称在）」、报告②未质疑此点——三份报告二比一，且二的两份与实树一致，报告③孤证且逐点相反。**登记第 16 次承后，不再接受同型重测，除非对方出示可复核的工作树字节级证据**（文件 sha256 + 行号原文）。

### 裁 2：报告① P1-2 / 报告② P3 —— 39733 vs 39734 差 1：**成立，采纳修文**

- 本机终态实跑（`49ee17f` 工作树）：G10 全仓合计 **39734**/42500、core-engine **1700**（`[G10] core-engine 文件数=7 总行=1700`）。
- 根因链确认：入仓 `g2_arch_guard_w70.txt`（39733 / core-engine 1699）取证于代码批 `cad5aeb` 后、`RemoteLlmEngine.kt` 第三处 KDoc 补行前；该 +1 行发生在 docs 批之前的**取证-终态间**，g2 未重跑，四处文档沿用了中间态数。
- **处置**（按 W29 不回改历史证据 + 按报告①建议 2 折中）：① handoff §四 / 验收物 / 台账 W70 段三处 39733 → **39734 并注明终值口径**（「39733 = g2 取证时点值，终态实跑 39734，差额 = RemoteLlmEngine 第三处 KDoc 补行」）；② `g2_arch_guard_w70.txt` 不动（历史证据不回改），在其旁新增 `g2_arch_guard_w71_terminal.txt`（W71 取证的终态值）——让证据纸与证明对象同点。
- W69 的 `count_lines` 口径无回退（两边都走 `count_lines`，`CalibrationPolicy.kt` 仍是唯一缺尾换行文件）。

### 裁 3：报告① P1-3 —— luminance_probe.py 缺必红自证：**成立，采纳**

- W69 裁 6c 成文的「判据脚本必带必红」纪律对**新增判据脚本**生效；`luminance_probe.py` 是 W70 新增，有五格 PASS（绿态）与首轮中央带误判 RED 留档（量测区域错位的自我证伪），**缺「已知坏显示样本 ⇒ 必 RED」的定向红态**。
- **处置**：构造合成全黑面板样本（模拟 W41 缺陷态：全黑背景 + 全黑文字 + 零对比度）⇒ `rc=1` RED；好样本复跑 ⇒ `rc=0`；证据入 `evidence/raw/w71/`。阈值 L_thr=40 / C_thr=25 由脚本封版并注明。
- **落点修正**：不动 `evidence/raw/w70/luminance_probe.py`（在 `MANIFEST_w70` 覆盖内，改动即破 15/15 blob 复算；按 W29 不回改历史证据）——红态自证以**新脚本** `evidence/raw/w71/luminance_redstate_selftest.py` 落地（阈值与判定逻辑逐字同源复刻 w70 v2），伴生实跑 w70 原脚本对真机截图五格复跑 rc=0。

### 裁 4：报告① P1-1 / 报告② §四 —— 销账 7 行追认：**维持 W70 口径，W71 不动**

- 三份报告一致确认销账合规（可逆 + 逐行复核指路 + 未冒充用户确认）；报告①②明写「正当/合规」。
- 追认链仍在 handoff §八第 7 条待用户字面；W71 **不代裁**。若用户否决 ⇒ 逐行回 OPEN 两字符。
- 报告③建议 3「销账后台账自检回归」已执行 ✅：216 行全量重扫，7 行状态列/注记/指路词全在位、W3-05 承接词在行内（CARRIED 链头未断链）。

### 裁 5：报告① P2-1 —— app 对 core-design 传递依赖：**成立，采纳微修**

- `app/build.gradle.kts` 现只声明 `implementation(project(":core-overlay"))`；`AppNavigation.kt` import `core.design.TabSpec`、`AppScaffold.kt` 大量 `core.design.*` 均靠 core-overlay 的 `api(project(":core-design"))` 传递拿到。能编译但属隐性耦合——core-overlay 若改 `api`→`implementation` 或再拆分，app 立刻编译红。
- **处置**：app 显式加 `implementation(project(":core-design"))`（+1 行 + 注释 1 行）。M3 冻结不新增 G 编号。

### 裁 6：报告① P2-2 —— 同名 drawer strings 双侧手工同步：**成立，采纳单源化**

- `app/res/values/strings.xml` 12-19 行 8 条 `drawer_*` 已零引用（app 侧 .kt 全部改 import core-overlay），属死资源；两侧同值仅靠注释纪律维持。
- **处置**：**删 app 侧 8 条零引用条目**（真单源化，非校验器）。core-overlay 侧 8 条即唯一定义。app 侧注释同步更新。行为零变化（资源合并 app 同名优先 ⇒ 删后运行时取 core-overlay 值 = 原两侧同值）。

### 裁 7：报告① P2-3 —— 机械映射收尾契约缺行：**成立，采纳补行**

- W70 派单卡裁 5 / 验收物步 6 写了「纳入收尾契约」，但 handoff §九实际未列 `check-row-annotations.sh <wave>` 步骤（只列三处同值）。
- **处置**：W71 起 handoff §九收尾契约加该行；本波执行面已按新契约跑（`check-row-annotations.sh 71` 收尾必跑）。

### 裁 8：报告① P2-4 —— 第 0 车 `3cf5463` 0 run 未显式登记「未触发」：**登记零动作**

- W69 起一次性终止口径不逐号累计 ⇒ 不判红。本卡登记：若下一波恢复逐号计数，该格须补。W71 起每波对 docs 类提交按 W29 降级声明（Secret 跑 / Build 按 paths-ignore 0 run）。

### 裁 9：报告③建议 4 —— 抽屉深度行使：**采纳入真机回归**

- W70 只行使了「点汉堡开抽屉」一档；报告③建议补手势滑出/关闭、打开状态下页签切换/重建恢复。
- **处置**：真机回归项 D-drill（抽屉深度行使）加入本波真机清单。

## 二、W71 改动面（全部真实改动，零空转）

| # | 改动 | 类型 | 文件 |
|---|---|---|---|
| 1 | 39734 终值修正 + 终态取证证据 | 文档 + 证据 | handoff §四 / 验收物 / 台账 W70 段 / `evidence/raw/w71/g2_arch_guard_w71_terminal.txt` |
| 2 | luminance 红态自证 | 判据 + 证据 | `evidence/raw/w70/luminance_probe.py`（改）+ `evidence/raw/w71/`（红态结果） |
| 3 | app 显式依赖 core-design | 代码（微） | `app/build.gradle.kts`（+2 行） |
| 4 | drawer strings 单源化 | 代码（微） | `app/res/values/strings.xml`（-9 行） |
| 5 | 收尾契约加机械映射行 | 文档 | W71 handoff §九 |
| 6 | 真机抽屉深度行使 + 回声冒烟 | 真机 | D-drill 组 |
| 7 | N-1 第 16 次承登记（不重测、不翻案） | 台账注记 | W71 段 |

## 三、本波边界（不写成通过）

- 销账追认、`W16-03`/`W24-01` 二选一、F6 归属、两版《我的裁决》定版、1M/MCP 终局表述——**维持待用户字面**（W70 §八 7 条不变）。
- 前台服务维持路径 (b)（触发信号 = 真机 doze 强杀丢结算实证）；MCP ⛔vacuous；1M 真压 R4 永久不得写通过。
- 本波不销账、不新开 `W71-` 行（除 N-1 承次注记外零状态列改动）、不触碰 `W24-01`/`W16-03` 状态。
- `EXPECTED_TESTS` 928 不变（微修零 @Test 增删）。
