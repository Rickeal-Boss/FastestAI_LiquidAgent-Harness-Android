# W118 外审呈递 — index（唯一入口）

> 本件是本批（W118 判据射程与终态自洽收口波）交外部审查的**唯一入口**，入库并锁于 `MANIFEST_w118.txt`（自身哈希由 MANIFEST 行承载）。
> 批粒度（用户新方式字面）：四份 W117 回执一次聚合 = 一套证据链 + 一个台账段（W118 段，段 93）+ 一次外审；期间无逐波外审。
> **推送形态如实**：两阶段推送（主批 + 收尾批）。用户 `new.md` 字面「仍是单笔 push 最干净」——本波延续两阶段（代码身份 `commit =` 行与 run 登记不能在单笔内自指；偏离已连续四波登记，**呈请用户字面追认**，见 ③）。
> 隐私边界：本件与全部证据件不含 会话历史 / 凭据 / 账号字段 / 端点标识（型号名、URL、provider 名）/ 设备型号与序列号 / 本机路径 / 整段 logcat / 截图 /「建议下一链做什么」。

## ① 基线

base = c645a9a0c009a20caec58082c12264f7db3d37fe
code_tree = 4a657ce3da6ae5a1f3cbd6636a4a81d977938249
final_evidence_tree = pending
prev_final_evidence_tree = c645a9a0c009a20caec58082c12264f7db3d37fe

> 三术语（BASE / 代码树 / 最终证据树，「交付锚」已退役）：**BASE** = 本批基线 = 上一批的最终证据树（上表 `base`）；**代码树** = 本批主批 commit（`code_tree`，收尾批回填）；**最终证据树** = 本批收尾批 commit（`final_evidence_tree`）。
> 链式承接：提交不能包含自己的 sha（自指悖论）⇒ `final_evidence_tree` 恒为 `pending`，由**下一批** index 的 `prev_final_evidence_tree` 钉成具体 sha；本件 `prev_final_evidence_tree` = W117 终态 `c645a9a0c009a20caec58082c12264f7db3d37fe`，且该值必须在 `docs/w105-dispatch.md` §五 登记表 head 列**全 40 位**命中（判据 ⑪′；git 可用时另有对象库锚 ⑪″）。

| 项 | 值 |
|---|---|
| 上次呈递 ID | W117（`evidence/raw/w117/index.md`，五段形态；基线 `fda365dc3c97c22357c2d1a26c82a0a0adf6f691`） |
| 本批基线 commit | `c645a9a0c009a20caec58082c12264f7db3d37fe`（W117 收尾批**最终证据树**，Build `48935124022` + Secret `48935123970` 双 success，2026-12-12T05:14:31Z；本波首笔已补登 w105 §五，40 位 hex） |
| 代码树 | `4a657ce3da6ae5a1f3cbd6636a4a81d977938249`（主批交付树，收尾批回填）；主批各证据纸 `head = c645a9a0` + `wave = w118` 两行身份，`commit` 由收尾批回填同值 |
| 来源数 | 4（EXT-I / EXT-I-2 / EXT-J / EXT-K，四份 W117 回执全读） |
| 档位 / 水位 | E-POOL：原始 29 条 → 去重 9 键（S1=4 / S2=3 / P3=2；来源 4/4）⇒ S1≥2 ⇒ **全幅执行批** |
| policy 版本 | v1（载体 = 本件 ③ + `docs/w118-dispatch.md` §E-POOL）；独立 policy.yaml 格式仍待用户字面，AWAITING |

## ② 增量

