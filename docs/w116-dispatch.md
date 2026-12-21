# W116 派单卡 — 成批口径与判据收口波（五份 W115 回执聚合 + 数字对账机器化 + 证据来源绑定第五层）

> 基线 `2d686cc`（W115 收尾批**真 tip = 最终证据树**，Build `48791357815` + Secret `48791357728` 双 success）。
> **成批收口波**：五份 W115 回执按「模块 × 失效模式 × 影响面」去重聚合（原始 18 → 12 键，S1=6 ⇒ 全幅批）+ 契约㉒ 首笔补登 + 「四处数字相等」脚本化 + 判据第五层（来源绑定）+ 锁件勘误登记；一批 = 一套证据链 + 一个台账段（段 90 → 91）+ 一次外审（index.md 五段形态）；**零 Kotlin 改动**，`@Test` 1112 不变。

## §〇 用户输入 → 执行对账 + 常驻八件（权威面，四处一致：本表 = 验收物 §二 = 交接 §五 = 台账 W116 段）

| # | 用户输入（字面） | 执行 |
|---|---|---|
| 1 | 「读取记忆及上波 handoff 交接文档」 | 读 `docs/handoff-20261211-wave115.md`、`docs/06-deferred-ledger.md` W115 段、`docs/w115-dispatch.md` §E-POOL |
| 2 | 「现在继续以新方式进行」 | 成批波形态：五份回执 E-POOL 去重聚合（保留来源署名、CONFLICT 单列、主理席裁决）+ 一批一段一审 + index.md 五段 |
| 3 | 五份 W115 深度审查报告 | 全读 → 18 条原始意见 → E-POOL 12 键 → 逐条收口（见 §E-POOL） |
| 4 | 「MCP暂不测试」 | ⛔vacuous（按指令） |
| 5 | 「老规矩进行本地功能 adb 调试（工作空间里编译工具）」 | android-verify-loop 老方法；工作空间绝对路径 adb；deviceLogTail 脱敏回灌、不截图、不回灌整段 logcat |
| 6 | 「老规矩推仓库及 CI 构建」 | 两阶段推送（主批 + 收尾批，见 §六）+ CI 四字段公开 API 实取（见 §四） |
| 7 | 「收尾契约验收物按照新方式」 | index.md 五段 + BASE / 代码树 / 最终证据树三术语（「交付锚」一词自本波从新文档退役） |
| 8 | 方向 2「新额度功能代码占比 ≥70%」 | 本波零 Kotlin ⇒ 本波 0/0（不适用）+ 累计 35/119 = 29% ⚠️ 如实登记；核算周期 / 截止波 / 未达标补救 **呈字面、不代裁** |

**常驻八件表**

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **43614/46000（余 2386）**；本波零 Kotlin ⇒ 不变；LINE_CAPS 22 条与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W115 收尾批真 tip `2d686cc` 双 run 本波首笔补登；本波 tip 由 W117 首笔补登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | **本波升级为机器判据**：从「声明有绑定」到「脚本对账」 | 判据 ⑨ CASES 独立锚 / ⑩ 纸↔树绑定 / ⑪ 三术语承接链 / ⑫ latest↔MANIFEST 对齐（见 §二） |
| 7 | 方向 2 剩余口径 | 呈字面、不代裁 | 本波 **功能 0 行 / 零 Kotlin**；累计 **35/119 = 29%** ⚠️；周期 / 截止波 / 补救 / 是否违约未裁 |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 未动 |

## §E-POOL — 五份 W115 回执 → 去重聚合 → 水位 → 档位 → 裁决

**来源**：EXT-A《W115-深度审查报告》/ EXT-B《呈主理人_W115深度审查-成批修补波与 W116 路线修补建议》/ EXT-C《W115深度审查_成批修补波_呈主理人》/ EXT-D《W115cop》（极深度审查，CONDITIONAL BLOCK）/ EXT-E《W115审查报告_20261211晚》。

**去重结果：原始 18 条 → 12 键**（S1=6 / S2=4 / S3=2；来源覆盖 5/5 ⇒ S1≥2 ⇒ **全幅执行批**）。

