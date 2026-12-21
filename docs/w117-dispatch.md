# W117 派单卡 — 判据精度与对账覆盖收口波（八份 W116 回执聚合 + ⑪ 外部锚 40 位 + 数字对账 strict 化 + 冷启窗口修复）

> 基线 `fda365d`（W116 收尾批**真 tip = 最终证据树**，Build `48808806958` + Secret `48808806931` 双 success，2026-12-11T15:01:38Z）。
> **成批收口波**：八份 W116 回执按「模块 × 失效模式 × 影响面」去重聚合（原始 82 条 → 16 键，S1=3 ⇒ 全幅批）+ 契约㉒ 首笔补登 + 判据第六层（⑪ 全串比对 + git 外部锚 / ⑩ at 内容锚 / 波号钉死）+ 数字对账 strict 化 + 台账入 spec + 治理面三件 + 冷启窗口 Kotlin 修复；一批 = 一套证据链 + 一个台账段（段 91 → 92）+ 一次外审（index.md 五段形态）。

## §〇 用户输入 → 执行对账 + 常驻八件（权威面，四处一致：本表 = 验收物 §二 = 交接 §五 = 台账 W117 段）

| # | 用户输入（字面） | 执行 |
|---|---|---|
| 1 | 「读取记忆及上波 handoff 交接文档」 | 读 `docs/handoff-20261211-wave116.md`、`docs/06-deferred-ledger.md` W116 段、`docs/w116-dispatch.md` §E-POOL |
| 2 | 「现在继续以新方式进行」 | 成批波形态：八份回执 E-POOL 去重聚合（保留来源署名、CONFLICT 单列、主理席裁决）+ 一批一段一审 + index.md 五段 |
| 3 | 八份 W116 深度审查报告 | 全读 → 原始 82 条 → E-POOL 16 键 → 逐条收口（见 §E-POOL） |
| 4 | 「MCP暂不测试」 | ⛔vacuous（按指令） |
| 5 | 「老规矩进行本地功能 adb 调试（工作空间里编译工具）」 | android-verify-loop 老方法；工作空间绝对路径 adb；deviceLogTail 脱敏回灌、不截图、不回灌整段 logcat |
| 6 | 「老规矩推仓库及 CI 构建」 | 两阶段推送（主批 + 收尾批，见 §八）+ CI 四字段公开 API 实取（见 §六） |
| 7 | 「收尾契约验收物按照新方式」 | index.md 五段 + BASE / 代码树 / 最终证据树三术语 |
| 8 | 方向 2「新额度功能代码占比 ≥70%」 | 本波冷启窗口修复为功能行（代码 / 注释分列，见 g9 纸）；累计 **48/159 = 30.2%** ⚠️ 如实登记；核算周期 / 截止波 / 未达标补救 **呈字面、不代裁** |

**常驻八件表**

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **43654/46000（余 2346）**；本波 Kotlin 冷启修复净增 40 行（功能 13 / 注释 21 / 空行 6）；LINE_CAPS 23 条（G10_EXCEPTION_CAPS 新增 1 张表，LINE_CAPS 本身 22 条不动）与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W116 收尾批真 tip `fda365d` 双 run `48808806958`（Build，五 job 全 success）/ `48808806931`（Secret）本波首笔补登；本波 tip 由 W118 首笔补登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动）；LiquidBottomTabs 拆分承诺按现行四栏制在 W117 段 ⓒ 登记（行式登记自 W37 起停用，不开新号，见 §五） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | **本波升级为判据第六层**：⑪ 登记表全 40 位 hex 全串比对 + git 对象库外部锚；⑩ 纸 `at` ≥ BASE 提交时间内容锚；`--expect-wave` 波号钉死 | 见 §二 |
| 7 | 方向 2 剩余口径 | 呈字面、不代裁 | 本波功能 13 行 / 净增 40 行；累计 **48/159 = 30.2%** ⚠️；周期 / 截止波 / 补救 / 是否违约未裁 |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 未动（冷启修复为缺陷收口，非 UI 改版） |