**代码 diff 摘要**：src/main Kotlin 净增 **41 行**（+53/−12，git diff --numstat）——冷启沙箱文件页门闩（`AppContainer.activeSandboxRootWhenReady` 同 `toolRegistryWhenReady` 门闩 + `SandboxFilesViewModel` suspend provider + `AppNavHost` 换线）；测试 +45 行（`SandboxFilesViewModel` 门闩契约 2 用例）⇒ `@Test` **1116**（= `EXPECTED_TESTS '1116'`）。src/main 行位 **43695/46000（余 2305）**。判据面：`verify-manifests.py`（⑩″ 纸 at ≥ 纸内最晚 ts + ⑬ 静默控制纸面锚 + expect-wave 钉进 index 锚 + ⑭ 占位符 fail-closed 扫描）、`number-reconcile.py`（`--expect-spec-sha` 覆盖面指纹锚 + `--selftest` 八形态）、`build.yml`（CURRENT_WAVE / RECONCILE_SPEC_SHA 常量 + 接线 + EXPECTED_TESTS 1116）、test_w86 显式 SKIP（离线环境假红 → 可见跳过）。

**逐条收口表**（含「外审复核位」；完整 9 键见 `docs/w118-dispatch.md` §E-POOL）：

| 意见ID | 来源方 | 收口 | 外审复核位 |
|---|---|---|---|
| E-118-01 | EXT-I S2-3 / EXT-I-2 P1-1（2 源） | dispatch 占位字面回填 `48/159 = 30.2%`（docs 非锁件）；index 占位字面锁件勘误登记（派单卡 §十）；⑭ `check_placeholders` 占位字面 fail-closed 扫描（allowlist = 合法 CI 常量名）+ 单测 ×4 | `docs/w118-dispatch.md` §十 + `scripts/verify-manifests.py` + g8 |
| E-118-02 | EXT-I S2-1 / EXT-I-2 P2-4（2 源） | `check_index_anchors(root, expect_wave)` 按波号取 index 目录（M13′ 堵口）；指定波缺 index ⇒ fail-closed；不传保留旧口径；单测 ×3 | `scripts/verify-manifests.py` + g8 |
| E-118-03 | EXT-I S1-2（1 源） | `--expect-spec-sha` 覆盖面指纹锚（spec (key, file) 目标对集合 sha256 对账，等数量换靶必红——M12′ 堵口）；`--selftest` 六→八形态（+指纹正控 / 换靶负控） | `scripts/number-reconcile.py` + g10 |
| E-118-04 | EXT-I-2 P1-2 / EXT-I P3-1（2 源） | `AppContainer.activeSandboxRootWhenReady()`（同工具页门闩）+ `SandboxFilesViewModel` suspend provider + `AppNavHost` 换线；JVM 2 用例；真机冷启文件页**时序无关区分度正控**（default 探针不复显 + 当前会话探针复显 1 项）+ rotate / 分支回归 | `AppContainer.kt` + `SandboxFiles.kt` + g5 + g3 |
| E-118-05 | EXT-I-2 P2-1（1 源，V9） | ⑬ `SILENT_CONTROL_OK_LINES`：g6 纸必须含 g10-exc OK 行（删 `run_g10_exc_control` 调用 ⇒ 下一波纸缺行 ⇒ FAULT）；清单空 = vacuous ⇒ 也 FAULT；单测 ×2 | `scripts/verify-manifests.py` + g6 + g8 |
| E-118-06 | EXT-I S2-2 / EXT-I-2 P2-3（2 源） | ⑩″ 纸 at ≥ 纸内最晚工具 ts（分钟截断）；本波全部纸 at = 最后修改时刻；w117 三纸锁件勘误登记；单测 ×2 | `scripts/verify-manifests.py` + 派单卡 §十 + g8 |
| E-118-07 | EXT-I S2-4/S2-5 / EXT-I-2 P2-2（2 源） | test_w86 显式 SKIP（离线副本树可见跳过）；g8 纸 note + 验收物四态表标注「CI/git 可用时」限定；「全链零 FAULT」措辞统一降级为「声明绑定 + 条件成立时必红」 | `scripts/tests/test_register_late_anchor.py` + g8 + 验收物 §三 |
| E-118-08 | EXT-I-2 P3（1 源） | W118 交付件统一「LINE_CAPS 22 条 + G10 例外表 1 张（两表分列）」「--selftest 八形态」；w117 锁件措辞偏差勘误登记；交付件带尾换行 | `docs/w118-dispatch.md` §七 + §十 |
| E-118-09 | EXT-I P3-2（1 源） | 本波 g7 纸单值纪律（终值一次取定）；w117 g7 锁件勘误登记 | 派单卡 §十 + g7 |