| 键 | 来源 | 严重度 | 失效模式 | 影响面 | 处置 |
|---|---|---|---|---|---|
| E-116-01 契约㉒ W115 收尾批 tip 双 run 缺席 | EXT-A §六.1 / EXT-B P3-1 / EXT-C P2-6 / EXT-D §6 | S1 | 记录面义务未履行 | 推送门禁（verify 差集） | 批0 补登 |
| E-116-02 `scanned` 三值并存（1908 / 1910 / 1899） | EXT-A P2-1 / EXT-B P1-1 / EXT-C P1-1 / EXT-D §4 / EXT-E §4 | S1 | 数字权威面自破 | 交付口径 | 批3 统一 1908 + 脚本对账 |
| E-116-03 功能占比 40% / +5 与 g9 的 23% / 净 +13 冲突 | EXT-A P2-3 / EXT-B P1-1 / EXT-C P1-2 / EXT-D §5 | S1 | 无来源裸值 | 交付口径 | 批3 订正 |
| E-116-04 最终证据树仍是浮动 HEAD（无具体 sha） | EXT-B P1-2 / EXT-C P2-5 / EXT-D §6 | S1 | 交付锚不可复算 | 外审取树 | 批0 承接 + 判据 ⑪ |
| E-116-05 g6 纸来源未绑定代码树（旧纸复制可绕过，M10） | EXT-D §2（CONDITIONAL BLOCK 的主因） | S1 | 门禁可绕过 | 判据有效性 | 批2 判据 ⑩ |
| E-116-06 「四处数字相等」全靠人给值，无机器对账 | EXT-B §八 第 0 车 1 | S1 | 同类复发 25 波 | 交付口径 | 批1+批2 新脚本 + CI 接线 |
| E-116-07 CASES 侧可同源削弱（M8） | EXT-C P2-2 | S2 | 判据可绕过 | 判据有效性 | 批2 判据 ⑨ |
| E-116-08 latest 与 MANIFEST 未对齐（M9） | EXT-C P2-3 | S2 | 假目录漏检 | 判据有效性 | 批2 判据 ⑫ |
| E-116-09 g0 纸负控假 id 回到正文（W108 第三次复发） | EXT-B P2-1 | S2 | 按纸复跑必红 | 证据可复核性 | 批4 本波纸按 W109 流程 |
| E-116-10 证据纸身份字段不全（g1/g3/verify 缺 `dirty`） | EXT-D §6 | S2 | 身份句不完备 | 证据身份 | 批4 本波纸全带 |
| E-116-11 B8 真机正控无区分度 + APK 无 sha256 | EXT-B P2-3 / EXT-C §六 / EXT-A P3-9 | S3 | 证据射程 overclaim | 真机取证 | 批4 区分度正控 + APK sha256 |
| E-116-12 锁件内历史偏差（index 1910 / 单笔 push / g8 56·710 / 尾随空格） | EXT-A P3-3·4·7·10 / EXT-D §7·8 | S3 | 锁件不可改 | 治理 | 勘误登记（§八） |

**CONFLICT（1 处，主理席裁决留痕）**：「批内单笔 push」——用户 `new.md` 字面「仍是单笔 push 最干净」vs 证据绑定 / 契约㉒ 要求的两阶段结构。**裁决：保留两阶段（主批 + 收尾批），如实写作「两阶段推送」并注明为用户字面的偏离**；理由 = 代码身份（`commit =` 行）与 run 登记不能在单笔内自指。不代裁用户偏好，只登记偏离事实。三选项终局（契约㉒）仍在用户裁决域。

**水位 → 档位**：S1 键 6 条（≥2）⇒ 全幅批；S1 全部落在批 0/1/2/3，S2/S3 落批 3/4。

## §一 批0 — 契约㉒ 首笔 + 最终证据树承接（S1 两键）

