# W118 派单卡 — 判据射程与终态自洽收口波（四份 W117 回执聚合 + ⑩″/⑬ 双锚 + expect-wave 全局钉波 + 覆盖面指纹锚 + 冷启沙箱页门闩）

> 基线 `c645a9a`（W117 收尾批**真 tip = 最终证据树**，Build `48935124022` + Secret `48935123970` 双 success，2026-12-12T05:14:31Z）。
> **成批收口波**：四份 W117 回执按「模块 × 失效模式 × 影响面」去重聚合（原始 29 条 → 9 键，S1=4 ⇒ 全幅批）+ 契约㉒ 首笔补登 + 判据第七层（⑩″ 纸 at 时间线锚 / ⑬ 静默控制纸面锚 / expect-wave 钉进 index 锚 / 覆盖面指纹锚）+ 占位符 fail-closed 扫描 + 冷启沙箱文件页门闩（Kotlin）；一批 = 一套证据链 + 一个台账段（段 92 → 93）+ 一次外审（index.md 五段形态）。

## §〇 用户输入 → 执行对账 + 常驻八件（权威面，四处一致：本表 = 验收物 §二 = 交接 §五 = 台账 W118 段）

| # | 用户输入（字面） | 执行 |
|---|---|---|
| 1 | 「读取记忆及上波 handoff 交接文档」 | 读 `docs/handoff-20261211-wave117.md`、`docs/06-deferred-ledger.md` W117 段、`docs/w117-dispatch.md` §E-POOL |
| 2 | 「现在继续以新方式进行」 | 成批波形态：四份回执 E-POOL 去重聚合（保留来源署名、CONFLICT 单列、主理席裁决）+ 一批一段一审 + index.md 五段 |
| 3 | 四份 W117 深度审查报告 | 全读 → 原始 29 条 → E-POOL 9 键 → 逐条收口（见 §E-POOL） |
| 4 | 「MCP暂不测试」 | ⛔vacuous（按指令） |
| 5 | 「老规矩进行本地功能 adb 调试（工作空间里编译工具）」 | android-verify-loop 老方法；工作空间绝对路径 adb；deviceLogTail 脱敏回灌、不截图、不回灌整段 logcat |
| 6 | 「老规矩推仓库及 CI 构建」 | 两阶段推送（主批 + 收尾批，见 §八）+ CI 四字段公开 API 实取（见 §六） |
| 7 | 「收尾契约验收物按照新方式」 | index.md 五段 + BASE / 代码树 / 最终证据树三术语 |
| 8 | 方向 2「新额度功能代码占比 ≥70%」 | 本波冷启沙箱页门闩为功能行（代码 / 注释分列，见 g9 纸）；累计 **61/200 = 30.5%** ⚠️ 如实登记；核算周期 / 截止波 / 未达标补救 **呈字面、不代裁** |

**常驻八件表**

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **43695/46000（余 2305）**；本波 Kotlin 冷启沙箱页修复净增 41 行（功能 13 / 注释 26 / 空行 2）；LINE_CAPS 22 条 + G10 例外表 1 张（两表口径见 §七）与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W117 收尾批真 tip `c645a9a0` 双 run `48935124022`（Build，五 job 全 success）/ `48935123970`（Secret）本波首笔补登（40hex）；本波 tip 由 W119 首笔补登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | **本波升级为判据第七层**：⑩″ 纸 at ≥ 纸内最晚工具 ts；⑬ 静默控制 OK 行纸面锚；expect-wave 钉进 index 锚；覆盖面指纹锚 | 见 §二 |
| 7 | 方向 2 剩余口径 | 呈字面、不代裁 | 本波功能 13 行 / 净增 41 行；累计 **61/200 = 30.5%** ⚠️；周期 / 截止波 / 补救 / 是否违约未裁 |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 未动（冷启沙箱页修复为缺陷收口，非 UI 改版） |

## §E-POOL — 四份 W117 回执 → 去重聚合 → 水位 → 档位 → 裁决

