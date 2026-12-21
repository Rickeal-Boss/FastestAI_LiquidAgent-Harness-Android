# W81 验收物 — 证据锚点身份 / 门禁 selftest 真修 / P2 清扫 / 多模型池真机

> 基线 `main 1b64169`（W80 制品清单 tip）。代码提交 = `652b860`；交付判据以代码提交 + 双 run 为锚，不硬写「最终 tip」sha。
> 本件只写**实测值**；未触发的项一律标「未行使 / 未触发」，不写成通过。
> 隐私：不含端点标识（型号名 / URL / provider 名）、凭据、设备序列号、本机绝对路径。

## 一、结论速览

| 面 | 结果 |
|---|---|
| 门禁（真修） | 2 处正则收紧（盘符段首 n/t/r 空过、多字符挂载点漏检）+ selftest 失败累计与复扫范围；完整 `--selftest` **首次跑通 rc=0 / 142s**（W80 两轮 57m40s / 18m05s 被杀）；必失败注入态 rc=1 |
| 证据锚点 | W80 四闸门 head 身份缺项由逐件对照表 + 三限定闭合（§6.1 已入 W80 验收物）；W81 四闸门改在**代码提交后 clean tree** 取证，纸内 head = `652b860` |
| 挂账 | 216 行 / **53 CLOSED / 153 OPEN / 10 CARRIED**（`W24-01` 按用户裁决销账 1 行）；段数 55→**56**；零 `W81-` 行；`check-row 81` rc=0 |
| 真机 | 免费多模型池 4 模型行使（3 逐字 + 1 两轮未达如实登记）；停止收敛三证；journal 104→118 行 7 对 0 孤儿；DET 双编 + 装机同 sha |
| 代码 | **零 `.kt` 改动、零 `@Test` 增删**（`EXPECTED_TESTS` 维持 958）、零阈值改动 |

## 二、改动面（逐文件）

| 文件 | 改动 | 判据 |
|---|---|---|
| `scripts/w46-local-secret-gate.sh` | `PATH_RE` 收紧 `(?![ntr](?![A-Za-z0-9_.-]))`；`MNT_RE` 改 `[A-Za-z0-9_-]+`；selftest 失败累计 + `exit` 透传；`GATE_SELFTEST_PATHS` 限定复扫；探针字面拼装 | §五 自证两态；默认全扫三路 0 |
| `.github/workflows/secret-scan.yml` | 同口径两处正则 + 注释（W81 修订说明） | 与本地逐字一致 |
| `docs/analysis/w80-acceptance.md` | 新增 §6.1 逐件 head 对照表 + 三限定；`--selftest` 引用订正 | 6 件三值齐全 |
| `docs/handoff-20261202-wave80.md` | §六 门禁 selftest 行改指实物 + 射程句 | 悬空引用 0 |
| `evidence/raw/w80/MANIFEST_w80.txt` | 改名同步（path 列）+ W81 改名注记 | `verify --wave 80` rc=0、rows 15 |
| `docs/06-deferred-ledger.md` | `W24-01`→`CLOSED`（用户裁决）；`W16-03` / `W19-09` / `W3-04` / `W6-05` / `W9-07` 五行 W81 注记；`check-row 79` 补格；W80 段补射程 + 对照表指路；W81 段立项 | awk 216/53/153/10、段 56、`check-row 81` rc=0 |
| `docs/01-architecture.md` | 新增 §6.2.1 取消窄窗长期边界 + 线程/调度假设 | 不碰 `AgentRunner.kt`（G12 199/200） |
| `docs/w79-dispatch.md` | `:74` 补 W80 证伪复核注记（不改历史结论） | 命中 1 处 |
| `docs/w81-dispatch.md`（新） | 22 项分歧裁决 + 用户裁决 2 项 + 证伪质量前置 | — |

