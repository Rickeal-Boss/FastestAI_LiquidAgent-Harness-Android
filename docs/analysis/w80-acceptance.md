# W80 验收物 — 退避可打断 / 判据射程 / 门禁形态 / 锚点订正

> 基线 `main b49a80f`（W79 交付 tip `0f49d36` + 纯文档回填）。代码提交 = 见 §八；交付判据以代码提交 + 双 run 为锚，不硬写「最终 tip」sha。
> 本件只写**实测值**；未触发的项一律标「未行使 / 未触发」，不写成通过。
> 隐私：不含端点标识（型号名 / URL / provider 名）、凭据、设备序列号、本机绝对路径。

## 一、结论速览

| 面 | 结果 |
|---|---|
| 代码 | 5 处真改：retry 退避可被 `stop()` 打断（信号下沉到 `AttemptCancellation`）、阶段 3 断言收紧到 `Failed(NETWORK)`、SSE 帧分隔符口径 2→**4 字节** + CRLFCRLF 边界用例、跨重试的**引擎级**端到端用例、`AttemptCancellation` KDoc 去陈旧自述 |
| 闸门 | fulltest **958/0/0/0**（15 模块）；arch-guard **PASS ok=27 vacuous=1 violation=0 fault=0**、全仓 **40175/42500**；`EXPECTED_TESTS` 956→**958** 同提交对账 |
| 门禁 | 本地 + CI 同口径补通用路径形态；探针 **8/8 RED、3/3 GREEN**；默认全扫 rc=0（三路 0）；`--selftest` 全态见 §六 |
| 真机 | **四个免费池端点全行使**（W79 未行使的 C/D 两格补齐）；停止收敛 journal `cancelled=true` + 日志 `run cancelled`；DET 双编同 sha + 装机同 sha |
| 挂账 | 216 行 / **52 CLOSED / 154 OPEN / 10 CARRIED 不变**；段数 54→**55**；零 `W80-` 行；`W19-09` 补 W80 行内注记（补 W79 两条裁决落点 + 本波 off-ledger） |

## 二、代码改动（逐文件）

| 文件 | 改动 | 判据 |
|---|---|---|
| `core-engine/.../AttemptCancellation.kt` | 新增 `stopSignal`（run 起点重建、`cancel()` 完成）+ `awaitStopDuringBackoff(timeout)`；KDoc 改为两级判据 | 引擎级用例 M1/M2 必红 |
| `core-engine/.../RemoteLlmEngine.kt` | retry 分支由 `delay(backoff)` 改为 `if (attemptCancel.awaitStopDuringBackoff(waitMillis)) { emit(Finished(CANCELLED)); return@flow }`；**499/500 行** | 同左 |
| `core-engine/src/test/.../RemoteLlmEngineBackoffStopTest.kt`（新） | 首 attempt 429 + `Retry-After: 60`，退避中 `stop()` ⇒ 服务端只收 1 次、2s 内 CANCELLED、无 `Failed` | 必红见 §五 |
| `core-data/src/test/.../EngineRunResetWiringTest.kt` | 阶段 3 由「事件非空」升级为「必须含 `Failed(NETWORK)`」 | 死端口路径；CONFIG 失败不再能冒充 |
| `core-net/.../SseEventParser.kt` | KDoc：分隔符最多 **4 字节**（`\n\n` 2 / `\r\n\n` 3 / `\r\n\r\n` 4），上限 +4 | 文档级，不改阈值 |
| `core-net/src/test/.../SseEventParserTest.kt` | 新增 `crlfSeparatorCostsFourBytesAgainstTheFrameLimit`：内容 = 上限-4 过、上限-3 抛 | M3 必红 |
| `.github/workflows/build.yml` | `EXPECTED_TESTS` 956→**958** | 同提交对账（严格 `^\s*@Test\b` 实算 958） |

**G10 约束下的实现偏差（如实登记）**：停止信号原计划放 `RemoteLlmEngine` 私有字段，实测会到 522 行顶爆单文件 500 上限；改为落在 `AttemptCancellation`（87/500，模块 1826/2600），`RemoteLlmEngine` 只留 6 行调用。服务端行为不变。

## 三、门禁改动（本地 + CI 同口径）

- 新增形态：① 盘符 + 单分隔符 + 两段名（`(?![ntr])` 排除 JSON 转义）② 反斜杠工作区字面 ③ UNC ④ `/mnt/<d>/` ⑤ `/(home|Users)/<name>/`；保留原八类字面。
- 修一处**会挂死**的实现缺陷：`grep -- ""` 在空文件名 / 非普通文件时会退回读 stdin，实测挂起 39 分钟；三处调用加 `[ -f ]` 守卫 + `</dev/null`。
- 历史本地日志 `_w66_fulltest2.log`（269 KB，43 处旧路径）按「内容哈希 + 相对路径」双键进 `scripts/fixtures/w46-gate-legacy-hashes.txt`；tracked 路永不豁免。
- 首判标注：两处注释均写 `首判：W80（W79 证据纸路径泄漏复盘；多 -e 根因说法经受控探针证伪）`。

## 四、守恒与闸门