**来源**：EXT-I《W117深度审查报告_判据第六层射程与终态自洽》/ EXT-I-2《W117深度审查_判据精度与对账覆盖收口波_呈主理人》/ EXT-J《W117审查报告_20261212》/ EXT-K《W117cop》（CONDITIONAL PASS）。

**去重结果：原始 29 条（按四件自述条目累计）→ 9 键**（S1=4 / S2=3 / P3=2；来源覆盖 4/4 ⇒ S1≥2 ⇒ **全幅执行批**）。

| 键 | 来源 | 严重度 | 失效模式 | 影响面 | 处置 |
|---|---|---|---|---|---|
| E-118-01 权威交付件两处裸占位字面（大写下划线形态：功能占比数字格 ×1 + sha 占位 ×1）+ 6 指标对账对无数字格子无感 | EXT-I S2-3 / EXT-I-2 P1-1 | S1 | 权威面占位符残留 + 机器判据盲区 | 交付口径 | 批0：dispatch 占位符回填 `48/159 = 30.2%`；index 占位符锁件勘误登记；⑭ 占位符 fail-closed 扫描（verify-manifests ⑭：交付件含大写下划线占位字面 ⇒ rc=2） |
| E-118-02 latest 发现器三处未统一钉波：`--expect-wave` 只钉 selftest-paper，`check_index_anchors` / ⑫ 仍 `_latest_wave_dir` 浮动（M13′ 完整伪造 w120 链时 index 锚被拖走） | EXT-I S2-1 / EXT-I-2 P2-4 | S1 | 部分入口钉死、部分浮动 | 终态凭据射程 | 批1b：`expect_wave` 参数传入 `check_index_anchors`（按波号取目录，指定波缺 index ⇒ fail-closed）；不传时保留旧口径（离线复核） |
| E-118-03 覆盖锚只钉数量不钉位置（M12′）：等数量换靶 rc=0，被改坏的数字不再被任何 target 检查 | EXT-I S1-2 | S1 | 覆盖锚可被等量换靶绕过 | 判据有效性 | 批1c：`--expect-spec-sha` 覆盖面指纹锚（(key, file) 目标对集合 sha256；换靶必红）；`--selftest` 增换靶负控形态（六→八形态） |
| E-118-04 冷启修复只覆盖工具清单页：`sandboxRoot` 读口仍无门闩，冷启 bootstrap 挂起期间进文件页读 `default` 根并固化整个 VM 生命周期 | EXT-I-2 P1-2 / EXT-I P3-1（合并） | S1 | 冷启射程只到一半 | 功能 | 批1a：`activeSandboxRootWhenReady()`（同 `toolRegistryWhenReady` 门闩）+ `SandboxFilesViewModel` suspend provider + JVM 门闩契约 2 用例 + 真机「冷启后立刻进文件页」区分度正控（本波 g5） |
| E-118-05 g10-exc 静默 OK 无判据察觉被删（V9 实测：删 `run_g10_exc_control` 调用 ⇒ CASES 48、纸 52/52、全链零 FAULT） | EXT-I-2 P2-1 | S2 | 静默控制无正向对账 | 判据有效性 | 批1d：⑬ g6 纸静默控制 OK 行锚（`SILENT_CONTROL_OK_LINES` 清单常量；纸缺行 ⇒ FAULT）+ 正/负单测 |
| E-118-06 at 时间线第三次同型复发（W116 终态绿纸 / W117 g0 / W117 终态绿纸），且本波自定纪律即破 | EXT-I S2-2 / EXT-I-2 P2-3 | S2 | 追加内容不更新 at | 证据可复核性 | 批1d：⑩″ 纸 at ≥ 纸内最晚工具 ts（机械对账）+ 本波纸 at 纪律（at = 最后修改时刻）+ w117 三纸锁件勘误登记 |
| E-118-07 离线复跑判据降级未标注（⑩′/⑪″ git 条件射程、NOTE 跳过被写成「零 FAULT」；单测 git 依赖 118/119 假红） | EXT-I S2-4/S2-5 / EXT-I-2 P2-2 | S2 | 宣称强度 > 场景强度 | 判据有效性 | 批1d：test_w86 显式 SKIP（离线跳过可见、非假红）；g8 纸 note + 验收物四态表标注「CI/git 可用时」限定；verify 输出 NOTE 保留 |
| E-118-08 措辞口径分裂（「四形态」vs 六形态、LINE_CAPS 23 vs 22 条、验收物 #2 窄 pattern 描述）+ 无尾换行 | EXT-I-2 P3 | P3 | 文字计数分裂 | 交付口径 | 批3：W118 交付件统一措辞（22 条 LINE_CAPS + 1 张 G10 例外表）；w117 锁件措辞偏差勘误登记；本波交付件带尾换行 |
| E-118-09 g7 纸两行 note 自相矛盾（「终值待取定」vs 已给 1946） | EXT-I P3-2 | P3 | 证据纸内部矛盾 | 证据可复核性 | 批3：w117 g7 锁件勘误登记；本波 g7 纸单值纪律 |

