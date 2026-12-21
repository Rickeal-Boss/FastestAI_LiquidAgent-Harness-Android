# W114 外审呈递 — index（唯一入口）

> 本件是本批（W114 成批功能波）交外部审查的**唯一入口**，入库并锁于 `MANIFEST_w114.txt`（自身哈希由 MANIFEST 行承载）。
> 批粒度（用户 new.md 字面）：五波功能面一次派单 = 一套证据链 + 一个台账段（W114 段，段 89）+ 一次外审；期间无逐波外审；批内单笔 push（主批 + 收尾批结构见 §④边界声明）。
> 隐私边界：本件与全部证据件不含 会话历史 / 凭据 / 账号字段 / 端点标识（型号名、URL、provider 名）/ 设备型号与序列号 / 本机路径 / 整段 logcat / 截图 / 「建议下一链做什么」。

## ① 基线

| 项 | 值 |
|---|---|
| 上次呈递 ID | W113（`W113_外审制品清单.md`，旧形态；基线 `25b0ba0b72a8c39e5fc6d05bba3b355b4e47aa92`） |
| 本批基线 commit | `25b0ba0b72a8c39e5fc6d05bba3b355b4e47aa92`（W113 tip，Build `48603194239` + Secret `48603193594` 双 success，2026-12-10T17:22:19Z） |
| 主批树 | `commit = f2b7b1a0bd07f9f51be0b5038e89ed43af0679bd`（W114 主批，收尾批回填；主批证据纸 `head = 25b0ba0b` + `tree = f4d96b8b` 工作树绑定） |
| 来源数 | 3（EXT-A / EXT-B / EXT-C，三份 W113 回执全读） |
| 档位 / 水位 | E-POOL：S1=2 键 / S2=7 键 / S3=5 键（去重后）⇒ S1≥2 ⇒ **全幅执行批** |
| policy 版本 | v1（本批首用；载体 = 本件 ③ + `docs/w114-dispatch.md` §E-POOL；独立 policy.yaml 待用户字面定格式，AWAITING） |

## ② 增量

**代码 diff 摘要**：22 文件 src/main 净 +106 行（43495 → 43601 / 46000 硬顶）；`@Test` +18（1093 → 1111，= `EXPECTED_TESTS '1111'` 同笔）；新增文件 4（`ActiveSessionRegistry.kt` / `ActiveSessionRegistryTest.kt` / `ApprovalWaitStopTest.kt` / `docs/notes/w114-dclass-rule-values.md`）；判据脚本 3 件（`verify-manifests.py` ⑥ 断言 + latest 发现 / `arch-guard-selftest.sh` G10 变异 46000 同笔 / `build.yml` verify step + EXPECTED_TESTS）。

**逐条收口表**（含「外审复核位」与「台账行 ID」；完整 12 键见 `docs/w114-dispatch.md` §E-POOL）：

| 意见ID | 来源方 | 收口 | 外审复核位 | 台账行 ID |
|---|---|---|---|---|
| E-114-B-01 | EXT-A P1 + EXT-C P1-1 | `--selftest-paper-latest` 进 CI（最新波自动发现） | `build.yml` verify step；`g8_selftest_paper_w114.txt` | W114 段 批1 |
| E-114-B-02 | EXT-C P1-2 + EXT-A P2-3 | 证据纸 `commit =` 双行绑定（收尾批） | 本批各证据纸抬头 + 收尾批提交 | W114 段 批1 |
| E-114-B-05 | EXT-C P2-1 | check ⑥ PASS 出处断言（M3 堵口） | `verify-manifests.py` + 单测 `test_forged_extra_pass_is_fault` | W114 段 批1 |
| E-114-B-03/04/06/07 | EXT-A/EXT-C P2 | W112 四处指路 / w111-acceptance 3 处 ⚠️ / 契约㉒ 补登 / g8 旧数勘误 | 四处注记 + w105 §五 + 本件 §④勘误 | W114 段 批1 |
| E-114-B-08 | EXT-A P2-4 | **CONFLICT → 裁决**：以用户 new.md 最新字面为准（C 区五条绝对串行不放宽；「甚至并发」按收窄版执行留痕） | `docs/w114-dispatch.md` §E-POOL 该行 | W114 段 波次定性 |
| E-114-B-09/10 | EXT-C P3 | g1 措辞精确化 / 单测层级标注（20/80）/ cases 脆弱点消除 | 本批 g1/g8 纸 + `verify-manifests.py` | W114 段 批1 |
| E-114-B-11 | EXT-B 建议1-6 | 隐私/A5/销账呈字面不代裁；注入面排他升级挂账；core-agent-loop 红区维持（3046/3100）；销账权守住 | 派单卡 §〇 八件表 | W114 段 未行使 |

**上批回执处置结果**：W113 三份回执 → 本表 12 键全处置（✅ 9 / ⚠️ 2 / 呈字面 1）；无遗留 P1。

**勘误登记**（3 条，一行）：① g8_w113 纸「54/690 同前」实为 55/699（锁件不改）；② w113-dispatch:44「本波 1857」为 W112 值（W113 实纸 1871）；③ g6_w113 纸 G10 cap 三条 PASS 行为 W112 时点描述，按 W114 新 CASES 判 ⑤⑥ FAULT 属预期（判据随主值演进，锁件不重出）。

## ③ 已裁决常量（policy v1 命中日志）