## §E-POOL — 八份 W116 回执 → 去重聚合 → 水位 → 档位 → 裁决

**来源**：EXT-A《W116深度审查_成批口径与判据收口波_呈主理人》/ EXT-B《呈主理人_W116深度审查-数字对账机器化与W117路线修补建议》/ EXT-C《W116审查报告_20261211深夜》/ EXT-D《W116-深度审查报告》/ EXT-E《W116cop》（CONDITIONAL BLOCK）/ EXT-F《harness-global-review》/ EXT-G《harness-global-review-2》/ EXT-H《harness-w116-review》。

**去重结果：原始 82 条（按八件自述条目累计）→ 16 键**（S1=3 / S2=5 / S3=8；来源覆盖 8/8 ⇒ S1≥2 ⇒ **全幅执行批**）。

| 键 | 来源 | 严重度 | 失效模式 | 影响面 | 处置 |
|---|---|---|---|---|---|
| E-117-01 ⑪ 外部锚只比前 7 位 hex（「改一位必红」名实不符）+ 登记表可仓内自签（M11） | EXT-A P2-1 / EXT-B P1 / EXT-C P2-4 / EXT-D P2-4 | S1 | 判据宣称强度 > 实现 | 判据有效性 | 批1：登记表全列回填 40hex + 全串比对 + git 对象库外部锚 + 末位变异必红单测 |
| E-117-02 台账 `scanned=PENDING` 未回填 + 台账不在 `numbers.json` 覆盖（W115 的 1899 同面） | EXT-A P1 / EXT-B P2-1 / EXT-C P2-1 / EXT-D P2-1 | S1 | 权威面未回填 + 机器判据盲区 | 交付口径 | 批0：回填 1928 + 台账窄 pattern 入 spec |
| E-117-03 数字对账覆盖分裂：派单卡「6 指标」vs 实际 5；比例只比分子（改百分比不红） | EXT-A P2-4 / EXT-B P2-1 / EXT-C P2-2 / EXT-D P2-2 / EXT-E §三 | S2 | 文案 vs 实现分裂 | 交付口径 | 批2：文案改 5 + w117 spec 增 verify 指标（第 6 键）+ 比例完整元组（分子/分母/百分比） |
| E-117-04 spec 可漏登 target（M12）+ 源多值只 WARN（M14）/ `--strict-source` 待开 | EXT-A P2-2 / EXT-E §四 | S2 | spec 同源削弱 | 判据有效性 | 批2：`--expect-checks`/`--expect-targets` 覆盖锚 + strict-source 默认开（两正控） |
| E-117-05 latest 浮动（M13 完整伪造链）+ 两套 latest 发现器 | EXT-A P2-3 / EXT-B P2-3 | S2 | 无判据知道「当前应查哪个波号」 | 判据有效性 | 批1：build.yml `CURRENT_WAVE` 常量 + verify-manifests `--expect-wave` + number-reconcile 显式波号 |
| E-117-06 ⑩ 只绑三行声明（M10′ 旧纸改标签可绕过） | EXT-E §二 / EXT-C P3-1 | S1（EXT-E 唯一 P1） | 来源绑定仍是「声明一致」 | 判据有效性 | 批1：⑩ 增内容锚（纸 `at` ≥ BASE 提交时间，git 可用即判）+ CI 执行来源认证登记 ⓒ |
| E-117-07 三张 w116 证据纸 `at` 与提交/内容不自洽（绿纸 at 晚于所在提交 5 分钟） | EXT-C P2-3 / EXT-D P2-3 | P2 | 证据身份矛盾 | 证据可复核性 | 批3：锁件勘误登记不回改；本波纸 `at` 随修订更新 |
| E-117-08 口径残留：第四层/6 指标/8 条勘误/g0–g9/S1 分布 2-3-1/head+tree/交付锚标题/index ①占位 | EXT-A P2-4 / EXT-B P3-2 / EXT-C P3-2~7 / EXT-D §五 | P2 | 文字计数分裂 | 交付口径 | 批3：逐处订正（锁件只登记） |
| E-117-09 g10 负控不可按纸复跑（依赖仓外拷贝树） | EXT-B P2-4 | P2 | 证据射程 | 证据可复核性 | 批2：`number-reconcile.py --selftest` 仓内可复现正/负控 |
| E-117-10 G10 例外无行数上限 + LiquidBottomTabs 拆分承诺未进台账 + core-chat-history 无出处说明 | EXT-F 发现1/发现2 | P3 | 例外机制缺口 | 治理 | 批4：G10_EXCEPTION_CAPS（1012）+ selftest case + 台账登记行 + W107 段出处注 |
| E-117-11 冷启窗口：工具页取表前未等引导完成（指针还是 default） | EXT-H §三 | P3 | 低优先级回归窗 | 功能 | 批4：ActiveSessionRegistry 就绪门 + 工具页 suspend provider + 真机回归 |
| E-117-12 两阶段推送偏离 `new.md` 字面（连续三波）+ ≥70% 累计口径（连续四波） | EXT-B P2-2 / EXT-A P3 | 待字面 | 用户偏好 / 目标口径未裁 | 流程 | **不代裁**：呈请字面（见 §九） |
| E-117-13 number-reconcile 口径说明缺「状态列计数」注 | EXT-F 澄清 | P3 | 数字口径歧义 | 交付口径 | 批4：docstring 补一句 |
| E-117-14 w113 旧格式纸跑新判据 ⑩ 会红（预期，但纸面无说明） | EXT-G §三 | P3 | 误判风险 | 证据可复核性 | 批3：锁件勘误登记（w113 纸不回改） |
| E-117-15 w116 证据纸细节：g4 公网 URL 被脱敏吞、g7 分解不闭合、g8 变异描述与实跑差异、g0–g9 计数 | EXT-A P3 / EXT-C P3-8/10 | P3 | 证据纸细节 | 证据可复核性 | 批3：锁件勘误登记不回改 |
| E-117-16 W117 首笔 bootstrap 四件未在交接汇总 | EXT-C P3-9 | P3 | 首推红风险 | 推送门禁 | 批0 本波即执行（§一） |