**CONFLICT（1 处，主理席裁决留痕）**：EXT-I/EXT-I-2 判「⑩′/⑪′ 同源自声明绕过 = S1（要求引入仓外不可伪造真值：run id 绑定 / 波次↔sha 只读清单）」vs EXT-J/EXT-K 判「attestation 未闭环 = P1 但已如实 ⓒ 登记，可条件通过」。**裁决：维持 W117 ⓒ 口径**——⑩ 执行来源认证（CI selftest attestation + run id 绑定，+~26min/次）属流程变更，待用户字面；本波不宣称 ⑩ 已是执行来源验证。可机器化的子集本波落地：⑩″ 时间线锚（at ≥ 纸内 ts）+ ⑬ 静默控制纸面锚 + expect-wave 钉波 + 覆盖面指纹锚；「✅ 必红 / 全链零 FAULT」措辞在验收物与 g8 纸统一降级为「声明绑定 + 条件成立时必红（git 可用时）」。

**待字面（不代裁，呈请用户）**：① ≥70% 累计口径（连续五波：61/200 = 30.5% ⚠️）；② 两阶段推送偏离 `new.md`「单笔 push 最干净」追认（连续四波）；③ ⑩ CI 执行来源认证（CONFLICT 裁决如上）；④ policy.yaml 格式；⑤ E-POOL CONFLICT 清单化呈报机制（EXT-K 四波延续建议）；⑥ 功能占比 ⚠️ 解除条件（EXT-J 建议）；⑦ LiquidBottomTabs 拆分排期（EXT-K 建议，ⓒ 已登记）；⑧ 判据基建转功能主线节奏（EXT-K §四.5 建议）。

**水位 → 档位**：S1 键 4 条（≥2）⇒ 全幅批；S1 全部落在批 0/1，S2 落批 1，P3 落批 3。

## §一 批0 — 契约㉒ 首笔 + 占位符回填（S1 一键 + 义务件）

| 面 | 落点 | 内容 |
|---|---|---|
| 契约㉒ | `docs/w105-dispatch.md` §五 | 补 2 行：`48935124022`（Build，五 job 全 success）/ `48935123970`（Secret scan）@ `c645a9a0c009a20caec58082c12264f7db3d37fe`（40 位 hex，公开 API 实取 completed/success/push，created 2026-12-12T05:14:31Z） |
| 契约㉒ | `docs/w111-dispatch.md` §五注 | 追加【W118 补登】句 |
| 占位符① | `docs/w117-dispatch.md:164` | 大写下划线占位字面 → `48/159 = 30.2%`（docs 非锁件，可直接订正；勘误登记见 §十，不复述原串） |
| 占位符② | `evidence/raw/w117/index.md:94` | 锁件不回改；勘误登记见 §十 |
| 承接 | `evidence/raw/w118/index.md` ① | 四机器字段：`base = c645a9a0c009a20caec58082c12264f7db3d37fe` / `code_tree = pending` / `final_evidence_tree = pending` / `prev_final_evidence_tree = c645a9a0c009a20caec58082c12264f7db3d37fe` |
| 证据目录 | `evidence/raw/w118/` | `index.md` + `MANIFEST_w118.txt` + `numbers.json` + g0–g10 纸（随批生成） |

