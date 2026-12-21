# W116 外审呈递 — index（唯一入口）

> 本件是本批（W116 成批口径与判据收口波）交外部审查的**唯一入口**，入库并锁于 `MANIFEST_w116.txt`（自身哈希由 MANIFEST 行承载）。
> 批粒度（用户新方式字面）：五份 W115 回执一次聚合 = 一套证据链 + 一个台账段（W116 段，段 91）+ 一次外审；期间无逐波外审。
> **推送形态如实**：两阶段推送（主批 + 收尾批）。用户 `new.md` 字面「仍是单笔 push 最干净」——本波偏离该偏好的原因：代码身份（`commit =` 行）与 run 登记不能在单笔提交内自指；偏离已登记，不代裁用户偏好。
> 隐私边界：本件与全部证据件不含 会话历史 / 凭据 / 账号字段 / 端点标识（型号名、URL、provider 名）/ 设备型号与序列号 / 本机路径 / 整段 logcat / 截图 /「建议下一链做什么」。

## ① 基线

base = 2d686cc005af47a6f937ade1015f51f875104d04
code_tree = 19bf7b04a54fd374035b61ba15a12eea6222ab38
final_evidence_tree = pending
prev_final_evidence_tree = 2d686cc005af47a6f937ade1015f51f875104d04

> 三术语（「交付锚」一词自本波从新文档退役，外审实测一词四义）：
> **BASE** = 本批基线 = 上一批的最终证据树（上表 `base`）；**代码树** = 本批主批 commit（`code_tree`，收尾批回填）；**最终证据树** = 本批收尾批 commit（`final_evidence_tree`）。
> 链式承接：提交不能包含自己的 sha（自指悖论）⇒ `final_evidence_tree` 恒为 `pending`，由**下一批** index 的 `prev_final_evidence_tree` 钉成具体 sha；本件 `prev_final_evidence_tree` = W115 终态 `2d686cc005af47a6f937ade1015f51f875104d04`，且该值必须在 `docs/w105-dispatch.md` §五 登记表 head 列命中（判据 ⑪，外部真值 = 公开 API 实取的 run head_sha）。

| 项 | 值 |
|---|---|
| 上次呈递 ID | W115（`evidence/raw/w115/index.md`，五段形态；基线 `09212c54202e0c2efd9216032d9fa348521d76a3`） |
| 本批基线 commit | `2d686cc005af47a6f937ade1015f51f875104d04`（W115 收尾批**最终证据树**，Build `48791357815` + Secret `48791357728` 双 success，2026-12-11T13:22:21Z；本波首笔已补登 w105 §五） |
| 代码树 | 收尾批回填（主批 sha）；主批各证据纸 `head = 2d686cc` + `wave = w116` 两行身份，`commit` 由收尾批回填 |
| 来源数 | 5（EXT-A / EXT-B / EXT-C / EXT-D / EXT-E，五份 W115 回执全读） |
| 档位 / 水位 | E-POOL：原始 18 键 → 去重 12 键（S1=6 / S2=4 / S3=2；来源 5/5）⇒ S1≥2 ⇒ **全幅执行批** |
| policy 版本 | v1（载体 = 本件 ③ + `docs/w116-dispatch.md` §E-POOL）；独立 policy.yaml 格式仍待用户字面，AWAITING |

## ② 增量

**代码 diff 摘要**：**零 Kotlin 改动**（`git status --short` 中 `.kt` 命中 = 0）⇒ src/main 行位 **43614/46000（余 2386）** 与 W115 终态逐字相同；`@Test` **1112** 不变（= `EXPECTED_TESTS '1112'`）。改动面全在**判据 / CI / 治理**：`scripts/verify-manifests.py`（判据 ⑨⑩⑪⑫）、`scripts/number-reconcile.py`（新建）、两份 Python 单测（23 → 43）、`.github/workflows/build.yml`（数字对账接线 + 注释）、口径订正 6 件 + 台账 W116 段。

**逐条收口表**（含「外审复核位」；完整 12 键见 `docs/w116-dispatch.md` §E-POOL）：

