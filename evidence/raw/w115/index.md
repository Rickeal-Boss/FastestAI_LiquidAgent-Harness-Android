# W115 外审呈递 — index（唯一入口）

> 本件是本批（W115 成批修补波）交外部审查的**唯一入口**，入库并锁于 `MANIFEST_w115.txt`（自身哈希由 MANIFEST 行承载）。
> 批粒度（用户 new.md 字面）：五份 W114 回执一次聚合 = 一套证据链 + 一个台账段（W115 段，段 90）+ 一次外审；期间无逐波外审；批内单笔 push（主批 + 收尾批结构见 §④边界声明）。
> 隐私边界：本件与全部证据件不含 会话历史 / 凭据 / 账号字段 / 端点标识（型号名、URL、provider 名）/ 设备型号与序列号 / 本机路径 / 整段 logcat / 截图 /「建议下一链做什么」。

## ① 基线

| 项 | 值 |
|---|---|
| 上次呈递 ID | W114（`evidence/raw/w114/index.md`，五段形态；基线 `09212c54202e0c2efd9216032d9fa348521d76a3`） |
| 本批基线 commit | `09212c54202e0c2efd9216032d9fa348521d76a3`（W114 收尾批真 tip = **交付锚**，Build `48762681051` + Secret `48762680781` 双 success，2026-12-11T10:20:22Z；本波首笔已补登 w105 §五） |
| 代码树 | `commit = bcd4745ecace8d9bb58e90ecd3a9abb45b9dfb45`（收尾批回填，Build `48789750663` + Secret `48789750464` 双 success 五 job 全绿；主批证据纸 `head = 09212c5` + `commit = <主批 sha>` 双行身份；**tree 行自 W115 起退役**——悬空不可解析，外审 EXT-A P2-3 / EXT-B P2-4） |
| 最终证据树 | 本收尾批提交 sha（外审按 HEAD 取本件终态；含本件终态 + MANIFEST_w115 重生成 + 主批 tip 双 run 同波补录——**两行制**：代码树判「改动 diff 取哪棵树」，最终证据树判「外审取终态证据取哪棵树」） |
| 来源数 | 5（EXT-A / EXT-B / EXT-C / EXT-D / EXT-E，五份 W114 回执全读） |
| 档位 / 水位 | E-POOL：原始 14 键 → 去重 11 键（S1=4 / S2=5 / S3=2；来源 5/5）⇒ S1≥2 ⇒ **全幅执行批** |
| policy 版本 | v1（载体 = 本件 ③ + `docs/w115-dispatch.md` §E-POOL；用户字面可核转述位 `docs/notes/w115-user-literal-digest.md`（带 sha256）；独立 policy.yaml 格式仍待用户字面，AWAITING） |

## ② 增量

**代码 diff 摘要**：src/main 净 +13 行（43601 → **43614 / 46000** 硬顶，余 2386；+17/-4，其中功能代码 +3 / 语义 KDoc +10）；`@Test` +1（1111 → **1112**，= `EXPECTED_TESTS '1112'` 同笔）；核心改动 2 生产文件（`ActiveSessionRegistry.kt` forSession 去拨指针副作用 + `AgentRunJournal.kt` clear 重置去重记忆）+ 2 测试文件 + 判据脚本 3 件（`verify-manifests.py` ⑦⑧ 断言 + 目录对齐 / `test_verify_manifests.py` +3 用例 / `build.yml` EXPECTED_TESTS 1112）。

**逐条收口表**（含「外审复核位」与「台账行 ID」；完整 11 键见 `docs/w115-dispatch.md` §E-POOL）：