## §二 批1 — 判据第七层（S1 三键 + S2 三键）

### 判据谱系演进（第七层）

| 层 | 波 | 形态 | 堵住的绕过 |
|---|---|---|---|
| ①–④ | W112–W115 | 数行/去重/出处/白名单/目录对齐 | 凑数纸 / 伪造 PASS / 删控制 / 回退旧纸 |
| ⑤ | W116 | ⑨ CASES 独立锚 + ⑩ 纸↔树绑定 + ⑪ 三术语承接链 + ⑫ latest↔MANIFEST | 旧纸复制改名（M10）/ 同源削弱（M8）/ 假目录（M9）/ 浮动 HEAD |
| ⑥ | W117 | ⑪ 全 40 位 + git 对象库锚；⑩′ at ≥ BASE 提交时间；`--expect-wave` 波号钉死 | 7 位精度绕过 / 旧纸改标签（M10′）/ 完整伪造更大波号链（M13） |
| **⑦** | **W118** | **⑩″ 纸 at ≥ 纸内最晚工具 ts；⑬ 静默控制 OK 行纸面锚；expect-wave 钉进 index 锚；`--expect-spec-sha` 覆盖面指纹锚；⑭ 交付件占位符 fail-closed 扫描** | **追加内容不更新 at（V 三发）/ 删静默控制零判据（V9）/ 等量换靶（M13′）/ 无数字占位符逃过对账** |

### 判据定义（生产写点现场渲染，静态锚定行首形态）

| 判据 | 位置 | 语义 | 必红变异 |
|---|---|---|---|
| ⑩″ at 时间线锚 | `check_paper_binding`（latest 路径） | 纸 `at`（分钟精度）必须 ≥ 纸内**其余行**最晚时间戳（`PAPER_BODY_TS`，同按分钟截断）——追加内容不更新 at 的三次实锤形态机械抓 | 纸内含 `created 2026-12-12T05:08:07Z` 而 at=前日 ⇒ 必红（新单测） |
| ⑬ 静默控制纸面锚 | `check_paper_binding`（latest 路径） | g6 纸必须含 `SILENT_CONTROL_OK_LINES` 清单每条 OK 行（g10-exc：`^\s*OK\s+G10\s+例外行数上限`）；清单空 = vacuous ⇒ 也 FAULT | 删 `run_g10_exc_control` 调用 ⇒ 下一波纸缺行 ⇒ 必红（新单测） |
| expect-wave 钉 index 锚 | `check_index_anchors(root, expect_wave)` | expect_wave 给定时按 `w<N>` 取 index 目录（指定波缺目录 ⇒ fail-closed）；不传保留 `_latest_wave_dir` 旧口径 | 伪造 w120 假链 + `--expect-wave 116` ⇒ index 锚仍查 w116，不被拖走（新单测 ×3） |
| 覆盖面指纹锚 | `number-reconcile.py --expect-spec-sha` | spec 全部 `(key, file)` 目标对集合 sha256 与 CI 常量 `RECONCILE_SPEC_SHA` 对账（pattern 不进指纹——微调正则不算漂移）；等数量换靶必红 | 换靶（同数量改 file）⇒ 指纹不符 rc=2（--selftest 负控形态） |
| ⑭ 占位符扫描 | `verify-manifests.py`（latest 路径） | 最新波 index.md + 四交付件扫大写下划线占位字面（`*_PLACEHOLDER` / 大写 `*_SHA` / 大写 `PENDING` 三族，allowlist = 已知合法 CI 常量名），命中 ⇒ rc=2 | 纸内含大写下划线占位字面 ⇒ 必红（新单测 ×2；本交付件不复述原串） |
| ⑨ 常量 | `EXPECTED_SELFTEST_CASES` / `EXPECTED_SELFTEST_TOTAL` | **48/52 不变** | 不变（M8 已堵） |