| 意见ID | 来源方 | 收口 | 外审复核位 |
|---|---|---|---|
| E-116-01 | EXT-A/EXT-B/EXT-C/EXT-D（4 源） | 契约㉒ W115 收尾批双 run 首笔补登 | w105/w111 §五 + `g0_ci_runs_w116.txt` |
| E-116-02 | 5 源 | `scanned` 三值统一为 1908（W115 权威面）+ 本波实值见 g7 | `g7_secretgate_w116.txt` + 本件 ④ |
| E-116-03 | 4 源 | 功能占比 40% → 23%；净 +5 → +13；W114 交接 31% → 30% | `g9_funcshare_w116.txt` |
| E-116-04 | 3 源 | 最终证据树改链式承接（BASE / 代码树 / 最终证据树三术语） | 本件 ① + 判据 ⑪ |
| E-116-05 | EXT-D P1（CONDITIONAL BLOCK 主因） | 判据 ⑩ 纸↔树绑定（wave 自指 + base + code_tree） | `scripts/verify-manifests.py` + `g8` |
| E-116-06 | EXT-B §八 | 数字对账机器化 + CI 末位接线（零新增 job） | `scripts/number-reconcile.py` + `g10` |
| E-116-07 | EXT-C P2-2 | 判据 ⑨ CASES 独立锚（48 / 52 两常量） | `test_synced_cases_deletion_is_fault_by_anchor` |
| E-116-08 | EXT-C P2-3 | 判据 ⑫ latest↔MANIFEST 对齐 | `test_latest_requires_manifest_in_selected_wave` |
| E-116-09 | EXT-B P2-1 | 本波 g0 按 W109 流程（假 id 在仓外临时副本） | `g0_ci_runs_w116.txt` |
| E-116-10 | EXT-D §6 | 本波 g0–g9 全带 `wave` + `head` + `dirty` | 各纸抬头 |
| E-116-11 | 3 源 | B8 射程订正 + 真机区分度正控 + APK sha256 | `g5` / `g4` / `w115-acceptance` #2 |
| E-116-12 | EXT-A P3 + EXT-D §7·8 | 锁件内 8 条历史偏差登记（字节零改） | 派单卡 §八 |

**上批回执处置结果**：W115 五份回执 → 本表 12 键全处置（✅ 12；CONFLICT 1 处主理席裁决留痕）；无遗留 P1 代码缺陷。

**勘误登记**（锁件不重出，8 条一行）：① W115 index ④ 的 `scanned` 值为 1910（g7 实纸 1908）；② W115 index ④「批内单笔 push」与两批结构冲突；③ W115 index ① 最终证据树为散文、`2d686cc` 全树 0 命中；④ W115 index AWAITING ② 未核销；⑤ W115 g8 纸并列 `manifests=56 rows=710`（MANIFEST 生成前中间态）；⑥ W115 g0 纸正文含负控假 id（W108 第三次复发）；⑦ W115 g1/g3/verify 纸缺 `dirty`；⑧ W115 g3:7 / g4:19 行尾尾随空格。

## ③ 已裁决常量（policy v1 命中日志）

| 常量 | 值 | 裁决来源 | 本波命中日志 | 复审日 |
|---|---|---|---|---|
| TOTAL_LINE_CAP | **46000**（绝对硬顶；第 3 次也是最后一次总量扩容；不结转；触顶只拆不拓） | 用户 W114「解冻.txt」（转述锚见 `docs/notes/w115-user-literal-digest.md`） | arch-guard G10 43614/46000 余 2386；本波零 Kotlin ⇒ 不变；LINE_CAPS/caps 锚 294e1578 未动 | 下批呈递时 |
| MCP 端到端 | ⛔vacuous（明示不测） | 用户 W115 字面（延续） | 未测；无 MCP 判据行使 | 下批呈递时 |
| UI 大改 | ⛔（A–E 门禁未核销；行位覆盖 ≠ 放行） | 用户 W108 方向 + W114 解冻字面 | 本波无 UI 大改；门禁核销表未动 | A–E 全 ✅ 且用户给具名波号时 |
| 判据基线 | arch-guard 27/1/0/0；fulltest = EXPECTED_TESTS 同笔（1112）；selftest 52/52 PASS；w55 rc=0；w46 三路 0 | 既有机器判据 | 全部实跑（见 ④ 数字摘要表） | 每波 |
| 交付锚术语 | **退役**；改用 BASE / 代码树 / 最终证据树（三术语各管一件事） | 外审 EXT-C P2-4「一词四义」+ EXT-B P1-2 | 本件 ① 四机器字段 + 判据 ⑪ | 下批呈递时 |
| 本波新增待字面 | **1 项**：≥70% 功能占比累计核算周期 / 截止波 / 未达标补救 / 累计 29% 是否违约（四源 S1 共识，不代裁） | 用户解冻.txt 字面 + 外审四源 | 派单卡 §〇 #7 + `g9` 纸 §3 | 用户给字面时 |