| 面 | 落点 | 内容 |
|---|---|---|
| 契约㉒ | `docs/w105-dispatch.md` §五 | 补 2 行：`48791357815`（Build，五 job 全 success）/ `48791357728`（Secret scan）@ `2d686cc`；公开 API 实取 completed/success/push@`2d686cc005`，`created` 2026-12-11T13:22:21Z / 13:22:20Z |
| 契约㉒ | `docs/w111-dispatch.md` §五注 | 追加【W116 补登】句 + 交付锚闭包口径改链式承接 |
| 最终证据树 | `evidence/raw/w116/index.md` ① | `prev_final_evidence_tree = 2d686cc005af47a6f937ade1015f51f875104d04`（W115 终态，具体 sha），并由判据 ⑪ 与 §五 登记表机器对账 |
| 锁件 | `evidence/raw/w115/**` | **一字不改**。W115 index ① 的散文行保留为历史形态；其终态由 W116 index 承接（链式闭包，永不自指、永不回改锁件） |

## §二 批1/批2 — 判据第五层 + 数字对账机器化（S1 两键 + S2 两键）

### 判据谱系演进（第五层）

| 层 | 波 | 形态 | 堵住的绕过 |
|---|---|---|---|
| ① | W112 | 数 PASS 行 + 抬头自洽 | —— |
| ② | W113 | PASS 行去重 + 与 CASES 清单对账（⑤） | 凑数纸 |
| ③ | W114 | 反向出处对账（⑥） | 伪造 PASS 行（M3） |
| ④ | W115 | 控制白名单 ⊆ 纸（⑦）+ declared == CASES + 控制（⑧）+ 目录号对齐（M6 / M7） | 删一行控制 / 回退旧纸 |
| **⑤** | **W116** | **⑨ CASES 独立锚 + ⑩ 纸↔树绑定 + ⑪ 三术语承接链 + ⑫ latest↔MANIFEST 对齐** | **旧纸复制改名（M10）/ 同源削弱（M8）/ 假目录（M9）/ 浮动 HEAD** |

### 判据定义（生产写点现场渲染，静态锚定行首形态）

| 判据 | 位置 | 语义 | 必红变异 |
|---|---|---|---|
| ⑨ CASES 独立锚 | `check_selftest_paper` | `len(CASES) == EXPECTED_SELFTEST_CASES(48)` 且 `declared == EXPECTED_SELFTEST_TOTAL(52)` —— 第三个独立锚（脚本 CASES 数组 / 纸内 PASS 行 / 本常量三处对账） | M8：CASES 与纸同步删一条 ⇒ ⑨ 必红 |
| ⑩ 纸↔树绑定 | `check_paper_binding`（仅 latest 路径） | 纸必须带 `wave = wN` 且与目录号一致；纸 `head` == index `base`；纸 `commit` 存在 ⟺ index `code_tree` 为具体 sha，两者相等 | M10：W114 真纸复制成 `w116/g6_selftest_w116.txt` ⇒ 必红 |
| ⑪ 三术语承接链 | `check_index_anchors`（仅 latest 路径） | 最大波 index 必含 `base` / `code_tree` / `final_evidence_tree` / `prev_final_evidence_tree` 四机器行；`final` 为 `pending` 时 `prev` 必须具体且**在 §五 登记表命中**（外部锚 = API 取回的 run head_sha） | `prev` 改一位 ⇒ 必红 |
| ⑫ latest↔MANIFEST | `latest_selftest_paper` | 被选中的波目录必须同时有 `MANIFEST_w<N>.txt`，否则 fail-closed 返回 None | M9：假目录放合规复制纸 ⇒ 必红 |

### 数字对账机器化

| 面 | 落点 | 内容 |
|---|---|---|
| 新脚本 | `scripts/number-reconcile.py` | `numbers.json` 逐格声明「源 = 证据纸 / 目标 = 各交付件」；从证据纸实取集合 S，要求每个目标命中集合 T ⊆ S；rc 0/1/2 三态 |
| spec | `evidence/raw/w116/numbers.json` | 本波 5 个指标：arch 行位 / fulltest / selftest / scanned / 功能占比（verify 自 W117 起入 spec，见 w117 派单卡 §三） |
| CI 接线 | `.github/workflows/build.yml`（`unit-tests` job） | `python3 scripts/number-reconcile.py --wave latest`；**零新增 job / 权限 / 触发器** |
| 判据自证 | 负控 | 对 W115 拷贝树跑 `--wave 115 --root <临时根>` ⇒ 必须 RED（scanned 1908 vs 1910、功能占比 23 vs 40）；本波树 ⇒ GREEN |

