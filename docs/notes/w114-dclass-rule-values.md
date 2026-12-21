# W114 D 类机制规则值与设计注（0 Kotlin 部分）

> 件别：规则值落纸（D5 / D6 / D7 的 0 Kotlin 面）。D2/D3/D4 的代码面在 W114 主批
> （`ContextBudget` 必红断言 / `ConversationIdentity.capabilityMode` / `ToolRegistry.revision`
> + journal `rev=`），本件不重复。
> 出处口径（外审 W113 呈递件 §七 user_doc 6）：D 类机制名（source gate / WindowFreeze /
> CompactHistory / capabilityMode / revision / operation identity）系**审查报告转述**——
> MiniMax Code 0.8.5 正文 0 命中这些机制名、技术 PDF 未随件；本仓只取「思想形态」，
> 不引为任何判据的出处依据，实现以本仓代码与判据为准。

## 一、D5 · branch() fromCommittedBoundary 规则值

**规则**：分支从最近一次**已提交（settled）边界**分叉。

1. 分支 = 新 conversationId + 沿用父 sandboxId + 全新上下文（W106 规则值三句不变）；
2. 分支点的合法来源 = 父对话最近一条 `run_settled`（journal 0 孤儿是分支合法性的前提）；
3. **不重放未结算 run**：父对话存在 `run_started` 无 `run_settled` 时，分支仍可发起，
   但未结算 run 的状态**不进入**分支上下文（进程被杀恢复语义只对「当前对话」生效）；
4. **不改写已提交历史**：分支是追加（新 conversationId），父对话历史逐字保留。

机器面：journal `run_started`/`run_settled` 成对（既有判据）；`branchConversation()` 的
isCurrent 代次门（W111）保证分支后镜像刷新不误杀。本规则值与两者不冲突，只把「从哪里分」
写成明文。

## 二、D6 · CompactHistory 保留「已验证命令 / 已排除路径」规则值

**规则**：手动压缩（`ManualCompress`）与自动压缩的摘要，必须保留两类**可执行事实**：

1. **已验证命令**：压缩前历史里「模型调用过工具且工具返回 ok=true」的调用
   （工具名 + 参数摘要 + 结果摘要），不得被摘要泛化成「执行了一些操作」；
2. **已排除路径**：压缩前明确排除的候选（审批被拒的工具调用、`GateRejected` 记录、
   用户显式说「不要」的方向），不得在压缩后消失——否则模型会在压缩后重提同一被拒路径。

现状（0 Kotlin，本波不改代码）：`ManualCompress` 摘要由模型生成（`EngineBackedSummarizer`），
摘要字段未按上述两类结构化；`auto_compact=noop below_trigger` 语义不变。本规则值作为
六面批2「压缩摘要字段复用」的排期输入——摘要结构化时按本规则验收，不另开判据波。

## 三、D7 · 配置分层「一次性覆盖不落盘」+ 安装态/数据态分离（设计注）

> 背景：隐私历史重写三选项待裁（ⓓ，不代裁）。本注给一条**不 force-push 的收敛路**，
> 供用户裁决时参考；本波不动任何数据、不挪任何根。

**设计**（两层分离）：

1. **安装态 / 数据态分离**：安装态 = APK + 随包只读资源（代码路径）；数据态 =
   `filesDir/harness/`（沙箱 / 会话 / 日志 / 端点密文）。收敛路 = 把数据态根整体迁到
   可备份 / 可擦除的独立根（如 `externalFilesDir` 或用户可选目录），旧根保留只读影子
   一个版本周期后删除。全程不碰 git 历史 ⇒ 不需要 force-push。
2. **「一次性覆盖不落盘」**：设置页的临时覆盖（debug 开关、导入会话等一次性通道）
   只进内存态，不写回持久层；持久层只存用户显式保存的值。现状已部分满足
   （`RunnerKey` 快照、`promptTemplate` 会话级快照），缺口 = 设置页临时值与持久值的
   边界没有显式契约——补一条规则值：**凡「重进设置页就应回到持久值」的输入框，
   一律不得持有可写回的 StateFlow**。

代价与风险：数据根迁移要处理 FileProvider 路径、`run-as` 取证路径、既有沙箱懒加载
（`PlanFileStore` 的 `sandboxes/<sid>/plan.json` 相对根）——是一次带判据的结构波，
不是纯文档动作。本波只落设计注，不排期。

## 四、D8 · AGENTS.md 三段任务契约

见 `AGENTS.md` §十（W114 增补）：每项派单任务按「期望 / 允许 / 验证」三段写清，
与派单卡 §〇 对账表、验收物三列、四处数字相等同源。