**上批回执处置结果**：W117 四份回执 → 本表 9 键全处置（✅ 8；ⓒ 1（E-118-04 冷启门闩一次性全局闸 P3 观察，B8 语义下窗口不成立）；CONFLICT 1 处主理席裁决留痕）；无遗留 P1 代码缺陷。

**勘误登记**（w117 锁件不重出，5 条一行）：① `w117/index.md` ④ 边界声明 ② 残留大写 sha 占位字面（机器字段 ① 行已具值）；② `w117/g0_ci_runs_w117.txt` at 早于收尾批追加的主批 run created 约 11 小时（本波自定「追加内容同步更新 at」纪律即破）；③ `w117/verify_manifests_w117_final.txt` at 晚于所在提交约 6 分钟、晚于纸内工具 ts 约 8 分钟（W116 勘误①同型第三次复发）；④ `w117/g7_secretgate_w117.txt` 两行 note 自相矛盾（「终值待取定」vs 已给终值）；⑤ `w117/dispatch` §三/§六「四形态」实为六形态、§五「LINE_CAPS 23 条」实为 22 条 + 1 张例外表（docs 非锁件已随占位符回填同笔订正）。

## ③ 已裁决常量（policy v1 命中日志）

| 常量 | 值 | 裁决来源 | 本波命中日志 | 复审日 |
|---|---|---|---|---|
| TOTAL_LINE_CAP | **46000**（绝对硬顶；第 3 次也是最后一次总量扩容；不结转；触顶只拆不拓） | 用户 W114「解冻.txt」（转述锚见 `docs/notes/w115-user-literal-digest.md`） | arch-guard G10 43695/46000 余 2305（本波 src/main 净增 41）；LINE_CAPS 22 条 / G10 例外表 1 张 / caps 锚 294e1578 未动 | 下批呈递时 |
| MCP 端到端 | ⛔vacuous（明示不测） | 用户 W118 字面（延续） | 未测；无 MCP 判据行使 | 下批呈递时 |
| UI 大改 | ⛔（A–E 门禁未核销；行位覆盖 ≠ 放行） | 用户 W108 方向 + W114 解冻字面 | 本波无 UI 大改（冷启沙箱页修复为缺陷收口） | A–E 全 ✅ 且用户给具名波号时 |
| 判据基线 | arch-guard 27/1/0/0；fulltest = EXPECTED_TESTS 同笔（1116）；selftest 52/52 PASS；w55 rc=0；w46 三路 0 | 既有机器判据 | 全部实跑（见 ④ 数字摘要表） | 每波 |
| 判据谱系 | 第七层：⑩″ 纸 at ≥ 纸内 ts + ⑬ 静默控制纸面锚 + expect-wave 钉 index 锚 + 覆盖面指纹锚 + ⑭ 占位符扫描 | 外审 E-118-01/02/03/04/05/06 | g8 全链零 FAULT + at 时间线 / 静默控制 / 换靶 / 占位字面负控必红 | 下批呈递时 |
| 本波新增待字面 | **4 项**：① ≥70% 功能占比累计核算周期 / 截止波 / 未达标补救 / 累计 30.5% 是否违约（连续五波呈请）；② 两阶段推送偏离 `new.md`「单笔 push 最干净」的追认（连续四波）；③ E-POOL CONFLICT 清单化机制 + 功能占比 ⚠️ 解除条件（EXT-J/EXT-K 建议）；④ LiquidBottomTabs 拆分排期 + 判据基建转功能主线节奏（EXT-K 建议，拆分承诺 ⓒ 已登记） | 用户解冻.txt 字面 + 外审多源 | 派单卡 §〇 #7/#8 + g9 纸 | 用户给字面时 |

## ④ 证据与制品