### CI 接线（零新增 job）

| 面 | 落点 | 内容 |
|---|---|---|
| 常量 | `.github/workflows/build.yml` env | `CURRENT_WAVE: '118'` / `RECONCILE_CHECKS: '6'` / `RECONCILE_TARGETS: '30'` / `RECONCILE_SPEC_SHA: '<w118 spec 指纹>'`（每波随 EXPECTED_TESTS 维护，忘 bump ⇒ fail-closed 红） |
| verify 步 | `unit-tests` job | `verify-manifests.py --selftest-paper-latest --expect-wave "$CURRENT_WAVE"`（⑩″⑬⑭ 随此步生效） |
| 对账步 | `unit-tests` job 末位 | `number-reconcile.py --wave "$CURRENT_WAVE" --expect-checks "$RECONCILE_CHECKS" --expect-targets "$RECONCILE_TARGETS" --expect-spec-sha "$RECONCILE_SPEC_SHA"` |

## §三 批1a — 冷启沙箱文件页门闩（S1 一键 + 功能）

| 面 | 落点 | 内容 |
|---|---|---|
| 门闩读口 | `core-data/.../AppContainer.kt` | 新增 `suspend fun activeSandboxRootWhenReady()`（`awaitSettled()` 后 `activeSandboxRoot()`，与 `toolRegistryWhenReady` 同一门闩） |
| VM 改造 | `feature-tools/.../SandboxFiles.kt` | `SandboxFilesViewModel(root: File)` → `sandboxRoot: suspend () -> File`；`refresh()` 协程体内解析根（失败降级 READ；CancellationException 前置重抛）；`root` 改 `@Volatile` 字段（解析前 `sandbox-pending` 兜底） |
| 接线 | `feature-tools/.../ToolsGraph.kt` + `app/.../AppNavHost.kt` | `sandboxRoot: suspend () -> File`；`sandboxRoot = container::activeSandboxRootWhenReady` |
| JVM 判据 | `feature-tools/src/test/.../SandboxGateTest.kt` | 2 用例：门闩未开取根 0 次进入（判别性负控——区分「没读到」与「读了 default」）/ 门闩开恰 1 次且值正确（正控） |
| 真机 | g5 纸 | 冷启后立刻进沙箱文件页区分度正控（`default` 沙箱写探针 → 冷启 → 文件页不得显示探针；rotate / 分支回归 + 14 工具页 + journal 成对 + 装机 sha256 比对） |
| 测试基线 | `build.yml` | `EXPECTED_TESTS` 1114 → 1116（+2，SandboxGateTest）；注释补 W118 来源 |

## §四 批3 — 口径统一与勘误登记（P3 两键）

| 面 | 落点 | 改动 |
|---|---|---|
| 措辞统一 | 本卡 / 验收物 / 交接 / index | 「LINE_CAPS 22 条 + G10 例外表 1 张（两表分列）」；「number-reconcile --selftest 八形态」；W118 交付件全部带尾换行 |
| 锁件勘误 | 本卡 §十 | w117 index 占位字面 / w117 三纸 at / w117 g7 note 自相矛盾 / w117 措辞四形态·LINE_CAPS 23——登记不回改 |