**CONFLICT（1 处，主理席裁决留痕）**：EXT-E 判「⑩ 来源绑定 = CONDITIONAL BLOCK 主因」（要求 CI 执行 selftest attestation 才结案）vs EXT-C/EXT-D 判「⑩ 仅 P3、M10 原样复制已堵」。**裁决：本波做内容锚（at ≥ BASE 提交时间）+ 把 CI 执行来源认证登记为 ⓒ 条件钩子**（需在 CI 跑 selftest 并绑定 run id，耗时 ~26min/次，属流程变更，待用户字面）；不宣称 ⑩ 已是执行来源验证，验收物如实写「声明绑定 + 内容锚，执行认证待 ⓒ」。

**水位 → 档位**：S1 键 3 条（≥2）⇒ 全幅批；S1 全部落在批 0/1，S2 落批 1/2，S3/P3 落批 3/4。

## §一 批0 — 契约㉒ 首笔 + W117 bootstrap（S1 一键 + 义务件）

| 面 | 落点 | 内容 |
|---|---|---|
| 契约㉒ | `docs/w105-dispatch.md` §五 | 补 2 行：`48808806958`（Build，五 job 全 success）/ `48808806931`（Secret scan）@ `fda365dc3c97c22357c2d1a26c82a0a0adf6f691`（**全 40 位 hex**，公开 API 实取 completed/success/push，created 2026-12-11T15:01:38Z）；**全表 head 列回填 40 位 hex**（本地 git 历史实取，E-117-01 的登记表侧收口） |
| 契约㉒ | `docs/w111-dispatch.md` §五注 | 追加【W117 补登】句 |
| 台账 | `docs/06-deferred-ledger.md` W116 段 | `scanned=PENDING` → **1928**（E-117-02 回填）；补 W116 收尾批双 run 补登句 |
| 承接 | `evidence/raw/w117/index.md` ① | 四机器字段：`base = fda365dc3c97c22357c2d1a26c82a0a0adf6f691` / `code_tree = pending` / `final_evidence_tree = pending` / `prev_final_evidence_tree = fda365dc3c97c22357c2d1a26c82a0a0adf6f691` |
| 证据目录 | `evidence/raw/w117/` | `index.md` + `MANIFEST_w117.txt` + `numbers.json` + g0–g10 纸（随批生成） |