## §三 批3 — 口径订正与术语收口（S1 两键 + S3 一键）

| 面 | 落点 | 改动 |
|---|---|---|
| `scanned` | `w115-acceptance.md` ×2 / `handoff-20261211-wave115.md` ×1 / `w115-dispatch.md` ×1 / 台账 W115 段 ×1 | 1910 / 1899 → **1908**（以 g7 纸 + 干净树实跑为准）；W115 index 为锁件，其内历史值不回改，勘误登记 |
| 功能占比 | `w115-dispatch.md` #7 与 §四、`handoff-20261211-wave114.md` ×2 | 40% → **3/13 = 23%**；「净 +5」→ **净 +13（功能 +3 / 注释 +10）**；33/106 = 31% → **32/106 = 30%** |
| 证据射程 | `w115-acceptance.md` #2 / #3 / #4 | B8 真机 rotate 降为「回归非判别」；两行制降 ⚠️ 半收；数字统一降 ⚠️ 未闭环 |
| backlog | `w109-functional-backlog.md` A1 / E2 | 43601 → **43614（余 2386）**演进句 |
| 引用订正 | `w115-dispatch.md` E-115-C-02 复核位 | 「index §四」→「index §② + 本卡 §八」 |
| 勘误承诺落地 | `w115-dispatch.md` §八 ② | W115 未落地的绿纸注记承诺 → 本波绿纸强制 `head` + `commit` 两行注记（tree 行已退役） |
| 外审清单 | `handoff-20261211-wave115.md` §九 | 标注工作区文件不入库、不构成证据 |
| 术语 | 本卡 + 验收物 + 交接 + index | 「交付锚」退役；只用 **BASE**（本批基线 = 上一批最终提交）/ **代码树**（本批主批 commit）/ **最终证据树**（本批收尾批 commit） |
| 推送形态 | 本卡 §六 + 本波 index | 如实写「两阶段推送（主批 + 收尾批）」并注明与用户 `new.md` 字面「单笔 push 最干净」的偏离 |
| CI 注释 | `.github/workflows/build.yml` | `EXPECTED_TESTS` 注释补 W115 +1 来源与 W116 零增 |

## §四 判据（机器输出，证据件入 `evidence/raw/w116/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578）；**43614/46000（余 2386）** | `g1_archguard_w116.txt` |
| fulltest | **1112/0/0/0**（= EXPECTED_TESTS '1112' 同笔；20 模块 + 2 豁免） | `g3_fulltest_w116.txt` |
| selftest | **52/52 PASS**（独占） | `g6_selftest_w116.txt` |
| 编译 | BUILD SUCCESSFUL + APK sha256 | `g4_build_w116.txt` |
| w55 / w46 | rc=0（23 认领 / 14 样本 / 11 哨兵）/ 三路 0（scanned=1928） | `g2` / `g7` |
| 真机 | B8 区分度正控 + plan/分支回归 + journal + tmp 0 + deviceLogTail 脱敏 | `g5_device_w116.txt` |
| CI 四字段 | W115 收尾批双 run 补登 + 正控 rc=0 / 负控 rc=1；W116 主批 `19bf7b0` 双 run `48807559801`（Build 五 job 全 success / 首推即绿）/ `48807559852`（Secret） | `g0_ci_runs_w116.txt` |
| selftest-paper | W116 纸零 FAULT（⑨⑩⑪⑫ + 目录/MANIFEST 对齐在链） | `g8_selftest_paper_w116.txt` |
| 数字对账 | 5 指标 0 mismatch；W115 拷贝树负控 RED | `g10_number_reconcile_w116.txt` |
| 功能占比 | 本波 0/0（零 Kotlin）；累计 35/119 = 29% ⚠️ | `g9_funcshare_w116.txt` |
| verify-manifests | 见本波绿纸 | `verify_manifests_w116_final.txt` |

## §五 真机行使

