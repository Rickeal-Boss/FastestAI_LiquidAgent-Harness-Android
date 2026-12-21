# W117 外审呈递 — index（唯一入口）

> 本件是本批（W117 判据精度与对账覆盖收口波）交外部审查的**唯一入口**，入库并锁于 `MANIFEST_w117.txt`（自身哈希由 MANIFEST 行承载）。
> 批粒度（用户新方式字面）：八份 W116 回执一次聚合 = 一套证据链 + 一个台账段（W117 段，段 92）+ 一次外审；期间无逐波外审。
> **推送形态如实**：两阶段推送（主批 + 收尾批）。用户 `new.md` 字面「仍是单笔 push 最干净」——本波延续两阶段（代码身份 `commit =` 行与 run 登记不能在单笔内自指；偏离已连续三波登记，**呈请用户字面追认**，见 ③）。
> 隐私边界：本件与全部证据件不含 会话历史 / 凭据 / 账号字段 / 端点标识（型号名、URL、provider 名）/ 设备型号与序列号 / 本机路径 / 整段 logcat / 截图 /「建议下一链做什么」。

## ① 基线

base = fda365dc3c97c22357c2d1a26c82a0a0adf6f691
code_tree = bb5f7772766e127edce8f6d0db4bce5c53980a7b
final_evidence_tree = pending
prev_final_evidence_tree = fda365dc3c97c22357c2d1a26c82a0a0adf6f691

> 三术语（BASE / 代码树 / 最终证据树，「交付锚」已退役）：**BASE** = 本批基线 = 上一批的最终证据树（上表 `base`）；**代码树** = 本批主批 commit（`code_tree`，收尾批回填）；**最终证据树** = 本批收尾批 commit（`final_evidence_tree`）。
> 链式承接：提交不能包含自己的 sha（自指悖论）⇒ `final_evidence_tree` 恒为 `pending`，由**下一批** index 的 `prev_final_evidence_tree` 钉成具体 sha；本件 `prev_final_evidence_tree` = W116 终态 `fda365dc3c97c22357c2d1a26c82a0a0adf6f691`，且该值必须在 `docs/w105-dispatch.md` §五 登记表 head 列**全 40 位**命中（判据 ⑪′，登记表已全量 40 位化；git 可用时另有对象库锚 ⑪″）。

| 项 | 值 |
|---|---|
| 上次呈递 ID | W116（`evidence/raw/w116/index.md`，五段形态；基线 `2d686cc005af47a6f937ade1015f51f875104d04`） |
| 本批基线 commit | `fda365dc3c97c22357c2d1a26c82a0a0adf6f691`（W116 收尾批**最终证据树**，Build `48808806958` + Secret `48808806931` 双 success，2026-12-11T15:01:38Z；本波首笔已补登 w105 §五，40 位 hex） |
| 代码树 | `bb5f7772766e127edce8f6d0db4bce5c53980a7b`（主批交付树，收尾批回填）；主批各证据纸 `head = fda365d` + `wave = w117` 两行身份，`commit` 已回填同值 |
| 来源数 | 8（EXT-A…EXT-H，八份 W116 回执全读） |
| 档位 / 水位 | E-POOL：原始 82 条 → 去重 16 键（S1=3 / S2=5 / S3=8；来源 8/8）⇒ S1≥2 ⇒ **全幅执行批** |
| policy 版本 | v1（载体 = 本件 ③ + `docs/w117-dispatch.md` §E-POOL）；独立 policy.yaml 格式仍待用户字面，AWAITING |

## ② 增量

**代码 diff 摘要**：src/main Kotlin 净增 **40 行**（+44/−4，git diff --numstat）——冷启窗口修复（`ActiveSessionRegistry` 就绪门 + `AppContainer.toolRegistryWhenReady` + `ConversationOps.bootstrap` finally 开闸 + 工具页 suspend provider + `AppNavHost` 换线）；测试 +45 行（`ActiveSessionRegistryTest` 2 用例）⇒ `@Test` **1114**（= `EXPECTED_TESTS '1114'`）。src/main 行位 **43654/46000（余 2346）**。判据 / 治理面：`verify-manifests.py`（判据 ⑥层：⑪′ 全 40 位全串比对 + ⑪″ git 对象库锚 + ⑩′ at 内容锚 + `--expect-wave`）、`number-reconcile.py`（strict-source + 多组元组 + 覆盖锚 + `--selftest` 仓内负控）、`arch-guard.sh`（G10_EXCEPTION_CAPS）、`arch-guard-selftest.sh`（独立控制树 g10-exc）、`build.yml`（CURRENT_WAVE / RECONCILE_* 常量 + 接线 + EXPECTED_TESTS 1114）、口径订正 3 件 + 台账 W116 段订正 + W107 段出处注。