## §二 批1 — 判据第六层（S1 两键 + S2 一键）

### 判据谱系演进（第六层）

| 层 | 波 | 形态 | 堵住的绕过 |
|---|---|---|---|
| ①–④ | W112–W115 | 数行/去重/出处/白名单/目录对齐 | 凑数纸 / 伪造 PASS / 删控制 / 回退旧纸 |
| ⑤ | W116 | ⑨ CASES 独立锚 + ⑩ 纸↔树绑定 + ⑪ 三术语承接链 + ⑫ latest↔MANIFEST | 旧纸复制改名（M10）/ 同源削弱（M8）/ 假目录（M9）/ 浮动 HEAD |
| **⑥** | **W117** | **⑪ 全 40 位全串比对 + git 对象库外部锚；⑩ 纸 `at` ≥ BASE 提交时间；`--expect-wave` 波号钉死** | **7 位精度绕过（改第 8–40 位）/ 旧纸改标签（M10′）/ 完整伪造更大波号链（M13）** |

### 判据定义（生产写点现场渲染，静态锚定行首形态）

| 判据 | 位置 | 语义 | 必红变异 |
|---|---|---|---|
| ⑪′ 全串外部锚 | `check_index_anchors` | `TABLE_HEX_CELL` 收紧为 `^[0-9a-fA-F]{40}$`；`prev_final_evidence_tree` 必须**全 40 位**在 §五 登记表命中（不再是前 7 位前缀） | `prev` 末位改一位 ⇒ 必红（新单测；旧「2d686cc+33×0」正控改判负控） |
| ⑪″ git 对象库锚 | `check_index_anchors`（git 可用时） | `prev` 必须 `git cat-file -e <prev>^{commit}` 存在，且 `git merge-base --is-ancestor <prev> <HEAD>` 成立（CI 有全量历史；副本树无 git ⇒ NOTE 跳过不判红） | 伪造 sha（对象库不存在）⇒ 必红；指向历史中非祖先 commit ⇒ 必红 |
| ⑩′ at 内容锚 | `check_paper_binding`（git 可用时） | 纸 `at = <UTC>` 必须 ≥ BASE（index `base`）的提交时间（`git log -1 --format=%ct`）；旧纸复制即使改 wave/head/commit 三行，`at` 早于新 BASE ⇒ 必红 | W114 纸改标签后 `at` 仍为旧时刻 ⇒ 必红（新单测，tmp git 仓构造） |
| 波号钉死 | `--expect-wave N` + build.yml `CURRENT_WAVE` | CI 显式传本波号：verify-manifests 断言发现的 g6 纸波号 == N；number-reconcile 用 `--wave $CURRENT_WAVE`（不再 `latest`） | 伪造更大波号目录 ⇒ 发现器选中它但波号 ≠ CURRENT_WAVE ⇒ 必红 |
| ⑨ 常量 | `EXPECTED_SELFTEST_CASES` / `EXPECTED_SELFTEST_TOTAL` | **48/52 不变**——G10 例外 cap 自证走独立控制树（cap4 先例：pass 行入 selftest 输出、不入 CASES / 不入纸计数），避免 CASES 变更击穿历史纸 ⑤⑧⑨ | 不变（M8 已堵） |

### CI 接线（零新增 job）