**数字摘要表**（单源渲染——每格数字唯一来源 = 对应证据件；自 W116 起由 `scripts/number-reconcile.py` 逐格机器比对，W118 增覆盖面指纹锚）：

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；43695/46000（余 2305）；caps锚=294e1578 | `g1_archguard_w118.txt` |
| fulltest | **1116/0/0/0**（tests=1116 failures=0 errors=0 skipped=0） | `g3_fulltest_w118.txt` |
| selftest | 52/52 PASS（独占 1488s；CASES 48 + 控制 4；g10-exc 静默 OK 行在链 = ⑬ 正控） | `g6_selftest_w118.txt` |
| 编译 | BUILD SUCCESSFUL；APK 70111220 B；sha256 `5f5cac1af0ef542da05daa6f7d8ffa7ed439dcbb2b93178c293f29b7e8997b3e` | `g4_build_w118.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1965） | `g2` / `g7` |
| 真机 | 冷启文件页区分度正控（default 探针不复显）；当前会话探针复显 1 项；rotate / 分支后文件页 0 项；工具页 14；run journal 成对；tmp 0；装机 sha256 逐字节比对；deviceLogTail 2 行脱敏 | `g5_device_w118.txt` |
| selftest-paper | W118 纸零 FAULT（⑨⑩⑪⑫ + ⑦层判据在链） | `g8_selftest_paper_w118.txt` |
| 数字对账 | 6 指标 0 mismatch；`--selftest` 八形态全 PASS | `g10_number_reconcile_w118.txt` |
| 功能占比 | 本波 13/41 = 31.7%（功能 13 / 注释 26 / 空行 2）；累计 **61/200 = 30.5%** ⚠️ | `g9_funcshare_w118.txt` |
| verify | verify rows=760（rc=0，manifests 60 份） | `verify_manifests_w118_final.txt` |
| 契约㉒ | W117 收尾批双 run 补登 2 行（40hex）；W118 主批双 run 收尾批同波补录 2 行；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w118.txt` |

**证据 ↔ 代码状态映射**：所有证据纸 `head = c645a9a0`（BASE，判据锚）+ `wave = w118`；`commit` 由收尾批回填为主批 sha（代码树）。`final_evidence_tree = pending` 属设计（自指悖论），由下一批 `prev_final_evidence_tree` 承接。

**分级索引**：
- 必读：本件 → `docs/w118-dispatch.md`（§E-POOL + §〇 八件表）→ `docs/analysis/w118-acceptance.md`（四态判定）→ `docs/handoff-20261212-wave118.md`（交接）。
- 按条：`evidence/raw/w118/g0–g10` + 绿纸。
- 归档：`docs/06-deferred-ledger.md` W118 段；W105–W117 历史锁件。

**MANIFEST + verify 终态**：`MANIFEST_w118.txt`（g0–g10 + index + numbers.json；自身与绿纸按既有口径排除）；verify 终态见 `verify_manifests_w118_final.txt`。
**allowlist 声明**：w46 三路 0（本机路径 / 设备标识 / PAT / 端点名）；假密钥在 `.gitleaks.toml` 精确放行（既有）。
**边界声明**：批次 = W118 单批（四份回执合并）；回执截止 = 外审团队返回本批回执时（下一批 E-POOL 输入）；AWAITING = ① 独立 policy.yaml 格式（待用户字面）② `code_tree` 回填（收尾批标准动作）③ ≥70% 累计口径字面 ④ 两阶段推送追认字面 ⑤ ⑩ 执行来源认证（CI selftest attestation，ⓒ）。

## ⑤ 外审意见回执（按行填写；可写「本批无意见」）

> 请外部审查团队按行填写；S1/S2/S3 = 严重度；「要求方向裁决」= 否 / 是（写明）。回执返回后由下一批 E-POOL 去重聚合（模块 × 失效模式 × 影响面，保留来源署名，CONFLICT 标注，主理席裁决）。

| 意见ID | 来源方ID | 基线文档ID | 指向证据 | 严重度 | 期望验证 | 反证条件 | 要求方向裁决 | 外审复核 |
|---|---|---|---|---|---|---|---|---|
| E-___-__-__ | EXT-_ | W118-A | 文件:行 / run URL | S1/S2/S3 | 用例ID / 产物哈希 | 出现 ____ 时失效 | 否 / 是(写明) | 同意 / 不同意+反证 |