## ④ 证据与制品

**数字摘要表**（单源渲染——每格数字唯一来源 = 对应证据件；自本波起由 `scripts/number-reconcile.py` 逐格机器比对，不再只靠人给值）：

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；43614/46000（余 2386）；caps锚=294e1578 | `g1_archguard_w116.txt` |
| fulltest | **1112/0/0/0**（tests=1112 failures=0 errors=0 skipped=0） | `g3_fulltest_w116.txt` |
| selftest | 52/52 PASS（独占） | `g6_selftest_w116.txt` |
| 编译 | BUILD SUCCESSFUL；APK sha256 见纸 | `g4_build_w116.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1928） | `g2` / `g7` |
| 真机 | B8 区分度正控；journal 见纸；tmp 0；deviceLogTail 2 行脱敏 | `g5_device_w116.txt` |
| selftest-paper | W116 纸零 FAULT（⑨⑩⑪⑫ + 目录/MANIFEST 对齐在链） | `g8_selftest_paper_w116.txt` |
| 数字对账 | 5 指标 0 mismatch；W115 拷贝树负控 RED | `g10_number_reconcile_w116.txt` |
| 功能占比 | 本波 0/0（零 Kotlin，不适用）；累计 35/119 = 29% ⚠️ | `g9_funcshare_w116.txt` |
| verify | 见本波绿纸 | `verify_manifests_w116_final.txt` |
| 契约㉒ | W115 收尾批双 run 补登 2 行；W116 主批 `19bf7b0` 双 run `48807559801`（Build 五 job 全 success、首推即绿）/ `48807559852`（Secret）同波补录 2 行；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w116.txt` |

**证据 ↔ 代码状态映射**：所有证据纸 `head = 2d686cc`（BASE，判据锚）+ `wave = w116`；`commit` 由收尾批回填为主批 sha（代码树）。`final_evidence_tree = pending` 属设计（自指悖论），由下一批 `prev_final_evidence_tree` 承接。

**分级索引**：
- 必读：本件 → `docs/w116-dispatch.md`（§E-POOL + §〇 八件表）→ `docs/analysis/w116-acceptance.md`（四态判定）→ `docs/handoff-20261211-wave116.md`（交接）。
- 按条：`evidence/raw/w116/g0–g10` + 绿纸。
- 归档：`docs/06-deferred-ledger.md` W116 段；W105–W115 历史锁件。

**MANIFEST + verify 终态**：`MANIFEST_w116.txt`（g0–g10 + index + numbers.json；自身与绿纸按既有口径排除）；verify 终态见 `verify_manifests_w116_final.txt`。
**allowlist 声明**：w46 三路 0（本机路径 / 设备标识 / PAT / 端点名）；假密钥在 `.gitleaks.toml` 精确放行（既有）。
**边界声明**：批次 = W116 单批（五份回执合并）；回执截止 = 外审团队返回本批回执时（下一批 E-POOL 输入）；AWAITING = ① 独立 policy.yaml 格式（待用户字面）② ~~`code_tree` 回填~~ 已回填（收尾批：`19bf7b04a54fd374035b61ba15a12eea6222ab38`）③ ≥70% 累计口径字面。

## ⑤ 外审意见回执（按行填写；可写「本批无意见」）

> 请外部审查团队按行填写；S1/S2/S3 = 严重度；「要求方向裁决」= 否 / 是（写明）。回执返回后由下一批 E-POOL 去重聚合（模块 × 失效模式 × 影响面，保留来源署名，CONFLICT 标注，主理席裁决）。

| 意见ID | 来源方ID | 基线文档ID | 指向证据 | 严重度 | 期望验证 | 反证条件 | 要求方向裁决 | 外审复核 |
|---|---|---|---|---|---|---|---|---|
| E-___-__-__ | EXT-_ | W116-A | 文件:行 / run URL | S1/S2/S3 | 用例ID / 产物哈希 | 出现 ____ 时失效 | 否 / 是(写明) | 同意 / 不同意+反证 |
