# W82 验收物 — 门禁旁路封堵 / 信号清理 / 两处文件级下沉 / 锚点机械校验

> 基线 `main 1720a7e`（W81 tip）。**代码批 `1d4c1aa`**、证据批 `1bc2672`。现役仓 `harness-v2`。
> 本件为**实测值 + 外审值 + 推断**三标注；凡未实测的写「未行使」。

## 一、结论速览

| 面 | 结果 | 证据 |
|---|---|---|
| 门禁旁路（A-2） | **真修**：正常入口检测 `GATE_SELFTEST_PATHS` 非空 ⇒ `SCOPE_LIMITED` + rc=2 | `g3c_selftest_bypass_w82.txt`（四态 rc=1/2/1/0） |
| 门禁信号清理（A-3） | **真修**：trap `RETURN` → `EXIT`+`INT`/`TERM`；SIGTERM 后 index 与文件均干净 | `g3d_selftest_sigterm_w82.txt`（staged=1 → exit=143 → in_index=no） |
| 门禁 selftest | 完整 GREEN `SELFTEST_FAILS=0` / rc=0；注入必失败 `SELFTEST_FAILS=2` / rc=1 | `g3_…txt` / `g3b_…txt` |
| STATE 5 | **改自生成样本**（不再依赖本机 `_w12_archguard.log`），干净克隆同路径行使 | `g3_…txt` 内 double-key 两行 |
| `RemoteLlmEngine` | **499 → 429 行**（错误分类三函数外提 `HttpFailureClassifier.kt`） | `g2_…txt` core-engine 1850/2600 |
| `AgentRunner` | **199 → 183 行**（cancel/常量/describe 外提 `AgentRunnerCancel.kt`），G12 余量 1→17 | `g2_…txt` G12 183/200 |
| 锚点机械校验 | 新增 `check-anchors.py`：23 条绿纸锚点 0 误差；三组历史错值全红 | `check_anchors_w82.txt` |
| 真机 | 三模型逐字 + 停止三证 + journal 64 对 0 孤儿 + 脱敏差分 0 | `device_probe_w82.txt` |
| 结构余量 | core-design **12600/12600 未动**；core-kernel 449/450 未动（二选一待用户） | `g2_…txt` |

## 二、改动面（逐文件）

| 文件 | 改动 | 行为影响 |
|---|---|---|
| `scripts/w46-local-secret-gate.sh` | +50/−18：正常入口 fail-closed（`SCOPE_LIMITED` + rc=2）；cleanup 改 `trap EXIT/INT/TERM`；STATE 5 自生成样本 + 临时册；STATE 1 补打 `ROUTE2_HITS`；6 处内部子调用带 `GATE_SELFTEST_INTERNAL=1` | 正常扫描口径不变（仍全树）；受限入口从「静默绿」变「故障红」 |
| `scripts/check-anchors.py`（新） | 103 行：绿纸四元组复算 + `--selftest` 三组历史错值 | 本地工具，不进 CI、不新增 G |
| `core-engine/.../HttpFailureClassifier.kt`（新） | 110 行：`configFailure` / `classifyHttpFailure` / `looksLikeContextOverflow`，`contextLimitHint` 以 lambda 传入 | 逐字搬运，分类结果不变 |
| `core-engine/.../RemoteLlmEngine.kt` | 499→**429**：删错误分类段、三处调用改走分类器、删两个不再用的 import | 无（现有 104 条 core-engine 用例全绿） |
| `core-agent/.../AgentRunnerCancel.kt`（新） | 47 行：`cancel()` + `CANCELLED_MESSAGE` + `describe()` | 逐字搬运，顺序契约不变 |
| `core-agent/.../AgentRunner.kt` | 199→**183**：cancel 留 1 行委托、companion 只留 `BUSY_MESSAGE`、`describe` 走 `AgentRunnerCancel.describe` | 无（现有 298 条 core-agent 用例全绿） |
| `core-engine/.../AttemptCancellation.kt` | +4 行 KDoc：`@Volatile` 引用 + `CompletableDeferred` 线程安全 ⇒ 锁外 `await()` 合法 | 无代码改动 |
| `core-engine/test/.../RemoteLlmEngineBackoffStopTest.kt` | `delay(300)` → `delay(500)` + 注释 | 测试时序更稳，判据不变 |

**零 `@Test` 增删**（958→958）、**零阈值改动**（`LINE_CAPS` / `TOTAL_LINE_CAP` / `EXPECTED_TESTS` 全未动）、**零新增 Gradle 模块**、**零 CI job 新增**。