| 意见ID | 来源方 | 收口 | 外审复核位 | 台账行 ID |
|---|---|---|---|---|
| E-115-A-01 | EXT-A/EXT-B/EXT-C/EXT-E（4 源） | W114 收尾批真 tip 双 run 首笔补登 | w105/w111 §五 + `g0_ci_runs_w115.txt` | W115 段 批0 |
| E-115-A-02 | EXT-A P2-1 + EXT-C P1-1（CONFLICT 裁决） | B8 forSession 去拨指针副作用 + 测试语义改 + 真机 rotate | `ActiveSessionRegistry.kt` + `g5_device_w115.txt` | W115 段 批1a |
| E-115-A-03 | EXT-B P1 + EXT-C P2-3 | index 两行制（代码树 / 最终证据树）+ 交付锚 09212c5 | 本件 ① + w105 §五 | W115 段 批0 |
| E-115-A-04 | EXT-A/EXT-B/EXT-C/EXT-E（4 源） | 30% 数字统一（8 处）；≥70% 呈字面 | `g9_funcshare_w115.txt` + 派单卡 §〇 #7 | W115 段 批0 |
| E-115-B-01 | EXT-C P1-3（M6 实跑） | ⑦ 控制 ⊆ 纸 + ⑧ declared == CASES+控制 | `verify-manifests.py` + `test_missing_control_entry_is_fault` | W115 段 批1b |
| E-115-B-02 | EXT-B P3-2 + EXT-C P2-2（M7 实跑） | latest 目录号对齐 fail-closed | `verify-manifests.py` + `test_latest_paper_rejects_incomplete_new_wave_dir` | W115 段 批1b |
| E-115-B-03 | EXT-D §四 | clear() 重置 lastStartedRunId + 测试 | `AgentRunJournal.kt` + `clearResetsAdjacentDedup` | W115 段 批1a |
| E-115-B-04 | EXT-A P2-2 | backlog A1/E2 演进句订正 | `w109-functional-backlog.md` | W115 段 批0 |
| E-115-B-05 | EXT-A P3-10 + EXT-C P2-1 | D3/D4 验收物降级「骨架已落」 | `w114-acceptance.md` 注记 | W115 段 批0 |
| E-115-C-01 | EXT-A P2-3 + EXT-B P2-4 | tree 行退役 + head/commit 两行制 | 本波各纸抬头（无 tree 行） | W115 段 批0 |
| E-115-C-02 | 锁件勘误 ×7 | 勘误登记（锁件不重出）+ 真实纸放行测试补回 | 派单卡 §八 + `test_real_w114_paper_passes_full_chain` | W115 段 批1b |

**上批回执处置结果**：W114 五份回执 → 本表 11 键全处置（✅ 10 / 呈字面 1）；CONFLICT 1 处主理席裁决留痕；无遗留 P1。

**勘误登记**（7 条，一行）：① W114 g8 纸 `at = 2026-12-11T07:4xZ` 非法 ISO；② W114 绿纸抬头 head=基线 vs 工具输出 head=交付树；③ W114 index ②「22 文件」实 9；④ W114 E-POOL 原始 14 / 合并 11 / 验收 12 计数不一；⑤ W114 index ③「新增待字面 0 项」与 AWAITING ① 矛盾；⑥ W113 dispatch:44 1857（本波已订正 1871）；⑦ W114 test_repaired_paper 合成纸变弱（本波补真实纸放行用例）。

## ③ 已裁决常量（policy v1 命中日志）

| 常量 | 值 | 裁决来源 | 本波命中日志 | 复审日 |
|---|---|---|---|---|
| TOTAL_LINE_CAP | **46000**（绝对硬顶；第 3 次也是最后一次总量扩容；不结转；触顶只拆不拓） | 用户 W114「解冻.txt」（转述锚见 `w115-user-literal-digest.md`） | arch-guard G10 43614/46000 余 2386；LINE_CAPS/caps 锚 294e1578 未动 | 下批呈递时 |
| MCP 端到端 | ⛔vacuous（明示不测） | 用户 W115 字面（延续） | 未测；无 MCP 判据行使 | 下批呈递时 |
| UI 大改 | ⛔（A–E 门禁未核销；行位覆盖 ≠ 放行） | 用户 W108 方向 + W114 解冻字面 | 本波无 UI 大改；门禁核销表未动 | A–E 全 ✅ 且用户给具名波号时 |
| 判据基线 | arch-guard 27/1/0/0；fulltest = EXPECTED_TESTS 同笔（1112）；selftest 52/52；w55 rc=0；w46 三路 0 | 既有机器判据 | 全部实跑（见 ④ 数字摘要表） | 每波 |
| 交付锚 | 主批 = 代码树 / 收尾批 = 最终证据树（两行制） | 外审 EXT-B P1 + EXT-C P2-3 收口 + 契约㉒ 标准动作 | 本件 ① 两行 + 收尾批回填 | 下批呈递时 |
| 本波新增待字面 | **1 项**：≥70% 功能占比累计核算周期 / 截止波 / 未达标补救 / 本波 23% 是否违约（四源 S1 共识，不代裁） | 用户解冻.txt 字面 + 外审 EXT-B 第1车 / EXT-C P1-2 | 派单卡 §〇 #7 + g9 纸 §3 | 用户给字面时 |