**逐条收口表**（含「外审复核位」；完整 16 键见 `docs/w117-dispatch.md` §E-POOL）：

| 意见ID | 来源方 | 收口 | 外审复核位 |
|---|---|---|---|
| E-117-01 | EXT-A/EXT-B/EXT-C/EXT-D（4 源） | ⑪′ 登记表全量 40 位 hex + 全串比对；⑪″ git 对象库锚（cat-file + HEAD 祖先）；「改一位必红」由单测兑现（末位变异 + 7 位前缀负控） | `w105 §五` + `scripts/verify-manifests.py` + g8 |
| E-117-02 | EXT-A/EXT-B/EXT-C/EXT-D（4 源） | 台账 `scanned=PENDING` → 1928；台账以 W117 段专属句式入 spec targets（窄 pattern 不击中历史波值） | 台账 W116 段 + `numbers.json` + g10 |
| E-117-03 | EXT-A/EXT-B/EXT-C/EXT-D/EXT-E（5 源） | 派单卡 6→5 指标；w117 spec 增 `verify` 为第 6 键（交付件首次携带 verify 数字）；`func_cum`/`selftest_pass` 升级完整元组（分子/分母/百分比，只改百分比必红） | `w116-dispatch:92` + `numbers.json` + g10 |
| E-117-04 | EXT-A/EXT-E（2 源） | `--expect-checks`/`--expect-targets` 覆盖锚（CI 常量对账，漏登 target ⇒ rc=2）；strict-source 默认开（同值重复正控 + 异值必红负控） | `build.yml` + `number-reconcile.py` + g10 |
| E-117-05 | EXT-A/EXT-B（2 源） | `CURRENT_WAVE: '117'` + `--expect-wave`（CI 显式波号，M13 堵口）；number-reconcile 弃 `latest` | `build.yml` + g8 |
| E-117-06 | EXT-E（其唯一 P1）/ EXT-C | ⑩′ 内容锚：纸 `at` ≥ BASE 提交时间（git 可用即判；M10′ 旧纸改标签必红）；CI 执行来源认证（EXT-E 结案条件）登记 ⓒ 待字面 | `verify-manifests.py` + g8 |
| E-117-07 | EXT-C/EXT-D（2 源） | 三张 w116 纸 `at` 不自洽 ⇒ 锁件勘误登记（本卡 §十）；本波纸 `at` 随修订更新 | 派单卡 §十 |
| E-117-08 | EXT-A/EXT-B/EXT-C/EXT-D（4 源） | 第四层→第五层（4 处）、8→9 条勘误、g0–g9→g0–g10、S1 分布 2/2/2、head+tree→head+commit、交付锚标题 | `w116-dispatch` / `w116-acceptance` / `handoff-20261211-wave116` / 台账 W116 段 |
| E-117-09 | EXT-B | `number-reconcile.py --selftest`：仓内可复现六形态正/负控（同值重复 / 异值 / 比例篡改 / 漏登 / 覆盖锚），外审可按纸复跑 | `g10_number_reconcile_w117.txt` |
| E-117-10 | EXT-F | `G10_EXCEPTION_CAPS`（LiquidBottomTabs.kt = 1012）+ 独立控制树 selftest（追加即红）+ 拆分承诺入台账 W117 段 ⓒ（触发条件 / 出口判据 / 复核时点）+ `core-chat-history` 出处注 | `arch-guard.sh` + `arch-guard-selftest.sh` + 台账 |
| E-117-11 | EXT-H | 冷启窗口 Kotlin 修复（`ActiveSessionRegistry` 门闩 + suspend provider）；JVM 判别性 2 用例 + 真机回归（冷启 / rotate / 分支后工具页 14 工具、无挂起） | g5 + g3 |
| E-117-12 | EXT-B/EXT-A | **不代裁**：两阶段推送偏离追认 + ≥70% 累计口径（30.2% ⚠️）呈请字面（见 ③） | — |
| E-117-13 | EXT-F | number-reconcile docstring 补状态列计数口径注 | `scripts/number-reconcile.py` |
| E-117-14 | EXT-G | w113 旧格式纸判红属预期 ⇒ 锁件勘误登记（不回改） | 派单卡 §十 |
| E-117-15 | EXT-A/EXT-C | w116 证据纸细节（g4 URL / g7 分解 / g8 变异描述 / at 三处）⇒ 锁件勘误登记（不回改） | 派单卡 §十 |
| E-117-16 | EXT-C | W117 首笔 bootstrap 四件（index / MANIFEST / numbers.json / g6 纸）本波批0 执行 | 本件 + `evidence/raw/w117/` |