## 三、门禁四态（真修，逐态实测）

### 3.1 旁路封堵（A-2）

树内放一件含真路径形态的探针，四态实跑：

| 入参 | 期望 | 实测 |
|---|---|---|
| 默认入口 | 命中 RED | rc=1，`RED ignored: _w82_bypass/probe.txt` |
| `GATE_SELFTEST_PATHS=docs`（正常入口） | **fail-closed** | **rc=2**，输出 `SCOPE_LIMITED=docs` + `SELF_FAULT scope-limited entry` |
| `GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS=_w82_bypass` | 内部路径可用 | rc=1（RED 命中） |
| 探针移除后默认入口 | 0 命中 | rc=0 |

W81 版在第二态返回 **rc=0**（静默绿）；这是安全门禁的静默旁路，不是普通开关。

### 3.2 信号清理（A-3）

副本脚本在 STATE 2b 的 `git add -f` 后注入 `sleep 30`，等探针入 index 后发 SIGTERM：

```
staged_before_kill=1
exit_after_term=143
in_index_after_kill=no  file_exists=no
```

W81 版同法实测为 `in_index_after_kill=True`（`trap RETURN` 不覆盖信号）。

### 3.3 selftest 完整态与失败注入

| 态 | 结果 |
|---|---|
| 完整 `--selftest` | `SELFTEST_FAILS=0` / `SELFTEST RESULT: GREEN` / rc=0（119s） |
| 注入（`MNT_RE` 改 never-match，副本脚本） | `SELFTEST_FAILS=2` / RED / rc=1（STATE9d + STATE9f，与外部审查独立复跑同值） |

**与 W81 的差别**：W81 的注入写进 tracked 脚本、失败集合混入 3 个自命中连带（5 个）；本波用副本脚本，失败集合可逐条归因（2 个，均为目标态）。

### 3.4 STATE 5（A-6）

自生成 `_w49/selftest_src.jsonl` + 临时册 `_w49/selftest_book.txt`（`LEGACY_HASHES` 命令级覆盖），复制到 `_w49/brand_new_path.jsonl`：

```
RED same-content new path hit: _w49/brand_new_path.jsonl (double-key OK)
dup removed: GREEN
```

干净克隆无 `_w12_archguard.log` 时不再 SKIP。

## 四、两处文件级下沉（A-13/A-14）

| 文件 | 前 | 后 | 余量变化 | 行为判据 |
|---|---|---|---|---|
| `RemoteLlmEngine.kt` | 499/500 | **429** | 1 → 71 | `core-engine` 104 条全绿 |
| `AgentRunner.kt` | 199/200（G12） | **183** | 1 → 17 | `core-agent` 298 条全绿 |

全仓 40175 → **40224（+49）**，为两个新文件的 header/package/import/KDoc 拆分开销（W66 先例同型：+41）；`TOTAL_LINE_CAP 42500` 未动。

**必红变异（如实登记，不做美化）**：

| 变异 | 期望 | 实测 | 判定 |
|---|---|---|---|
| M1 删 `active.state.markCancelled()` | `cancelEmitsCancelledWithPartialText` 红 | **绿** | `executeLoop` 的 `catch (CancellationException)` 里还有一次 `markCancelled()` ⇒ 双保险，单删不红 |
| M2 删 `active.job?.cancel(...)` | 同上红 | **绿** | `HangingEngine.stop()` 完成 gate，流正常结束 ⇒ stop 是真正收敛点 |
| M3 删 `engine.stop()` | — | **未行使** | 会让 `job.join()` 永久挂住（测试无超时守卫），不试 |

**结论**：cancel 三步互为冗余，当前测试集下「单步删除必红」不成立；外提的正确性由「958 条全绿 + 逐行搬运 + 真机停止三证」保证。**不把「测试全绿」写成「行为级必红已证」**。

## 五、守恒与闸门（代码提交后，证据未提交 ⇒ dirty=yes）

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | route1=0 / route2=0 / route3=0，rc=0（`g0_secret_gate_w82.txt`，head=`1d4c1aa`） |
| 0' 提交前 | rc=0，head=`c3bcb76`（`g0_secret_gate_w82_precommit.txt`） |
| 1 出包 DET | DET-1 双删重编同 sha `d3f25e58…` / 68,558,522 B；DET-2 装机包同 sha；**首编 `802b4093…` / 68,964,852 B 登记为增量打包残留**（不作锚） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40224**/42500；core-engine 1850/2600；core-agent 6467/6500；core-design 12600/12600；G12 **183/200**；G20 149 |
| 3 arch-guard selftest | **31/31 PASS**（365s） |
| 4 fulltest | **958/0/0/0**（15 模块有结果；core-overlay 无测试源集为已知口径） |
| 门禁 selftest | GREEN rc=0（119s）；失败注入 rc=1 |