## §五 判据（机器输出，证据件入 `evidence/raw/w118/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578）；**43695/46000（余 2305）** | `g1_archguard_w118.txt` |
| fulltest | **1116/0/0/0**（= EXPECTED_TESTS '1116' 同笔；22 模块 + 2 豁免） | `g3_fulltest_w118.txt` |
| selftest | **52/52 PASS**（独占；CASES 48 + 控制 4；g10-exc 静默 OK 在链 = ⑬ 锚正控） | `g6_selftest_w118.txt` |
| 编译 | BUILD SUCCESSFUL + APK sha256 `5f5cac1a…7b3e`（70111220 B） | `g4_build_w118.txt` |
| w55 / w46 | rc=0（23/14/11）/ 三路 0（scanned=1965） | `g2` / `g7` |
| 真机 | 冷启沙箱文件页区分度正控（default 探针不复显）+ 14 工具 + rotate / 分支回归 + journal 成对 + 装机 sha256 比对 + deviceLogTail 脱敏 | `g5_device_w118.txt` |
| CI 四字段 | W117 收尾批双 run 补登（40hex）+ 正控 rc=0 / 负控 rc=1；W118 主批双 run 收尾批同波补录 | `g0_ci_runs_w118.txt` |
| selftest-paper | W118 纸零 FAULT（⑦层判据在链；离线 NOTE 降级如实登记） | `g8_selftest_paper_w118.txt` |
| 数字对账 | 6 指标 0 mismatch；`--selftest` 八形态全 PASS；W117 锁定 spec 回归 rc=0 | `g10_number_reconcile_w118.txt` |
| 功能占比 | 本波 13/41 = 31.7%；累计 **61/200 = 30.5%** ⚠️ | `g9_funcshare_w118.txt` |
| verify-manifests | verify rows=760（rc=0，manifests 60 份） | `verify_manifests_w118_final.txt` |

## §六 真机行使

见 `evidence/raw/w118/g5_device_w118.txt`。**冷启沙箱文件页区分度正控**（本波新增，外审 P1 收口）：`default` 沙箱 run-as 写探针 → force-stop 冷启 → 立刻进文件页 ⇒ 页面不得显示探针（门闩在链；修复前形态 = 显示探针）。判别性说明：探针在 `default` 沙箱、判据看「探针是否复显」⇒ 时序无关（门闩开得快慢都不影响判别）。另跑 14 工具页 / rotate / 分支回归 + journal 成对 0 孤儿 + tmp 0 + 装机 sha256 比对 + deviceLogTail 脱敏 2 行。不截图、整段 logcat 不回灌、端点/型号/serial/凭据不复述。

## §七 两表口径（措辞统一）

LINE_CAPS **22 条**（各模块「单文件|模块」双上限）与 caps 锚 `294e1578` 一字未动；`G10_EXCEPTION_CAPS` 是**独立的例外行数上限表**（现役 1 条：LiquidBottomTabs.kt=1012），两表分列、不合并计数——「LINE_CAPS 23 条」是 W117 派单卡 §五 的措辞偏差（勘误登记见 §十）。

## §八 推送结构与三术语

两阶段推送：主批（脚本 + 文档 + 证据，`head = c645a9a0`）→ 收尾批（证据纸补 `commit = <主批 sha>`、index `code_tree` 回填、`MANIFEST_w118` 重生成、主批 tip 双 run 同波补录、绿纸终态重生成）。收尾批含 evidence ⇒ Build 触发 ⇒ 主批 tip run 同波登记（契约㉒ 第三分支）。**三术语**：BASE = `c645a9a0`（W117 最终证据树）/ 代码树 = 本波主批 commit / 最终证据树 = 本波收尾批 commit（由 W119 首笔在 index `prev_final_evidence_tree` 承接）。与用户 `new.md`「单笔 push 最干净」的偏离连续第四波，**呈请字面追认**（不代裁）。本波自身 tip run 由 W119 首笔补登记。

## §九 未完成（如实）