| 面 | 落点 | 内容 |
|---|---|---|
| 常量 | `.github/workflows/build.yml` env | `CURRENT_WAVE: '117'`（每波随 EXPECTED_TESTS 一起维护，忘 bump ⇒ fail-closed 红） |
| verify 步 | `unit-tests` job | `verify-manifests.py --selftest-paper-latest --expect-wave "$CURRENT_WAVE"` |
| 对账步 | `unit-tests` job 末位 | `number-reconcile.py --wave "$CURRENT_WAVE" --expect-checks "$RECONCILE_CHECKS" --expect-targets "$RECONCILE_TARGETS"` |

## §三 批2 — 数字对账收口（S2 两键 + P2 一键）

| 面 | 落点 | 内容 |
|---|---|---|
| strict-source | `number-reconcile.py` | 源命中多值从 WARN 改 **FAULT（rc=2）**；同值重复去重后不算多值（正控①）；异值必红（正控②）；旧 WARN 测试改判红 + 新增同值重复正控 |
| 完整元组 | 同上 | `_hits` 多捕获组时取全组拼接（`35/119 = 29%` → `35.119.29`）；`func_cum` / `selftest_pass` 升级元组 pattern——只改百分比 / 只改分母必红 |
| 台账入 spec | `evidence/raw/w117/numbers.json` | `scanned` 增台账 target（窄 pattern 锚 W117 段专属句式，避免击中历史波 `scanned=` 值） |
| 覆盖锚 | 同上 + build.yml | `--expect-checks 6` / `--expect-targets N`：spec 检查数 / 目标总数与 CI 常量对账，漏登 target ⇒ rc=2（M12 堵口） |
| verify 指标 | `numbers.json` | 第 6 键 `verify`：源 = 绿纸 summary `rows=(\d+)`，目标 = 四件（交付件首次携带 verify 数字）——「6 指标」从文案分裂变为实现事实 |
| 负控入仓 | `number-reconcile.py --selftest` | 仓内构造临时树（同值重复 / 异值 / 漏登 / 比例篡改四形态）自跑断言 rc，外审可按纸复跑（E-117-09） |
| 文案订正 | `docs/w116-dispatch.md:92` | 「6 个指标：…verify…」→「5 个指标：…」（verify 注明 W117 起入 spec） |

## §四 批3 — 口径订正与勘误登记（P2 两键 + P3 三键）

| 面 | 落点 | 改动 |
|---|---|---|
| 层号 | `w116-dispatch.md` 标题 / 头部 / §二 / 谱系表 | 「第四层」→「第五层」（4 处） |
| 勘误条数 | `w116-acceptance.md` #12 / `handoff-20261211-wave116.md` §七 | 「8 条」→「9 条」（派单卡 §八 实有 9 行） |
| 计数 | `w116-acceptance.md` #10 | 「g0–g9」→「g0–g10」 |
| S1 分布 | `w116-dispatch.md` §二 / §三 / 台账 W116 段批1 头 | 2-3-1 → **2/2/2**（§二「S1 三键」→ 两键；§三「S1 一键」→ 两键；台账批1「S1 两键」→ 一键） |
| 注记承诺 | `w116-dispatch.md` §三 | 绿纸「head + tree」→「head + commit」 |
| 术语 | `w116-dispatch.md` §六标题 | 「推送结构与交付锚」→「推送结构与三术语承接」 |
| 制品清单指针 | `handoff-20261211-wave116.md` §九 | 如实注明工作区清单文件未落盘、外审唯一入口 = 仓内 index.md（不构成证据缺口） |
| 锁件勘误 | 本卡 §十 | w116 三纸 at 不自洽 / g4 URL / g7 分解 / g8 细节 / index 8条 / w113 旧格式纸——登记不回改 |

## §五 批4 — 治理面 + 冷启窗口修复（P3 三键 + 功能）

