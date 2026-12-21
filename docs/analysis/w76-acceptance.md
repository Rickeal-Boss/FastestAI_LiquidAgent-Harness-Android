# W76 验收物（2026-12-01）

> 波次：W76 收口波。基线 W75 `1af933e16e56` → 本波终态（见步 8）。
> 性质：三条 P1 断根 + P2 分流登记 + 多模型真机矩阵。**零 Kotlin 生产代码改动**（`git diff -- '*.kt'` 为空）。
> 判定四态：`✅ 通过` / `⚠️ 部分` / `⛔ 不适用` / `⛔ vacuous`（判据没被行使）。

## 步 1：三份外审分歧裁决（逐条给值）

详见 `docs/w76-dispatch.md` 裁 1–裁 6。汇总：

| 报告 | 结论 | 裁决 |
|---|---|---|
| 报告① P1-1 DET 交付 hash 矛盾 | ✅ 成立（本仓复核：`6b497163` 全仓仅命中 g1 一处、三份文档零命中） | 三处改终态 + DET-2 限定取证时点 + 悬空指路由本波实体复验落位 |
| 报告① P1-2 提交号混用 | ✅ 成立（五套号实取各不相同；`cb789653` 是 W74 docs 批不是代码提交） | 台账 :1075 + handoff §九订正；删「最终 tip」矛盾句 |
| 报告① P1-3 G10「触碰」 | ✅ 成立（W75 12609/12600 真 VIOLATION） | 只登记事实两侧，裁定权归用户（方向变更） |
| 报告① P2 × 7 | ⚠️ 部分采纳 | 3 条落地、2 条「登记不改」（判据升级禁令）、2 条维持原判 |
| 报告③ P2 触发信号③判别力 | ✅ 成立 | 复核进程级语义 + 补展开态数值；不升级判据、不写「行为级已验证」 |
| 报告② P1（W75 Build 判红） | ✅ 已在 W75 增补批闭合，本波复核 API 四字段一致 | 不重开 |
| 报告② 建议（step 分离等） | ⛔ 不适用 | 工作流已三 step 分离（逐行核过），改则无收益 |

## 步 2：代码 / 工具改动

| 面 | 内容 | 判据 |
|---|---|---|
| Kotlin 生产代码 | **零改动** | `git diff 1af933e..HEAD -- '*.kt'` 为空 |
| 测试 | **零 `@Test` 增删**，`EXPECTED_TESTS` 929 不动 | fulltest 929/0/0/0 |
| 守卫 / 阈值 | `LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 模块数 16 全不动 | arch-guard PASS |
| 工作流 | 不改 | — |
| 文档 | W76 段 + 两行注记 + W75 三处订正 + W76 派单/验收/交接 | 三处数字相等、`check-row 76` rc=0 |

**为什么零代码**：三条 P1 全是记录口径缺陷（文档写错值 / 提交号身份错 / 触发信号被解释），不是代码缺陷；外审报告亦一致判定「代码方向正确、零回归」。本波按用户「先测试再决定改什么」的指令走真机，真机未暴露新缺陷 ⇒ 不改代码。**不为了「有改动」造改动。**

## 步 3：本地闸门

| 闸 | 命令 | 结果 |
|---|---|---|
| 架构守卫 | `bash scripts/arch-guard.sh` | ✅ `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **39769**/42500、core-design **12600/12600** |
| 守卫自测 | `bash scripts/arch-guard-selftest.sh` | ✅ **31/31 PASS**（315s） |
| 全量单测 | `bash scripts/fulltest.sh` | ✅ **929 / 0 / 0 / 0**；15 模块有结果（core-overlay 无测试源集，warning 既定口径） |
| Python 用例 | `python -m unittest discover -s scripts/tests` | ✅ **15/15 rc=0**（不占 `EXPECTED_TESTS`） |
| 清单复核 | `python scripts/verify-manifests.py` | ✅ **终态 18 份 / 282 行 / ok=281 / selfref=1 / bad=0 / faults=0 / rc=0**（278/277 为 W76 清单 11 件时点值，281/280 为工具修复时点 14 件值；收尾以终态绿纸为准） |
| 密钥扫描 | `bash scripts/w46-local-secret-gate.sh` | ✅ route1/2/3 全 0、rc=0 |
| 段-行映射 | `bash scripts/check-row-annotations.sh 76` | ✅ rc=0（2 个 ID 行内均含 W76 注记）；`75` 仍 rc=0（8 ID） |

## 步 4：DET（出包确定性）

- **DET-1**：删 APK 两次重建，均 `6b497163a5676fb5c989626dc60d7f892740532052d51976f750bbd2010d336c` / 68,525,278 B ✅
- **跨波一致性**：该值与 W75 权威件 g1 声明的终态交付包一致 ⇒ W75 的「终态 = 6b497163…」在本环境**独立复现**。
- **DET-2**：装机（push + `pm install -r` Success）→ `pm path` → `adb exec-out run-as cat` 拉回 → sha256 逐字节一致 ✅（补 W75 遗留的终态装机复验缺口）
- ⚠️ 冷缓存首编未重跑（W75 已登记差异在 zip entry 元数据、逐 entry diff=0），不冒充冷缓存结论。