**上批回执处置结果**：W116 八份回执 → 本表 16 键全处置（✅ 14；ⓒ 1（E-117-06 执行认证）；呈字面 1（E-117-12）；CONFLICT 1 处主理席裁决留痕）；无遗留 P1 代码缺陷。

**勘误登记**（w116 锁件不重出，9 条一行）：① `verify_manifests_w116_final.txt` at 晚于所在提交 5 分钟；② `g0_ci_runs_w116.txt` at 早于附表 run 13 分钟；③ `g8_selftest_paper_w116.txt` at 早于收尾批改动 11 分钟；④ `g4_build_w116.txt` 公网 URL 被脱敏吞；⑤ `g7_secretgate_w116.txt` scanned 分解 21≠20（实为 2/3/15）；⑥ `g8` M10 变异描述与实跑细节不一致；⑦ `w116/index.md` ② 勘误列 ①–⑧ 漏第 ⑨ 条；⑧ `w116/index.md` ① 表格代码树行回填后仍为占位描述；⑨ `w113/g6_selftest_w113.txt` 旧格式纸 ⑩ 判红属预期。

## ③ 已裁决常量（policy v1 命中日志）

| 常量 | 值 | 裁决来源 | 本波命中日志 | 复审日 |
|---|---|---|---|---|
| TOTAL_LINE_CAP | **46000**（绝对硬顶；第 3 次也是最后一次总量扩容；不结转；触顶只拆不拓） | 用户 W114「解冻.txt」（转述锚见 `docs/notes/w115-user-literal-digest.md`） | arch-guard G10 43654/46000 余 2346（本波 src/main 净增 40）；LINE_CAPS/caps 锚 294e1578 未动 | 下批呈递时 |
| MCP 端到端 | ⛔vacuous（明示不测） | 用户 W117 字面（延续） | 未测；无 MCP 判据行使 | 下批呈递时 |
| UI 大改 | ⛔（A–E 门禁未核销；行位覆盖 ≠ 放行） | 用户 W108 方向 + W114 解冻字面 | 本波无 UI 大改（冷启修复为缺陷收口） | A–E 全 ✅ 且用户给具名波号时 |
| 判据基线 | arch-guard 27/1/0/0；fulltest = EXPECTED_TESTS 同笔（1114）；selftest 52/52 PASS；w55 rc=0；w46 三路 0 | 既有机器判据 | 全部实跑（见 ④ 数字摘要表） | 每波 |
| 判据谱系 | 第六层：⑪′ 全 40 位 + ⑪″ git 对象库锚 + ⑩′ at 内容锚 + 波号钉死 | 外审四源 P1（E-117-01/05/06） | g8 全链零 FAULT + 末位变异 / 7 位前缀 / 伪造 sha / 旧纸 at 四负控必红 | 下批呈递时 |
| 本波新增待字面 | **2 项**：① ≥70% 功能占比累计核算周期 / 截止波 / 未达标补救 / 累计 30.2% 是否违约（连续四波呈请）；② 两阶段推送偏离 `new.md`「单笔 push 最干净」的追认（连续三波偏离，外审 EXT-B P2-2） | 用户解冻.txt 字面 + 外审多源 | 派单卡 §〇 #7/#8 + g9 纸 | 用户给字面时 |

## ④ 证据与制品