**未改**：任何 `.kt`、任何 `@Test`、`LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 阈值 / CI job 数；任何历史证据件字节（W80 四闸门原件未重出）。

## 三、门禁 selftest：根因量化与修法

| 项 | 实测 |
|---|---|
| ignored 枚举总量 | **10081 件**（build/.gradle/.kotlin ≈ 9615 件，循环内已 skip ⇒ 实际逐文件 grep ≈ 466 件） |
| 单次全扫耗时 | **1m49s**（13:23 实跑）/ **1m56s**（11:47 实跑） |
| W80 内部全扫次数 | 17 次（STATE 1 只 6 次 + 6 处 `bash "$0"` 子调用各 3 路）⇒ 57m40s 被杀 |
| W81 修法 | STATE 1 保留一次全树回归；其余复扫用 `GATE_SELFTEST_PATHS` 把 untracked/ignored 枚举限定到探针目录 |
| 修复后完整跑 | **rc=0 / 142s**（`g3_secret_gate_selftest_w81.txt`），全部 9 个 STATE + 双键态 + hostname 两态 + 形态两态通过 |
| 失败累计 | 每处 `SELF_FAULT STATE<n>` 计数，结尾 `SELFTEST_FAILS=n`；`--selftest` 透传 `exit $st_rc` |

## 四、守恒与闸门（clean tree，head = `652b860`）

| 项 | 值 | 证据 |
|---|---|---|
| 3b-ext 本地三路 | route1=0 / route2=0 / route3=0，rc=0 | `g0_secret_gate_w81.txt` |
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40175**/42500；core-engine 1826/2600；core-net 913/1200；core-design 12600/12600；G12 **199/200**；G20 149 | `g2_arch_guard_w81.txt` |
| arch-guard selftest | **31/31 PASS**（323s），rc=0 | `g3_arch_guard_selftest_w81.txt` |
| fulltest | **958 / 0 / 0 / 0**（15 模块有结果，core-overlay 无测试源集），rc=0 | `g4_fulltest_w81.txt` |
| 严格 `@Test` | 958 ↔ `EXPECTED_TESTS` 958（零增删，build.yml 未改） | 本波零 `.kt` |

**取证口径（W81 起）**：四闸门在**代码提交后、clean tree** 取证 ⇒ 纸内 `head = 652b860`（交付锚）；`dirty=yes` 仅因证据纸自身尚未提交（untracked），非代码未入树。三限定：取证时 HEAD = `652b860` / 交付锚 = `652b860` / 重出时 HEAD = 无。

## 五、判据自证（失败态，`g3b_selftest_failpath_w81.txt`）

注入「挂载正则改永不匹配」⇒ `--selftest` 必须报红：

| 项 | 实测 |
|---|---|
| 失败态 | `SELF_FAULT STATE9d: P2-2 mount probe not seen` + 连带 `STATE9e/9f` |
| 汇总 | `SELFTEST_FAILS=5` / `SELFTEST RESULT: RED` / `EXIT_RC=1` |
| 还原 | 脚本 sha256 `e7b91b77…` 逐字节一致；还原后默认全扫 rc=0 |

**如实登记**：失败态输出的 `ROUTE1_HITS=1` 系注入字面在脚本内被 tracked 路扫到的自命中（注入法固有副作用），已按脱敏规则替换为说明句；不影响 `SELFTEST_FAILS` / `EXIT_RC` 判定。

## 六、真机（免费多模型池，端点以 A–D 代称）

| 步 | 结果 |
|---|---|
| DET-1 / DET-2 | 双编同 sha `d280932b…` / 68,542,138 B；装机包从 `pm path` 拉回同 sha |
| 模型 1（端点 A） | `W81ECHO1` 逐字；1.8k in / 93 out |
| 模型 2（端点 B） | `W81ECHO2` 逐字；1.9k in / 56 out |
| 模型 3（端点 C） | 两轮均回 `This is the final answer`（6 out）**未达**，如实登记（与 W76/W78/W80 同型，属模型侧行为） |
| 模型 4（端点 D，1M 档） | `W81ECHO4` 逐字；4.6k in / 208 out（W80 该端点首轮未达，本波首轮即达） |
| 停止收敛 | 生成第 6 秒点停止 ⇒ UI 2s 回「发送」+ journal `cancelled=true`（activeMs=5158）+ 设备日志 `run cancelled` |
| 对照 | 另一长回答自然完成 `activeMs=38651 cancelled=false` ⇒ 「cancelled=true」非恒真 |
| journal | 104→118 行，+14 = 7 对，0 孤儿 |
| 截图 | 应用栏 y=125..330 全宽打码；带内单色（标注文字除外）；带外 **4022 色（颜色数）** —— W81 未做带外逐像素差分，W82 起恢复「带外差分 0」判据（此处仅登记颜色数，不冒充差分值） |

**已知射程**：端点 C 的「逐字回声」依赖题面强度（W76/W78/W80/W81 四次同型），本波两轮均未达、如实登记，不写成缺陷。

## 七、绿纸锚点

`evidence/raw/w81/verify_manifests_w81_final.txt` git blob `c7fa1a07a239ed19e02cbafe7a0e576c0942c33b`、
内容 sha256 `c8d459fa7ff9e2ba6c090777189706f3412b1fbfa96f807c1959d1a83f6b5ae7` / **1839 B（LF blob 口径；工作树 CRLF 1864 B 不是锚点）**；
summary `manifests=23 rows=370 ok=369 bad=0 selfref=1 faults=0 rc=0`；纸内 `head = 0671896a2832c9919ea6a7668a7692714bac214d`（`8268735` 脱敏重出后 head 随取证时 HEAD 变化；首版为 `652b860…`）。
双命令：blob id = `git hash-object <file>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`（LF 归一）。

> **W82 订正登记**：本节首版登记值 `7d050645…` / 1864 B（标「LF blob 口径」）/ `head = 652b860…` 为「CRLF 工作树字节 + 首版 head」混抄。实测：`git cat-file blob c7fa1a07… | wc -c` = 1839、`| sha256sum` = `c8d459fa…`、`head -1` = `0671896…`；`sed 's/$/\r/' <file> | wc -c` = 1864 / `sha256sum` = `7d050645…`。证据字节未动。

## 八、CI（公开 API 四字段）

交付判据 = **Build `46895615145` success / Secret scan `46895615130` success**，head_sha=`82687359494b3d13638d627a12ab5cb6fa60ecc7`（push `1b64169..8268735`，事件 push）。
Build 五个 job 全 success（Assemble Debug / Unit tests / Arch guard **28 条判据（27 OK + 1 VACUOUS；job 名历史标签为 26 条）** + mutation selftest / Lint baseline / Secret scan），
逐步含 `Verify evidence manifests` 与 `Reconcile EXPECTED_TESTS`；curl 直连 + cache-busting 实取。
首次推送用首个 PAT 失败（401 / Invalid username or token），换第二枚后成功；仓内不存 token。

## 九、W81 自身 head 身份表（W82 补登）

> W81 的证据跑在 **4 套不同的 HEAD** 上；只写「head = X」会让读者把「取证时 HEAD」当成「被取证的内容」。逐件对照如下（R2 P2-3/P2-4 要求）。

| HEAD | 时点 | 身份 | 树状态 | 覆盖证据件 |
|---|---|---|---|---|
| `1b64169` | 12-02 09:32Z 前 | W80 制品清单 tip（W81 开工基线） | **dirty=yes**（修复未提交） | `g0_secret_gate_w81_precommit.txt`、`g3_secret_gate_selftest_w81.txt`、`g3b_selftest_failpath_w81.txt`、`device_probe_w81.txt` / `device_log_tail_w81.txt` / `journal_tail_w81.txt`（真机） |
| `652b860` | 13:23Z | **W81 唯一代码批** | 代码已提交、证据未提交（evidence-dirty） | `g0_secret_gate_w81.txt`、`g2_arch_guard_w81.txt`、`g3_arch_guard_selftest_w81.txt`、`g4_fulltest_w81.txt`、绿纸首版 |
| `0671896` | 13:36Z | 证据批 | 证据已提交、脱敏未做 | 绿纸**重出**（脱敏后 head 随证据批变化；`head = 0671896…`） |
| `8268735` | 13:48Z | 脱敏/验收/交接回填批 | clean | 交付锚：CI 双 run 的 `head_sha`（Build `46895615145` / Secret `46895615130`） |
| `1720a7e` | 13:55Z | CI 四字段回填批（纯 docs） | clean | 无证据件；按 W29 只声明存在、不累计（`46896890052`） |

**三限定**：①「取证时 HEAD」= 门禁/真机跑的那一刻的 HEAD（含 dirty 树）；②「交付锚」= CI 双 run 的 head_sha（`8268735`）；③「重出时 HEAD」= 绿纸重出时的 HEAD（`0671896`）。三者不可互相替代。