| 面 | 落点 | 内容 |
|---|---|---|
| G10 例外行数上限 | `scripts/arch-guard.sh` | 新增 `G10_EXCEPTION_CAPS`（`LiquidBottomTabs.kt` = 1012，登记时实测）+ `g10_cap_ok()`；`guard_violation` 例外过滤对 G10 生效——追加即红，缩短不受影响 |
| selftest case | `scripts/arch-guard-selftest.sh` | 新增**独立控制树** `run_g10_exc_control`（cap4 先例）：给 LiquidBottomTabs.kt 追加行 ⇒ G10 例外 cap 必红；CASES 48 / 抬头 52 / ⑨ 常量**均不变**（CASES 变更会击穿历史纸 ⑤⑧⑨——48 条 CASES 是 W113 以来全部纸的锚） |
| 台账登记 | `docs/06-deferred-ledger.md` W117 段 | ⓒ 条件钩子登记 LiquidBottomTabs 拆分承诺（W2U-2 出口、G10 cap 1012 锚定、触发条件 = 该文件再触顶或 core-design 余量见底、复核时点 = 每波 G10 输出）；**不开新行号**（行式登记自 W37 起停用，216/53/153/10 零动）——外审 EXT-F 要求的「有波次、有出口判据、有复核时点」由本条满足 |
| 出处说明 | 台账 W107 段 | 补一句「本波拆出 `core-chat-history`（388 行），无挂账」 |
| 口径注释 | `scripts/number-reconcile.py` docstring | 补「状态数按状态列字段计，注记中引用的历史状态字面不计入」 |
| 冷启修复 | Kotlin 7 文件（开发席） | `ActiveSessionRegistry` 就绪门（`activate` 开闸 + `settle` 兜底 + `awaitSettled`）+ `AppContainer.toolRegistryWhenReady()` + `ConversationOps.bootstrap` finally 开闸 + 工具页 suspend provider + `AppNavHost` 换线 + ActiveSessionRegistryTest 2 用例 |
| 测试基线 | `build.yml` | `EXPECTED_TESTS` 1112 → 1114（+2，ActiveSessionRegistryTest）；注释补 W117 来源 |