| 常量 | 值 | 裁决来源 | 本波命中日志 | 复审日 |
|---|---|---|---|---|
| TOTAL_LINE_CAP | **46000**（绝对硬顶；第 3 次也是最后一次总量扩容；不结转；触顶只拆不拓） | 用户 W114「解冻.txt」 | arch-guard G10 43601/46000；三载体终态句式；4 个 G10 变异函数；g6 纸同笔 | 下批呈递时 |
| MCP 端到端 | ⛔vacuous（明示不测） | 用户 W114 字面（延续） | 未测；无 MCP 判据行使 | 下批呈递时 |
| UI 大改 | ⛔（A–E 门禁未核销；行位覆盖 ≠ 放行） | 用户 W108 方向 + W114 解冻字面 | 本批 B/D 为功能面非 UI 大改；门禁核销表未动 | A–E 全 ✅ 且用户给具名波号时 |
| 判据基线 | arch-guard 27/1/0/0；fulltest = EXPECTED_TESTS 同笔；selftest 52/52；w55 23/14/11；w46 三路 0 | 既有机器判据 | 全部实跑（见 ④ 数字摘要表） | 每波 |
| 本波新增待字面 | **0 项** | — | 存量待字面清单见派单卡 §〇 八件表（A5 / CPM / 会话列表 UI / 隐私 / 锁件追认 / tip 三选项终局 / 销账三件套） | 下批呈递时 |

## ④ 证据与制品

**数字摘要表**（单源渲染——每格数字唯一来源 = 对应证据件，本表只转录不复算）：

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；43601/46000（余 2399）；caps锚=294e1578 | `g1_archguard_w114.txt` |
| fulltest | tests=1111 failures=0 errors=0 skipped=0 | `g3_fulltest_w114.txt` |
| selftest | 52/52 PASS（独占） | `g6_selftest_w114.txt` |
| 编译 | BUILD SUCCESSFUL；APK = **70111164** 字节 | `g4_build_w114.txt` |
| w55 / w46 | 23/14/11 rc=0 / 三路 0（scanned=**1891**） | `g2` / `g7` |
| 真机 | journal **452→456**（2 对 0 孤儿）；tmp 0；B7 ⚠️ 端点方差；deviceLogTail 2 行脱敏 | `g5_device_w114.txt` |
| selftest-paper | W114 纸自洽 OK（cases=48 + ⑥）；W113 旧纸按新 CASES 判 6 FAULT（预期，勘误 #3） | `g8_selftest_paper_w114.txt` |
| 功能占比 | 严格 32/106 = **30%** ⚠️；机制归属 106/106 | `g9_funcshare_w114.txt` |
| verify | manifests=**56** rows=**710** ok=709 bad=0 faults=0 **rc=0** | `verify_manifests_w114_final.txt` |
| 契约㉒ | W113 tip 双 run 补登；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w114.txt` |

**证据 ↔ 代码状态映射**：`head = 25b0ba0b`（BASE，判据锚）+ `tree = <write-tree>`（工作树，取证时点）+ `commit = <主批 sha>`（收尾批回填，交付树 API 200）——三行各判什么：head 判「判据基于哪个已提交基线」，tree 判「取证时工作树身份」，commit 判「外审可复算的交付树」。

**分级索引**：
- 必读：本件 → `docs/w114-dispatch.md`（§E-POOL + §〇 八件表）→ `docs/analysis/w114-acceptance.md`（四态判定）→ `docs/handoff-20261211-wave114.md`（交接）。
- 按条：`evidence/raw/w114/g0–g9` + 绿纸；代码 diff 按主批 commit 取树。
- 归档：`docs/06-deferred-ledger.md` W114 段；`docs/notes/w114-dclass-rule-values.md`；W105–W113 历史锁件。

**MANIFEST + verify 终态**：`MANIFEST_w114.txt` 11 行（g0–g9 + index；自身与绿纸按 W84 口径排除）；verify 终态 **56 manifests / 710 rows / ok=709 / faults=0 / rc=0**（绿纸生成后再跑一次确认终态一致）。
**allowlist 声明**：w46 三路 0（本机路径 / 设备标识 / PAT / 端点名）；假密钥在 `.gitleaks.toml` 精确放行（既有）。
**边界声明**：批次 = W114 单批（五波功能面合并）；回执截止 = 外审团队返回本批回执时（下一批 E-POOL 输入）；AWAITING = ① 独立 policy.yaml 格式（待用户字面）② ~~主批 sha 回填（收尾批）~~ 已回填（f2b7b1a0bd07）③ 本批收尾批 tip 双 run 登记（W115 首笔）。

## ⑤ 外审意见回执（按行填写；可写「本批无意见」）

> 请外部审查团队按行填写；S1/S2/S3 = 严重度；「要求方向裁决」= 否 / 是（写明）。回执返回后由下一批 E-POOL 去重聚合（模块 × 失效模式 × 影响面，保留来源署名，CONFLICT 标注，主理席裁决）。

| 意见ID | 来源方ID | 基线文档ID | 指向证据 | 严重度 | 期望验证 | 反证条件 | 要求方向裁决 | 外审复核 |
|---|---|---|---|---|---|---|---|---|
| E-114-B-01 | EXT-A + EXT-C | W114-A | build.yml verify step / g8 纸 | S1（已收口） | CI 对最新波 g6 跑判据 | 出现「纸缺陷入链而 CI 全绿」时失效 | 否 | 待外审 |
| （空行模板） | | W114-A | 文件:行 / run URL | S1/S2/S3 | 用例ID / 产物哈希 | 出现 ____ 时失效 | 否 / 是(写明) | 同意 / 不同意+反证 |