| 项 | 值 |
|---|---|
| fulltest | **958 / 0 / 0 / 0**，15 模块有结果（core-overlay 无测试源集，既定口径） |
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40175**/42500；core-engine **1826**/2600；core-net **913**/1200；core-agent 6442/6500；core-design **12600/12600**；G12 **199/200**；G20 149 |
| EXPECTED_TESTS | **958** ↔ 实算 958 |
| 3b-ext 本地三路 | route1=0 / route2=0 / route3=0，rc=0（`g0_secret_gate_w80.txt`，head `b49a80f` dirty=yes） |
| Python unittest | 见 `verify-manifests` 与既有 15 条（本波未改 Python 工具） |

## 五、必红变异（三条，逐字节还原）

| # | 变异 | 结果 | 还原 sha256 |
|---|---|---|---|
| M1 | retry 分支退回 `delay(waitMillis)` | `RemoteLlmEngineBackoffStopTest` FAILED（TimeoutCancellationException） | `f5c46088…` |
| M2 | 删 `cancel()` 里的 `stopSignal.complete(Unit)` | 同一用例 FAILED | `8158238f…` |
| M3 | SSE 用例「刚好放下」上限 32→31 | `SseEventParserTest` 13 tests / 1 failed | `477ca1c6…` |

## 六、门禁自检与真机

- `--selftest`：**W80 实际只有定向两态**，见 `g3_secret_gate_two_state_w80.txt`（探针在场 RED → 移除 GREEN）+ `gen_form_probes_w80.txt`（8 正例 / 3 反例）；**全量 `--selftest` 未完成**（两轮 57m40s / 18m05s 被时限杀，原因见该件文末）。原引用的 `g3_secret_gate_selftest_w80.txt` 不存在，W81 已订正为上述实物（W81 修复后完整 rc=0 见 `evidence/raw/w81/g3_secret_gate_selftest_w81.txt`）。
- 真机：见 `device_probe_w80.txt` —— 四端点全行使（含 W79 未行使的 C/D）、停止 `cancelled=true`、journal 80→104 行 12 对 0 孤儿、DET 双编同 sha `d280932b…` + 装机同 sha、截图应用栏打码带内单色带外差分 0。

## 七、绿纸锚点

`evidence/raw/w80/verify_manifests_w80_final.txt` git blob `cca27c138ca886bb6b44fa97b38c3219b897bead`、内容 sha256 `0e307d370f43f672bad37d0beb26ae03682a16fe90d68a8f246638cd83d4288c` / **1766 B（LF blob 口径；工作树 CRLF 1790 B 不是锚点）**；summary `manifests=22 rows=355 ok=354 bad=0 selfref=1 faults=0 rc=0`；纸内 `head = 0c740452a44e06f0a551226258b879f1e541f1f0`（代码/证据批提交）。双命令：blob id = `git hash-object <file>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`（LF 归一）。

## 八、CI（公开 API 四字段）

**CI（公开 API 四字段）**：交付判据 = **Secret scan `46850511445` success / Build `46850511471` success**，head_sha=`858188b8aaf3144e714cf59ca019933b3298020c`（push `0f49d36..858188b`，事件 push）。代码提交 `0c74045`、证据批 `858188b` 与更早的 `b49a80f` 在连续推送中聚合到 tip `858188b` 的双 run —— 按 W29 只声明代码提交存在、不冒充 run head_sha；curl 直连 + cache-busting 实取。

### 6.1 W81 补：W80 取证锚点身份对照（四闸门 head 身份缺项闭合）

外审（R2 P1-1）逐件实读：`g0`/`g2`/`g3`/`g4` 首行 head 全为 `b49a80f…`，而代码提交 `0c74045` 的 commit 时点为 09:19:39Z，晚于四件 `at`（08:29–09:18Z）⇒ 四闸门取证于「代码已改、HEAD 仍指基线」的 dirty 工作树。数值经外审独立复算与交付树逐值一致（40175 / 1826 / 913 / 958），故定性为**锚点身份标注缺项**，非数值错、非未重跑、非造假。

| 证据件 | 纸内 head | 取证时树内容 | 三限定（取证时 HEAD / 交付锚 / 重出时 HEAD） |
|---|---|---|---|
| `g0_secret_gate_w80.txt:1` | `b49a80f…` | dirty（含 W80 全部代码改动；纸内自带 `dirty = yes`） | `b49a80f` / `0c74045` / 无（原件未重出） |
| `g2_arch_guard_w80_final.txt:3` | `b49a80f…` | 同上（原纸未标 `dirty`，此表补登） | 同上 |
| `g3_arch_guard_selftest_w80.txt:1` | `b49a80f…` | 同上（原纸未标） | 同上 |
| `g4_fulltest_w80.txt:1` | `b49a80f…` | 同上（原纸未标） | 同上 |
| `verify_manifests_w80_final.txt:1` | `0c74045…` | 干净（代码/证据批已提交） | `0c74045` / `0c74045` / — |
| `changed_files_report_w80.txt:1` | `0c74045…` | 干净 | `0c74045` / `0c74045` / — |
| CI 双 run `head_sha` | `858188b…` | 证据批 tip | — / `858188b` / — |

**三限定口径**：`取证时 HEAD` = 纸内 `head` 行值；`交付锚` = 代码提交；`重出时 HEAD` = 若该件曾重出则登记重出时 HEAD。W80 四闸门原件**未重出**（`MANIFEST_w80` 已锚定字节，本波不改），第三列如实写「无」。
**W81 起口径**：四闸门改在**代码提交后、干净树**取证 ⇒ 纸内 head = 代码提交，`dirty` 显式打印；`g0` 仍作为提交前闸门在 dirty 树取证，但必须自带 `dirty = yes` 且按本表三限定登记。