**数字摘要表**（单源渲染——每格数字唯一来源 = 对应证据件；自 W116 起由 `scripts/number-reconcile.py` 逐格机器比对）：

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；43654/46000（余 2346）；caps锚=294e1578 | `g1_archguard_w117.txt` |
| fulltest | **1114/0/0/0**（tests=1114 failures=0 errors=0 skipped=0） | `g3_fulltest_w117.txt` |
| selftest | 52/52 PASS（独占；CASES 48 + 控制 4，另含 g10-exc / cap4 独立控制树） | `g6_selftest_w117.txt` |
| 编译 | BUILD SUCCESSFUL；APK 70111220 B；sha256 `54d33e22b4f1f8abbbb1508320e82416fab1ad8136db4454188b9fba2911353b` | `g4_build_w117.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1946） | `g2` / `g7` |
| 真机 | 冷启 / rotate / 分支后工具页 14 工具；run journal 成对；tmp 0；装机 sha256 逐字节比对；deviceLogTail 2 行脱敏 | `g5_device_w117.txt` |
| selftest-paper | W117 纸零 FAULT（⑨⑩⑪⑫ + ⑥层判据在链） | `g8_selftest_paper_w117.txt` |
| 数字对账 | 6 指标 0 mismatch；`--selftest` 六形态全 PASS | `g10_number_reconcile_w117.txt` |
| 功能占比 | 本波 13/40 = 32.5%（功能 13 / 注释 21 / 空行 6）；累计 **48/159 = 30.2%** ⚠️ | `g9_funcshare_w117.txt` |
| verify | verify rows=747（rc=0，manifests 59 份） | `verify_manifests_w117_final.txt` |
| 契约㉒ | W116 收尾批双 run 补登 2 行（40hex）；W117 主批双 run 收尾批同波补录 2 行；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w117.txt` |

**证据 ↔ 代码状态映射**：所有证据纸 `head = fda365d`（BASE，判据锚）+ `wave = w117`；`commit` 由收尾批回填为主批 sha（代码树）。`final_evidence_tree = pending` 属设计（自指悖论），由下一批 `prev_final_evidence_tree` 承接。

**分级索引**：
- 必读：本件 → `docs/w117-dispatch.md`（§E-POOL + §〇 八件表）→ `docs/analysis/w117-acceptance.md`（四态判定）→ `docs/handoff-20261211-wave117.md`（交接）。
- 按条：`evidence/raw/w117/g0–g10` + 绿纸。
- 归档：`docs/06-deferred-ledger.md` W117 段；W105–W116 历史锁件。

**MANIFEST + verify 终态**：`MANIFEST_w117.txt`（g0–g10 + index + numbers.json；自身与绿纸按既有口径排除）；verify 终态见 `verify_manifests_w117_final.txt`。
**allowlist 声明**：w46 三路 0（本机路径 / 设备标识 / PAT / 端点名）；假密钥在 `.gitleaks.toml` 精确放行（既有）。
**边界声明**：批次 = W117 单批（八份回执合并）；回执截止 = 外审团队返回本批回执时（下一批 E-POOL 输入）；AWAITING = ① 独立 policy.yaml 格式（待用户字面）② ~~`code_tree` 回填~~ 已回填（收尾批：`CODE_TREE_SHA`）③ ≥70% 累计口径字面 ④ 两阶段推送追认字面 ⑤ ⑩ 执行来源认证（CI selftest attestation，ⓒ）。

## ⑤ 外审意见回执（按行填写；可写「本批无意见」）

> 请外部审查团队按行填写；S1/S2/S3 = 严重度；「要求方向裁决」= 否 / 是（写明）。回执返回后由下一批 E-POOL 去重聚合（模块 × 失效模式 × 影响面，保留来源署名，CONFLICT 标注，主理席裁决）。

| 意见ID | 来源方ID | 基线文档ID | 指向证据 | 严重度 | 期望验证 | 反证条件 | 要求方向裁决 | 外审复核 |
|---|---|---|---|---|---|---|---|---|
| E-___-__-__ | EXT-_ | W117-A | 文件:行 / run URL | S1/S2/S3 | 用例ID / 产物哈希 | 出现 ____ 时失效 | 否 / 是(写明) | 同意 / 不同意+反证 |