## §六 判据（机器输出，证据件入 `evidence/raw/w117/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578）；**43654/46000（余 2346）** | `g1_archguard_w117.txt` |
| fulltest | **1114/0/0/0**（= EXPECTED_TESTS '1114' 同笔） | `g3_fulltest_w117.txt` |
| selftest | **52/52 PASS**（独占；CASES 48 + 控制 4，另含独立控制树 g10-exc / cap4 等） | `g6_selftest_w117.txt` |
| 编译 | BUILD SUCCESSFUL + APK sha256 | `g4_build_w117.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1946） | `g2` / `g7` |
| 真机 | 冷启工具页 + plan/分支回归 + journal + tmp 0 + deviceLogTail 脱敏 | `g5_device_w117.txt` |
| CI 四字段 | W116 收尾批双 run 补登 + 正控 rc=0 / 负控 rc=1；本波主批双 run（收尾批同波补录） | `g0_ci_runs_w117.txt` |
| selftest-paper | W117 纸零 FAULT（⑨⑩⑪⑫ + ⑥层新判据在链） | `g8_selftest_paper_w117.txt` |
| 数字对账 | 6 指标 0 mismatch；`--selftest` 四形态负控全 RED | `g10_number_reconcile_w117.txt` |
| 功能占比 | 本波 13/40 = 32.5%（功能 13 / 注释 21 / 空行 6）；累计 **48/159 = 30.2%** ⚠️ | `g9_funcshare_w117.txt` |
| verify-manifests | verify rows=747（rc=0，manifests 59 份） | `verify_manifests_w117_final.txt` |

## §七 真机行使

见 `evidence/raw/w117/g5_device_w117.txt`。**冷启窗口回归**：冷启动后尽快进工具页 ⇒ 工具清单正常加载（等待引导收口，不读 default 表）；plan/分支回归 + journal 成对 0 孤儿 + tmp 0 + deviceLogTail 脱敏 2 行。不截图、整段 logcat 不回灌、端点/型号/serial/凭据不复述。

## §八 推送结构与三术语

两阶段推送：主批（脚本 + 文档 + 证据，`head = fda365d`）→ 收尾批（证据纸补 `commit = <主批 sha>`、index `code_tree` 回填、`MANIFEST_w117` 重生成、主批 tip 双 run 同波补录）。收尾批含 evidence ⇒ Build 触发 ⇒ 主批 tip run 同波登记（契约㉒ 第三分支）。**三术语**：BASE = `fda365d`（W116 最终证据树）/ 代码树 = 本波主批 commit / 最终证据树 = 本波收尾批 commit（W118 首笔承接）。本波自身 tip run 由 W118 首笔补登记。

## §九 未完成（如实）

- MCP ⛔vacuous（用户明示不测）；B7 模型侧 ⚠️（三次 tools=0，不刷尝试）；B10 真机毫秒窗口 ⚠️；注入面排他性 ⚠️；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️。
- ⑩ 执行来源认证（CI 跑 selftest + run id 绑定）→ **ⓒ 条件钩子**（EXT-E 结案条件，需流程变更待字面）；⑪ 登记表自签余量（M11）：git 锚在 CI 生效，离线副本树退回登记表对账（登记表为仓内文件的残余面如实登记）。
- D3 消费者 / D4 终点对账 ⚠️ 骨架已落另批；功能占比累计 **48/159 = 30.2%** ⚠️（≥70% 未达，呈字面）。
- ≥70% 累计口径 / policy.yaml 格式 / A5 / CPM / 会话列表 UI / 隐私重写 / 锁件回改追认 / tip 三选项终局 / 销账三件套 / UI 大改具名波号 ⛔/⚠️ 待字面；**本波新增呈请**：两阶段推送偏离追认（`new.md`「单笔 push 最干净」是否由后续字面覆盖，连续三波偏离）。
- w116 锁件内偏差（§十）只登记不重出。

## §十 勘误登记（w116 锁件不重出）

| # | 锁件 | 偏差 | 处置 |
|---|---|---|---|
| 1 | `evidence/raw/w116/verify_manifests_w116_final.txt` | `at=15:06Z` 晚于所在提交 `fda365d`（15:01:28Z）5 分钟、晚于纸内工具输出 ts 7 分钟 | 不回改；本波纸 at 取工具输出 ts |
| 2 | `evidence/raw/w116/g0_ci_runs_w116.txt` | `at=14:42Z` 早于附表 run 创建（14:54:59Z）13 分钟 | 不回改；本波追加内容时同步更新 at |
| 3 | `evidence/raw/w116/g8_selftest_paper_w116.txt` | `at=14:50Z` 早于收尾批改本纸（15:01）11 分钟 | 不回改；同上 |
| 4 | `evidence/raw/w116/g4_build_w116.txt` | 公网 Gradle 文档 URL 被脱敏吞成 `http<workspace>`（同波 g3 保留完整 URL） | 不回改；脱敏口径 = 只替换本机路径/代理 |
| 5 | `evidence/raw/w116/g7_secretgate_w116.txt` | scanned 分解「脚本 4 / 治理物 3 / evidence 14」= 21 ≠ 新增 20 件（实为 2/3/15） | 不回改；勘误登记 |
| 6 | `evidence/raw/w116/g8_selftest_paper_w116.txt` | M10 变异描述（「双红」）与实跑（三 FAULT）细节不一致 | 不回改；结论同 |
| 7 | `evidence/raw/w116/index.md` ② | 勘误登记列 ①–⑧ 共 8 条，漏第 ⑨ 条（APK sha256） | 不回改；本波各交付件统一 9 条 |
| 8 | `evidence/raw/w116/index.md` ① | 表格「代码树」行在收尾批回填后仍为占位描述 | 不回改；机器字段已具体，以机器字段为准 |
| 9 | `evidence/raw/w113/g6_selftest_w113.txt` | 旧格式纸（无 wave 自指行），新判据 ⑩ 判 6 条 FAULT 属预期 | 不回改；本行登记防误判 |