见 `evidence/raw/w116/g5_device_w116.txt`。**区分度正控（外审 EXT-B P2-3 / EXT-C §六 要求）**：新会话内建一个可区分文件/工具 → rotate 到新 sid → 旧会话文件页仍可见该条目、新会话不可见（或反向），使「指针是否误拨」有可判别信号。附带：plan/分支回归 + journal 成对 0 孤儿 + tmp 0 + deviceLogTail 脱敏 2 行。不截图、整段 logcat 不回灌、端点/型号/serial/凭据不复述。

## §六 推送结构与三术语承接

两阶段推送：主批（脚本 + 文档 + 证据，`head = 2d686cc`）→ 收尾批（证据纸补 `commit = <主批 sha>`、index `code_tree` 回填、`MANIFEST_w116` 重生成、主批 tip 双 run 同波补录）。收尾批含 evidence ⇒ Build 触发 ⇒ 主批 tip run 同波登记（契约㉒ 第三分支）。**三术语**：BASE = `2d686cc`（W115 最终证据树）/ 代码树 = 本波主批 commit / 最终证据树 = 本波收尾批 commit（W117 首笔承接）。本波自身 tip run 由 W117 首笔补登记。

## §七 未完成（如实）

- MCP ⛔vacuous（用户明示不测）；B7 模型侧 ⚠️（三次 tools=0，端点方差，不再刷尝试）；B10 真机毫秒窗口 ⚠️；注入面排他性 ⚠️；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️；冷启窗口 ⚠️。
- D3 消费者 / D4 终点对账 ⚠️ 骨架已落另批；功能占比累计 **29%** ⚠️（≥70% 未达，呈字面）。
- 锁件内历史偏差（W115 index 1910 / 「批内单笔 push」/ g8 56·710 / g0 假 id / 两处尾随空格 / g1·g3·verify 缺 dirty）**只登记不重出**。
- ≥70% 累计口径 / policy.yaml 格式 / A5 / CPM / 会话列表 UI / 隐私重写 / 锁件回改追认 / tip 三选项终局 / 销账三件套 / UI 大改具名波号 ⛔/⚠️ 待字面。

## §八 勘误登记（锁件不重出）

| # | 锁件 | 偏差 | 处置 |
|---|---|---|---|
| 1 | `evidence/raw/w115/index.md` ④ | 该行 `scanned` 值为 1910，而 g7 实纸 1908 | 不回改（锁件）；权威值 1908，本波三处 + 台账已订正 |
| 2 | `evidence/raw/w115/index.md` ④ | 「批内单笔 push」与两批结构冲突 | 不回改；本波起如实写「两阶段推送」 |
| 3 | `evidence/raw/w115/index.md` ① | 最终证据树为散文、`2d686cc` 全树 0 命中 | 不回改；由 W116 index `prev_final_evidence_tree` 承接 + 判据 ⑪ |
| 4 | `evidence/raw/w115/index.md` ④ / 边界声明 | AWAITING ② 未核销 | 不回改；承接后由本波登记核销 |
| 5 | `evidence/raw/w115/g8_selftest_paper_w115.txt` | §一 并列 `manifests=56 rows=710`（MANIFEST_w115 生成前中间态） | 不回改；终态以 `verify_manifests_w116_*` 为准 |
| 6 | `evidence/raw/w115/g0_ci_runs_w115.txt` | 负控假 id `49999999999` 写入正文 ⇒ 按本纸复跑必红（W108 第三次复发） | 不回改；本波 g0 按 W109 流程（假 id 只在仓外临时副本） |
| 7 | `evidence/raw/w115/g1/g3/verify_*.txt` | 缺 `dirty =` 身份句 | 不回改；本波全部证据纸强制带 `head` + `commit` + `dirty` |
| 8 | `evidence/raw/w115/g3:7` / `g4:19` | 行尾尾随空格（Gradle daemon 输出原样） | 不回改；登记为取证格式瑕疵 |
| 9 | `evidence/raw/w115/g4` / `g5` | APK 字节数与 W114 逐字相同且无 sha256 | 不回改；本波 g4/g5 补 APK sha256 |