## 步 5：真机（Android 13 / SDK 33，有线 adb，唤醒三步法）

| 判据 | 结果 |
|---|---|
| 回声（端点 A） | ✅ `W76PONG` / `W76TAIL` / `W76REBOOT` / `W76INSTALL` 四轮逐字 |
| 回声（端点 B） | ✅ `W76NANO` 逐字 |
| 回声（端点 C） | ⚠️ 回答 `This is the final answer`（**非逐字，模型遵从性差异，不写「回声通过」**）；算术 `2+3` → `5` ✅ |
| 端点 D | ⛔ 未行使（在位登记，不写「已验证」） |
| journal 配对 | ✅ 34→48 行，**7/7** started/settled 配对、`frozenMs=0`、无孤儿 |
| 抽屉开/关 | ✅ 遮罩 x1000,y1200 关闭后关键字 0 命中 |
| shader 探针 | ✅ force-stop 重启后命中 1 次、降级 0 次；同进程后续会话 0 新增命中 = AtomicBoolean 设计预期（进程级语义首次实证） |
| 数值判据（5 格） | ✅ 深色收起 P50=36/C=105、深色底栏 P50=21/C=86、浅色底栏 P50=235/C=55、浅色展开 P50=243/C=180、深色展开 P50=37/C=146 |
| 脱敏 | ✅ 三张图应用栏整条打码、带内单色占比 1.000、带外 `outside_diff=0`、PNG sig/IEND/1080x2400 全 OK |

**如实登记的取证插曲**：① 会话中断 6 小时后 adb 首连 `unauthorized` 一次，`kill-server`+`start-server` 恢复（非缺陷）；② 输入框残留未发送旧题面叠加，force-stop 重启后干净复测（非缺陷）；③ `adb shell "run-as cat" > file` 拉 APK 得 69,749,649 B / `20f1972f…`（LF→CRLF 翻译毁坏二进制），改 `adb exec-out` 后精确对上 —— 二进制读取必须 exec-out 的本波实证。

## 步 6：挂账处置

- 状态列 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED 不变**，段数 50→**51**，零 `W76-` 行。
- 行级注记 2 行：`W16-03`（G10「触碰」事实两侧 + 顶格余量 0 风险）、`W24-01`（触发信号③复核 + 展开态数值 + 多模型矩阵）。
- **不销账**：W24-01 / W16-03 / W9-01 及历史 OPEN 老号一行不动；销账权在用户。

## 步 7：绿纸锚点（当场登记）

- `evidence/raw/w76/verify_manifests_w76_final.txt` git blob `sha256=3bc0d4f2307d2150540200900198d48e700bed4522ab5ed0e5b274e4d00be53b` / **1479 B**；**W76 起统一正斜杠路径（0 处反斜杠）**，根因修在工具展示层而非改纸（见 `tool_fix_manifest_paths_w76.txt`，含必红变异 m1）。
- 对照命令：`git show HEAD:evidence/raw/w76/verify_manifests_w76_final.txt | sha256sum`（LF 归一；工作树 CRLF 口径不同，勿混用）。
- 历史纸（W74 `f1f5940a…` / W75 `13608bcb…`）字节不动、锚点继续有效；反斜杠口径只在新纸上分流。

## 步 8：收尾契约（三处同值）

交付判据 = **Secret scan `46645267343` success / Build `46645267803` success**，`head_sha=c8fa6ea4675d…`（公开 API 四字段实取：`completed`/`success`/`push`，6 个 check 全 success —— Assemble Debug / Unit tests / Arch guard / Lint / Secret scan ×2）。

- 三处同值：本步 / 交接 §七 / 台账 W76 段 CI 行。
- 本波提交数与 run 号：按 W29 只声明存在、不逐号累计；**不宣称某个提交是 tip**。
- 绿纸 git blob 声明值：`sha256=3bc0d4f2307d2150540200900198d48e700bed4522ab5ed0e5b274e4d00be53b` / **1479 B**（与交接 §九、台账 W76 段三处同值；提交不改文件内容 ⇒ 提交后按同命令复核不变）。

## 步 9：明确未做 / 边界

- 未做：MCP 端到端（⛔vacuous，仅理论推演）、1M 满窗真压（R4 永久不得写通过）、doze 强杀（路径 (b) 维持关账）、前台服务路径 (b)、`finishReason` 接诊断卡。
- 已知边界（如实登记、不冒充闭合）：Python 顺序断言仍弱（P2-5）、探针日志字面仍强（P2-6）、余项四件 1/2/3 无独立证据件（P2-7）、用户《新裁决》7 条逐字值不在仓内（P2-3）。
- 不写：不把「判定齐」写成「已销账」；不把「未触发」写成「已验证」；不把 L3 日志写成 AGSL 编译成功。