## ④ 证据与制品

**数字摘要表**（单源渲染——每格数字唯一来源 = 对应证据件，本表只转录不复算）：

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；43614/46000（余 2386）；caps锚=294e1578 | `g1_archguard_w115.txt` |
| fulltest | tests=1112 failures=0 errors=0 skipped=0 | `g3_fulltest_w115.txt` |
| selftest | 52/52 PASS（独占） | `g6_selftest_w115.txt` |
| 编译 | BUILD SUCCESSFUL；APK 见 g4 | `g4_build_w115.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1910） | `g2` / `g7` |
| 真机 | journal 见 g5；tmp 0；B7 ⚠️ 端点方差；deviceLogTail 2 行脱敏 | `g5_device_w115.txt` |
| selftest-paper | W115 纸零 FAULT（⑦⑧ + 目录对齐在链）；W114 真纸放行 | `g8_selftest_paper_w115.txt` |
| 功能占比 | 本波 3/13 = 23% ⚠️；累计 35/119 = 29% ⚠️ | `g9_funcshare_w115.txt` |
| verify | 57 manifests / 721 rows / ok=720 / bad=0 / faults=0 / rc=0 | `verify_manifests_w115_final.txt` |
| 契约㉒ | W114 真 tip 双 run 补登；登记前 rc=1 / 登记后 rc=0 / 负控 rc=1 | `g0_ci_runs_w115.txt` |

**证据 ↔ 代码状态映射**：`head = 09212c5`（BASE，判据锚）+ `commit = <主批 sha>`（代码树，外审按此取改动 diff）+ 收尾批 `commit = <收尾 sha>`（最终证据树，外审按此取本件终态）。**tree 行自 W115 退役**——W114 悬空对象 API 404 不可解析（EXT-A P2-3），不再写成「绑定」。

**分级索引**：
- 必读：本件 → `docs/w115-dispatch.md`（§E-POOL + §〇 八件表）→ `docs/analysis/w115-acceptance.md`（四态判定）→ `docs/handoff-20261211-wave115.md`（交接）。
- 按条：`evidence/raw/w115/g0–g9` + 绿纸；代码 diff 按主批 commit 取树；终态证据按收尾批 commit 取树。
- 归档：`docs/06-deferred-ledger.md` W115 段；`docs/notes/w115-user-literal-digest.md`；W105–W114 历史锁件。

**MANIFEST + verify 终态**：`MANIFEST_w115.txt` 11 行（g0–g9 + index；自身与绿纸按 W84 口径排除）；verify 终态 57 manifests / 721 rows / ok=720 / bad=0 / faults=0 / rc=0（绿纸落盘后再跑一次确认终态一致，两次同值）。
**allowlist 声明**：w46 三路 0（本机路径 / 设备标识 / PAT / 端点名）；假密钥在 `.gitleaks.toml` 精确放行（既有）。
**边界声明**：批次 = W115 单批（五份回执合并）；回执截止 = 外审团队返回本批回执时（下一批 E-POOL 输入）；AWAITING = ① 独立 policy.yaml 格式（待用户字面）② 主批 / 收尾批 sha 回填（收尾批）③ ≥70% 累计口径字面（本波新增）。

## ⑤ 外审意见回执（按行填写；可写「本批无意见」）

> 请外部审查团队按行填写；S1/S2/S3 = 严重度；「要求方向裁决」= 否 / 是（写明）。回执返回后由下一批 E-POOL 去重聚合（模块 × 失效模式 × 影响面，保留来源署名，CONFLICT 标注，主理席裁决）。

| 意见ID | 来源方ID | 基线文档ID | 指向证据 | 严重度 | 期望验证 | 反证条件 | 要求方向裁决 | 外审复核 |
|---|---|---|---|---|---|---|---|---|
| E-115-B-01 | EXT-A | W115-A | 文件:行 / run URL | S1/S2/S3 | 用例ID / 产物哈希 | 出现 ____ 时失效 | 否 / 是(写明) | 同意 / 不同意+反证 |