## 六、真机（Android 13 / 有线 adb / 唤醒三步法；端点 A–C 代称）

| 项 | 结果 |
|---|---|
| 模型 A（1M 档） | `W82ECHO1` 逐字；1.8k in / 32 out |
| 模型 B | `W82ECHO2` 逐字；1.8k in / 166 out |
| 模型 C | `W82ECHO3` 逐字；1.8k in / 92 out |
| 停止收敛 | UI 3.7s 回「发送」+ journal `cancelled=true`（activeMs=8156）+ 日志 `run cancelled chars=0` |
| 对照 | 全库 64 对：`cancelled=true` 8 / `false` 56 ⇒ 非恒真 |
| journal | 120 → 128 行（4 对），0 孤儿 |
| 截图 | 应用栏 y=125..330 全宽打码；带内主色 99.84%；**带外逐像素差分 0**（W81 只报颜色数） |

未行使：端点 D（OR 免费格）、MCP 端到端（⛔vacuous）、1M 满窗真压（R4 永久边界）、doze 强杀。

## 七、绿纸锚点

`evidence/raw/w82/verify_manifests_w82_final.txt` git blob `fa0eb201f7c07eb4ad11611c47e6f79fb182c657`、
内容 sha256 `3c59c58549fd03cbdfc728d2234b457f1cb17d2877f797ccae39f23fa9adc3d9` / **1912 B（LF blob 口径；工作树 CRLF 1938 B 不是锚点）**；
summary `manifests=24 rows=388 ok=387 bad=0 selfref=1 faults=0 rc=0`；纸内 `head = 1bc2672766096b3db27aaf56ffd494e0c275f4b9`（证据批提交）。
双命令：blob id = `git hash-object <file>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`（LF 归一）。

**三限定**：① 取证时 HEAD = 证据批 `1bc2672`（证据文件已提交、文档未提交）；② 交付锚 = CI 双 run 的 head_sha（见 §八）；③ 重出时 HEAD = 若绿纸再生成，head 行会变、blob id 随之变，需重登记。

**机械复核**：`python scripts/check-anchors.py` 对本文与交接的四元组逐件复算（23 条 0 误差）；`--selftest` 用 W81 的 CRLF 错值（`7d050645` / 1864 / `652b860…`）自证会响。

## 八、CI（公开 API 四字段）

交付判据 = **Build `46927959687` success / Secret scan `46927959744` success**，head_sha=`1bc2672766096b3db27aaf56ffd494e0c275f4b9`（push `1720a7e..1bc2672`，事件 push）。
Build 五个 job 全 success（Assemble Debug / Unit tests / Arch guard 28 条判据（job 名历史标签 26 条）+ mutation selftest / Lint baseline / Secret scan gitleaks + trufflehog），
逐步含 `Verify evidence manifests (mechanical parser + real manifests)` 与 `Reconcile EXPECTED_TESTS with real @Test count`；curl 直连 + cache-busting 实取。
收尾批（本文件 + 交接 + 台账 + 绿纸）为纯 docs/证据提交，其 run 按 W29 只声明存在、不作交付锚。

## 九、未做 / 边界

- **未做**：core-design 模块级拆分（W81 派单卡 #16「独立成波」；本波只出设计参数，`docs/w82-dispatch.md` §三.4）；core-kernel 二选一（用户未给值）；发现 A；两版《我的裁决》定版；MCP 端到端；1M 满窗。
- **不写成通过**：MCP ⛔vacuous；1M R4 永久不得写通过；「测试全绿」≠「行为级必红已证」（§四）；端点 D 未行使。
- **证据字节冻结**：`evidence/raw/w79|w80|w81/**` 本波零改动（A-4/A-5/A-10/B-5 均按此处置）。
- **两处已知笔误登记（不改字节）**：`mask_screens_w81.py` docstring 写 W80；`mask_check_w81.txt` 有 `99%%`。均为 MANIFEST_w81 锚定件，文字级、不影响判据。