- MCP ⛔vacuous（用户明示不测）；B7 模型侧 ⚠️（三次 tools=0，不刷尝试）；B10 真机毫秒窗口 ⚠️；注入面排他性 ⚠️；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️。
- ⑩ 执行来源认证（CI 跑 selftest + run id 绑定）→ **ⓒ 条件钩子**（EXT-I/EXT-J 方向裁决请求，CONFLICT 裁决见 §E-POOL）；⑪ 登记表自签余量（M11）：git 锚在 CI 生效，离线副本树退回登记表对账（如实登记 ⓒ）。
- 冷启门闩为**一次性全局闸**（进程冷启后永久开闸）：rotate / branch 期间无二次门闩——B8 语义下 activate 同刻拨指针、窗口不成立（推演见交接 §三），登记 P3 观察不修。
- D3 消费者 / D4 终点对账 ⚠️ 骨架已落另批；功能占比累计 **61/200 = 30.5%** ⚠️（≥70% 未达，呈字面）。
- ≥70% 累计口径 / policy.yaml 格式 / A5 / CPM / 会话列表 UI / 隐私重写 / 锁件回改追认 / tip 三选项终局 / 销账三件套 / UI 大改具名波号 ⛔/⚠️ 待字面；**本波新增呈请**：两阶段推送追认（连续四波）、E-POOL CONFLICT 清单化机制、功能占比 ⚠️ 解除条件、LiquidBottomTabs 拆分排期、判据基建转功能主线节奏。
- w117 锁件内偏差（§十）只登记不重出。

## §十 勘误登记（w117 锁件不重出）

| # | 锁件 | 偏差 | 处置 |
|---|---|---|---|
| 1 | `evidence/raw/w117/index.md:94` | ④ 边界声明 ② 内残留大写 sha 占位字面（应为主批 `bb5f7772…`；同件第 11 行机器字段已具值） | 不回改；本行登记 |
| 2 | `evidence/raw/w117/g0_ci_runs_w117.txt` | `at=2026-12-11T17:55Z` 早于收尾批追加的主批 run created（2026-12-12T05:08:07Z）约 11 小时（本波自定「追加内容同步更新 at」纪律即破） | 不回改；本行登记；本波 g0 纸 at 取最后修改时刻 |
| 3 | `evidence/raw/w117/verify_manifests_w117_final.txt` | `at=2026-12-12T05:20Z` 晚于所在提交（05:14:21Z）约 6 分钟、晚于纸内工具 ts（05:12:15Z）约 8 分钟（W116 勘误 #1 同型第三次复发） | 不回改；本行登记；本波绿纸 at 取工具输出 ts |
| 4 | `evidence/raw/w117/g7_secretgate_w117.txt` | 两行 note 自相矛盾（第 8 行「终值待全部证据件落盘后取定」vs 第 11 行已给终值 1946） | 不回改；本波 g7 纸单值纪律 |
| 5 | `docs/w117-dispatch.md` §三/§六 | 「四形态」实为六形态（number-reconcile --selftest 六 run_case）；§五「LINE_CAPS 23 条」实为 22 条 LINE_CAPS + 1 张 G10 例外表 | docs 非锁件已订正（占位符回填同笔）；口径以 W118 交付件两表分列表述为准 |

## §十一 复核命令清单（外审按纸可复跑）

```bash
python3 scripts/verify-manifests.py --selftest-paper-latest --expect-wave 118
python3 scripts/number-reconcile.py --wave 118 --expect-checks 6 --expect-targets 30 --expect-spec-sha <RECONCILE_SPEC_SHA>
python3 scripts/number-reconcile.py --selftest          # 八形态
python3 scripts/register_late_anchor.py --check-runs evidence/raw/w118/g0_ci_runs_w118.txt
python3 -m unittest discover -s scripts/tests -p 'test_*.py'   # 130 条（带 git 全绿；离线 1 SKIP）
python3 scripts/number-reconcile.py --wave 117 --root <W117 基线树>   # 6/30/0/0 rc=0
# 负控（已由单测兑现）：⑩″ at 早于纸内 ts / ⑬ 删 OK 行 / M13′ 假 w120 链 + expect-wave
#                        / 等量换靶 + --expect-spec-sha / ⑭ 占位符字面
```
