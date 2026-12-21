# W105 派单与执行记录 — ⓓ 翻案状态词订正 + 收尾链修补（批A 纯文档零行为）

> **性质**：本波执行记录。用户字面：「读取记忆及上波 handoff 交接文档，继续按照计划修复遗留问题……读审查人报告，深度分析并裁决分歧及方向；我们的方向：1. ⓓ 翻案，目标六面 = B（持久化 + 注入走压缩摘要 + host 核验）+ C（可展开 + 关键路径）+ 分支隔离；W103「已裁 A」三处状态词一并订正，A 内容仍保留为底座，六面缺口不销账、不写成通过。2. 行位：43500 不解冻，正确做法应当是拆分；批准一次结构专波，允许按实测差额拆分 core-chat-state / 微调模块 cap……按 W101 口径先清理再按实测修订，不按估算一次抬。3. 六面分四批……不要求一波全绿；分支隔离本波只给规则值，branch() 生产入口与分支 UI 可另挂；MCP 暂不测试；不要为 KPI 仓促；改完本地编译 + adb 真机调试；真机没问题推仓库 + CI；收尾契约验收物老规矩；交外审制品清单……任务停于此，交外部团队审查」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**。仍待字面（呈用户、不代裁）：tip run 递归死结闭环方式、销账三件套是否开专门构造波、隐私历史重写三选项、分支隔离新语义、g6 head↔树绑定截止波、方向2 剩余口径（cap 微调 / 腾行用途 / 六面开波条件）——【W108 订正】原抬头只列「两件」，与 W107 起六件统一表及方向2 挂账不符；权威面见 `docs/w108-dispatch.md` §〇 七件表。

## 〇、用户输入 → 执行对账 + 总裁待决事项常驻清单

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 四份外审件 | 全读；四份分歧逐条回源码/脚本/证据件核实（方案席独立裁决，主理人自检证伪） | ✅ |
| 2 | 深度分析并裁决分歧及方向 | §二 九争点三态裁决：6 项已被用户三方向覆盖/保留待字面；真裁 P1-2 采「降级措辞不改判据脚本」 | ✅ |
| 3 | ⓓ 翻案 + 三处状态词订正 | 三主处 + 五附带处翻案为「目标 B+C+分支隔离，A 底座保留，缺口⛔不销账」；A 内容保留 | ✅ |
| 4 | 43500 不解冻 / 结构专波 | 43500 冻结不动；本波不拆、顺延（净增≤0 无行位、用户本令「勿为 KPI 仓促」）。【W106 订正】原「主理人实测证伪（三文件 internal 跨模块不可见 + 清理≈0 + 收益为零）」只证伪方案席一个具体拆法（`ManualCompress`+`ChatHistoryMapper`+`StreamFlushBuffer` 424 行搬新模块），**不外推为拆分整体不可行**——internal→public 化是 W66/W87/W95 拆包必经（`01-architecture.md:140` 在册）；「收益为零」以「六面顺延」为前提属循环论证。用户方向2「批准一次结构专波」授权仍在，本波不拆=执行暂缓，非方向撤销 | ⚠️（实测暂缓、授权仍在、待用户确认方向终态）/ 顺延（执行） |
| 5 | 六面分四批 / 不要求一波全绿 | 四批落点已定；净增≤0 下无行位，批1–4 顺延（未开工、非「维持现状」），不制造空接口 vacuous 判据 | ✅（规划）/ 顺延（执行） |
| 6 | MCP 暂不测试 | 未测；⛔vacuous | ✅（按指令） |
| 7 | 本地编译 → 真机 adb → 推仓库 + CI | 编译 BUILD SUCCESSFUL；真机 journal 392→394 正控；已推送，`dc39eb5` CI 双绿（Build `48081922462` / Secret `48081922542`，14:29Z） | ✅（已推送双绿） |
| 8 | 收尾契约 + 外审制品清单 | 四处数字相等；清单落工作区根 `W105_外审制品清单.md`（不入库） | ✅（已收尾） |

**总裁待决事项常驻清单**（W105 收敛后；【W106 订正】本表为四载体统一权威面，验收物 §二.1 / 交接 §五 / 台账 W105 段均须与本表逐件对齐，隐私重写不得静默蒸发）：

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数上限 43500 冻结 | 用户本波明示不解冻 | 全仓 43463/43500（余 37 不结转）；结构专波本波不拆、顺延 |
| 2 | tip run 递归死结闭环方式 | 呈用户字面、不代裁 | 三选项（收尾批不推送 / 机器自动回填 / 维持逐波补登记）仍待用户字面；本波自身 tip 由 W106 首笔按契约㉒ 分支补登（已兑现，见 §五） |
| 3 | 销账三件套是否开专门构造波 | 呈用户字面、不代裁 | 维持挂账，本波不开专门构造波 |
| 4 | 隐私历史重写 | 待用户三选项裁决、不代裁 | 三选项（维持不重写 / filter-repo 双替换 / 只清高危项）仍未裁决，本波不动、不 force-push；备份已就位 |

## 一、一句话

W105 把用户三方向落成可执行裁决：ⓓ 状态词翻案（三主处 + 五附带处）与 W104 收尾链修补（tip 双 run 补登 + 状态回填 + 口径统一 + g6 名实降级）以纯文档零行为完成；六面生产代码与结构专波经主理人实测证伪（清理可安全回收≈0、internal 跨模块不可见、拆分收益为零）在 43500 冻结下顺延，不制造空接口；全闸门 + 编译 + 真机回归通过。生产 Kotlin 零差。

## 二、四份外审分歧三态裁决（九争点）

| 争点 | 裁决三态 |
|---|---|
| ⓓ 六面方向 | 用户方向1 已裁 B+C+分支隔离翻案；四份「不代裁」立场过期，只落差措（§〇 #3） |
| P1-1 收尾链 / tip 双 run | 采 P1 定性；按「维持逐波补登记」首笔补双行（本波已执行）；死结三选项终局仍待字面 |
| P1-2 g6 射程 / 名实 | 仍待字面，本波采「降级措辞、不接 CI、不改判据脚本」；ⓒ 部分兑现 |
| 证据 head 时点 | 采「提交前干净生产树生成、随本笔入仓」，改表述 |
| selftest-paper 47/48 | 【W105 时点动作，已回退】双写口径统一（w103 旧纸 47/47 + w104 新纸 48/48）；W106 起按各自时点，w103 纸 47/47、w104 纸 48/48，非终态双写 |
| 隐私重写 | 用户方向覆盖=本波不做；分级表列为裁决前准备 |
| 冷启窗口 P2 | 用户方向覆盖=顺延，不重裁 |
| MCP 不测 / branch UI 另挂 | 用户方向3 覆盖，不重裁 |
| 销账三件套开波 | 仍待字面，不代裁，不进本波 |

## 三、代码与文档落点（0 Kotlin 行、0 判据脚本改动）

| 面 | 文件 | 改动 |
|---|---|---|
| ⓓ 翻案 | `docs/w103-dispatch.md`、`docs/06-deferred-ledger.md`、`docs/analysis/w103-acceptance.md`、`docs/analysis/w104-acceptance.md`、`docs/handoff-20261208-wave104.md` | 三主处 + 五附带处状态词翻案，带订正痕迹、旧值留痕 |
| 收尾链 | `docs/w104-dispatch.md`、`docs/analysis/w104-acceptance.md` | tip 双 run 补登、状态回填、口径统一、g6 降级 |
| 本波交付物 | `docs/w105-dispatch.md`（本件）、`docs/analysis/w105-acceptance.md`、`docs/handoff-20261208-wave105.md` | 派单 / 验收 / 交接（【W106 订正】原笔误 `20261209` → 实际 `20261208`） |
| 证据 | `evidence/raw/w105/*.txt`（9 件）+ `MANIFEST_w105.txt` | g0 双 run / g1 arch / g2 w55 / g3 fulltest / g4 build / g5 真机 / g6 selftest / g7 门禁 / verify 绿纸 |

## 四、判据（机器输出，证据件见 `evidence/raw/w105/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；21 模块；43463/43500 | `g1_archguard_w105.txt` |
| w55 | 22/14/11 rc=0 | `g2_w55_w105.txt` |
| fulltest | 1076/0/0/0 rc=0（独占复跑） | `g3_fulltest_w105.txt` |
| 本地编译 | BUILD SUCCESSFUL（396 tasks up-to-date） | `g4_build_w105.txt` |
| 真机 | 冷启发送正控，journal 392→394，诊断尾 auto_compact=noop below_trigger | `g5_device_w105.txt` |
| selftest | 48/48 PASS（773s，独占）rc=0 | `g6_selftest_w105.txt` |
| w46 隐私门禁 | 三路 0 rc=0 | `g7_secretgate_w105.txt` |
| verify-manifests | 47/622/621 rc=0；selftest-paper 正控 w104 纸 48/48 | `verify_manifests_w105_final.txt` |
| CI 四字段 | W104 tip 双 run `48055159413` Build + `48055159574` Secret 四字段实取补登 | `g0_ci_runs_w105.txt` |

## 五、CI 四字段（权威登记面）

| run id | 类型 | head | 说明 |
|---|---|---|---|
| `48004382884` | Secret scan | `3ddcbd83ea4f43ec6504b178eb02e8eb1eee5e77` | W103 收尾批 tip（历史登记） |
| `48055159413` | Build | `acda04c0864103531c8f83c4ace8aab66f8a570f` | W104 tip（W105 首笔补登记；分支① 含 evidence ⇒ 双行） |
| `48055159574` | Secret scan | `acda04c0864103531c8f83c4ace8aab66f8a570f` | W104 tip（同上） |
| `48081922462` | Build | `dc39eb52e21bf986d991625dce07850487137c02` | W105 tip（W106 首笔补登记；分支① 含 evidence ⇒ 双行） |
| `48081922542` | Secret scan | `dc39eb52e21bf986d991625dce07850487137c02` | W105 tip（同上） |
| `48097487431` | Build | `c9acb255d5ab748deea84c8bace01a077dd681ee` | W106 tip（W107 首笔补登记；分支① 含 evidence/raw/w106 ⇒ 双行） |
| `48097487858` | Secret scan | `c9acb255d5ab748deea84c8bace01a077dd681ee` | W106 tip（同上） |
| `48119355752` | Build | `d771e9a79801decd719e762fa3d394c8419ae95d` | W107 tip（W108 首笔补登记；分支① 含 evidence/raw/w107 ⇒ 双行） |
| `48119355889` | Secret scan | `d771e9a79801decd719e762fa3d394c8419ae95d` | W107 tip（同上） |
| `49148878285` | Secret scan | `2d4cc3d5da5ef52c71842debfeb661beb3d9b25d` | W124 终批 tip（W125 首笔补登记；纯 docs ⇒ 仅 Secret 单行，paths-ignore 既定口径） |
| `49279304846` | Build | `eed99a5a1acf0bc49dd0dcd5ae602d4132951d31` | W125 主批 tip（W125 修复批补登记；**failure** —— Verify evidence manifests 三 FAULT：selftest-paper 抬头缺总数声明 / index-anchors 承接链未登记 / claim-wording 未同行限定；Lint / Arch guard / Assemble / Secret 四 job 全绿） |
| `49279304787` | Secret scan | `eed99a5a1acf0bc49dd0dcd5ae602d4132951d31` | W125 主批 tip（同上） |
| `49280417469` | Build | `8bb47f7c8160ab643585d6ca391188156a2209dd` | W125 修复批 tip（W125 收尾批补登记；**failure** —— Verify evidence manifests：覆盖面指纹不符 actual=73a93feb… expected=5529eea8…；其余四 job 全绿） |
| `49280417473` | Secret scan | `8bb47f7c8160ab643585d6ca391188156a2209dd` | W125 修复批 tip（同上） |
| `49280964590` | Build | `deec4bbae158c3d17a4d9d6e2feb60838594a99a` | W125 修复批2 tip（W125 收尾批补登记；**failure** —— Verify evidence manifests：UNREGISTERED_RUN 49280417469 / 49280417473，即上一批 tip 双 run 未登记；其余四 job 全绿） |
| `49280964684` | Secret scan | `deec4bbae158c3d17a4d9d6e2feb60838594a99a` | W125 修复批2 tip（同上） |
| `49281575534` | Build | `952014a9a59146924d906d2a7ed108da62cca269` | W125 收尾批 tip（W126 首笔补登记；分支① 含 evidence/raw/w125 ⇒ 双行；五 job 全 success） |
| `49281575495` | Secret scan | `952014a9a59146924d906d2a7ed108da62cca269` | W125 收尾批 tip（同上） |
| `49440227773` | Build | `0fd3628dc8e3d9d14850b3e382c6f20308790f3c` | W126 主批 tip（W126 修复批2 补登记；**failure** —— Unit tests：paper-timeline g9 at 写未来 + Arch guard G10 feature-chat 3522>3520；Lint / Assemble / Secret 三 job 全绿） |
| `49440227719` | Secret scan | `0fd3628dc8e3d9d14850b3e382c6f20308790f3c` | W126 主批 tip（同上） |
| `49441235247` | Build | `2f7009c710bb62f9615f603d6855b485d81be9fb` | W126 修正批 tip（W126 修复批2 补登记；**failure** —— Unit tests / Arch guard 同主批两红因（spec sha 已对但 G10 未修）；Lint / Assemble / Secret 全绿） |
| `49441235296` | Secret scan | `2f7009c710bb62f9615f603d6855b485d81be9fb` | W126 修正批 tip（同上） |
| `49444605279` | Build | `dc8757c4c4e10a40d13bf56daf67f717303181aa` | W126 修复批2 tip（W126 收尾批补登记；**failure** —— Unit tests：selftest-paper 三循环外控制行缺 + g6 head 绑定 + index-anchors base/prev 缺 40hex；Arch guard / Lint / Assemble / Secret 四 job 全绿） |
| `49444605298` | Secret scan | `dc8757c4c4e10a40d13bf56daf67f717303181aa` | W126 修复批2 tip（同上） |
| `49454713226` | Build | `b8ded6e84638d3a7f2f4edd34b9a31e5412940f4` | W126 收尾批 tip（W127 首笔补登记；分支① 含 evidence/raw/w126 ⇒ 双行；五 job 全 success——Build 五 job 与 Secret 同 head） |
| `49454713365` | Secret scan | `b8ded6e84638d3a7f2f4edd34b9a31e5412940f4` | W126 收尾批 tip（同上） |
| `49457722408` | Secret scan | `e361916645bfde081199aa1090fed5cb23d1fef4` | W126 文档批 tip（W127 首笔补登记；纯 docs ⇒ 仅 Secret 单行，paths-ignore 既定口径；success） |
| `49537037639` | Build | `3b127d19579014a544dfde54be26ea85cab80f1d` | W127 主批 tip（W127 收尾批同波补登记；分支① 含 evidence/raw/w127 ⇒ 双行；五 job 全 success——Unit tests / Arch guard / Secret scan / Assemble Debug / Lint） |
| `49537037683` | Secret scan | `3b127d19579014a544dfde54be26ea85cab80f1d` | W127 主批 tip（同上） |
| `49550540352` | Build | `eb3dfde9aad4117c32d7943c9b8a7c3c311011c1` | W127 收尾批 tip（W128 首笔补登；分支① 含 evidence/raw/w127 ⇒ 双行；五 job 全 success；本行 commit 即 W127 最终证据树，由 W128 index `prev_final_evidence_tree` 承接） |
| `49550540259` | Secret scan | `eb3dfde9aad4117c32d7943c9b8a7c3c311011c1` | W127 收尾批 tip（同上） |
| `49584287942` | Build | `7f8c6d284f78936eb26bf562c22da7a7f2cb806a` | W128 主批 tip（W128 收尾批同波补登记；分支① 含 evidence/raw/w128 ⇒ 双行；五 job 全 success——Unit tests / Lint baseline / Arch guard / Assemble Debug / Secret scan） |
| `49584287194` | Secret scan | `7f8c6d284f78936eb26bf562c22da7a7f2cb806a` | W128 主批 tip（同上） |
| `49586031170` | Build | `b4109556955f8409b536b51e4723f3136da27b32` | W128 收尾批 tip（W129 首笔补登；分支① 含 evidence/raw/w128 ⇒ 双行；五 job 全 success；本行 commit 即 W128 最终证据树，由 W129 index `prev_final_evidence_tree` 承接） |
| `49586030838` | Secret scan | `b4109556955f8409b536b51e4723f3136da27b32` | W128 收尾批 tip（同上） |
| `49606308786` | Build | `0b07a27a1f078e35b66314c182c5a3b5b1e1b868` | W129 主批 tip（W129 收尾批同波补登记；分支① 含 evidence/raw/w129 ⇒ 双行；五 job 全 success——Unit tests / Lint baseline / Arch guard / Assemble Debug / Secret scan） |
| `49606308973` | Secret scan | `0b07a27a1f078e35b66314c182c5a3b5b1e1b868` | W129 主批 tip（同上） |
| `49607893405` | Build | `58a87f6717baaa44dff12f802aac6ac40318ec5b` | W129 收尾批 tip（W130 首笔补登；分支① 含 evidence/raw/w129 ⇒ 双行；五 job 全 success；本行 commit 即 W129 最终证据树，由 W130 index `prev_final_evidence_tree` 承接） |
| `49607893680` | Secret scan | `58a87f6717baaa44dff12f802aac6ac40318ec5b` | W129 收尾批 tip（同上） |
| `49973700319` | Build | `0c4793cd6227a1977abeb73b6ae3b68d39433f9f` | W130 主批 tip（W130 收尾批同波补登记；分支① 含 evidence/raw/w130 ⇒ 双行；五 job 全 success——Unit tests / Lint baseline / Arch guard / Assemble Debug / Secret scan，首推即绿） |
| `49973700347` | Secret scan | `0c4793cd6227a1977abeb73b6ae3b68d39433f9f` | W130 主批 tip（同上） |
| `49974814058` | Build | `535e83da53d3235d33a07147f278aae4fa2bc865` | W130 收尾批 tip（W131 首笔补登；分支① 含 evidence/raw/w130 ⇒ 双行；五 job 全 success；本行 commit 即 W130 最终证据树，由 W131 index `prev_final_evidence_tree` 承接） |
| `49974814063` | Secret scan | `535e83da53d3235d33a07147f278aae4fa2bc865` | W130 收尾批 tip（同上） |
| `50015877559` | Build | `cf80338af90eed03a47620688c2de3b3084e1ead` | W131 订正批 tip（W131 同波补登记；分支① 含 evidence/raw/w131 ⇒ 双行；**Build failure** —— verify 步 `RUN_ID_RE` 4 字头正则解析不到 5 字头新代 run id（GitHub run id 已越 50 亿亿），`--check-runs` 空输入 rc=2；红 run 如实登记，正则拓宽随本批落地） |
| `50015878131` | Secret scan | `cf80338af90eed03a47620688c2de3b3084e1ead` | W131 订正批 tip（同上，success） |
| `50017411337` | Build | `cf11b8a9f746fac751842ecf45bc071c12753b9b` | W131 订正批2 tip（W131 收尾批同波补登记；分支① 含 scripts 代码改动 + evidence/raw/w131 ⇒ 双行；五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；本行 commit 即 W131 唯一 Build 绿提交 = 代码树锚，由本波 index `code_tree` 回填） |
| `50017411351` | Secret scan | `cf11b8a9f746fac751842ecf45bc071c12753b9b` | W131 订正批2 tip（同上） |
| `50018993165` | Build | `aae6b89945042e4d492ecb97a1629842ac571f10` | W131 收尾批 tip（W131 收尾批2 同波补登记；分支① 含 evidence/raw/w131 ⇒ 双行；**Build failure** —— 绿纸缺 `at` 行 + g6 纸缺 `commit` 身份行（⑩/⑩″ 在 code_tree 回填后首次全量行使）；红 run 如实登记，两行随收尾批2 按 ⑯-d 身份行白名单补齐） |
| `50018993233` | Secret scan | `aae6b89945042e4d492ecb97a1629842ac571f10` | W131 收尾批 tip（同上，success） |
| `50020266337` | Build | `6a017f0f734aeb4023bb99c17fe3a3c762189406` | W131 收尾批2 tip（W131 收尾批3 同波补登记；分支① 含 evidence/raw/w131 ⇒ 双行；**Build failure** —— ⑩ attest 纸锚：g6 纸缺 `selftest <p>/<t> PASS` 摘要行（PAPER_SUMMARY_RE 首次全量行使）；红 run 如实登记，note 行随收尾批3 追加） |
| `50020266426` | Secret scan | `6a017f0f734aeb4023bb99c17fe3a3c762189406` | W131 收尾批2 tip（同上，success） |
| `50021536818` | Build | `3b5270ae5d4ac011592b8937e9a166a387ad364b` | W131 收尾批3 tip（W131 收尾批4 同波补登记；分支① 含 evidence/raw/w131 ⇒ 双行；五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；⑩ attest 与 spec-truth 在 CI 全量路径行使通过——Unit tests job 日志实取 `attest-selftest: OK run=50017411337 head=cf11b8a9f746` + `spec-truth: OK wave=w131`；本行 commit 即 W131 证据面终态） |
| `50021536839` | Secret scan | `3b5270ae5d4ac011592b8937e9a166a387ad364b` | W131 收尾批3 tip（同上） |
| `48262275497` | Build | `3532d06de0d9650da279071395a98602fb489491` | W108 tip（W109 首笔补登记；分支① 含 evidence/raw/w108 ⇒ 双行） |
| `48262275288` | Secret scan | `3532d06de0d9650da279071395a98602fb489491` | W108 tip（同上） |
| `48331472320` | Build | `8140b578c839f5cd41ad7b59618109f54d6dcc23` | W109 tip（W111 首笔补登记；分支① 含 evidence/raw/w109 ⇒ 双行） |
| `48331472298` | Secret scan | `8140b578c839f5cd41ad7b59618109f54d6dcc23` | W109 tip（同上） |
| `48359758767` | Build | `d805b51f375d7a03b41afcc8f5b6a0525640f336` | W110 主批 tip（W111 首笔补登记；主批含 evidence/raw/w110 ⇒ Build+Secret 双行） |
| `48359758887` | Secret scan | `d805b51f375d7a03b41afcc8f5b6a0525640f336` | W110 主批 tip（同上） |
| `48360401385` | Secret scan | `100c3ec93381558a107a910abd60cc241617c048` | W110 收尾批 tip（纯 docs ⇒ 仅 Secret 单行，契约㉒ 分支②；W111 首笔补登记） |
| `48487429788` | Build | `5fab0c3fbd2e2537f358ef45795b26eef2bef229` | W111 主批 tip（同波收尾批内补登记，见下【W111 结构订正】；Build 五 job 全 success） |
| `48487429868` | Secret scan | `5fab0c3fbd2e2537f358ef45795b26eef2bef229` | W111 主批 tip（同上） |
| `48488023962` | Build | `a5c20e95ebe70789cc578bfa8740a64581cf60a4` | W111 收尾批 tip（含 evidence ⇒ Build+Secret 双行；**Build failure** —— verify 查 BASE_SHA `5fab0c3` 的 run 当时未登记，结构性红因见【W111 结构订正】，红 run 如实登记；【W112 用户裁决】收尾批结构性红不阻塞收口，此批红按通过处置） |
| `48488024014` | Secret scan | `a5c20e95ebe70789cc578bfa8740a64581cf60a4` | W111 收尾批 tip（同上，success） |
| `48489150420` | Build | `4934a462de19c5f6b1b8ba46272c0b7932bf18db` | W111 修复批 tip（W112 首笔补登记；含 evidence ⇒ Build+Secret 双行；五 job 全 success） |
| `48489150404` | Secret scan | `4934a462de19c5f6b1b8ba46272c0b7932bf18db` | W111 修复批 tip（同上） |
| `48489883403` | Secret scan | `38915021acb9b1220624ec92fec8adbfc799a935` | W111 收尾补记 tip（W112 首笔补登记；纯 docs ⇒ 仅 Secret 单行，契约㉒ 分支②；**真 tip** —— 四份交付件曾误把 `4934a46` 称「最终 tip」，外审 P1 第十二次循环，本行一次补齐） |
| `48557363523` | Build | `3ca5c922cc3aa2701a23b60aeaa32db3f8269dab` | W112 tip（W113 首笔补登记；单笔含 evidence/raw/w112 ⇒ Build+Secret 双行；五 job 全 success） |
| `48557363153` | Secret scan | `3ca5c922cc3aa2701a23b60aeaa32db3f8269dab` | W112 tip（同上） |
| `48603194239` | Build | `25b0ba0b72a8c39e5fc6d05bba3b355b4e47aa92` | W113 tip（W114 首笔补登记；单笔含 evidence/raw/w113 ⇒ Build+Secret 双行；五 job 全 success） |
| `48603193594` | Secret scan | `25b0ba0b72a8c39e5fc6d05bba3b355b4e47aa92` | W113 tip（同上） |
| `48761012225` | Build | `f2b7b1a0bd07f9f51be0b5038e89ed43af0679bd` | W114 主批 tip（本波收尾批同波补登记；主批含 evidence/raw/w114 ⇒ Build+Secret 双行；五 job 全 success，首推即绿——CI verify step 首次行使 `--selftest-paper-latest`） |
| `48761012278` | Secret scan | `f2b7b1a0bd07f9f51be0b5038e89ed43af0679bd` | W114 主批 tip（同上） |
| `48762681051` | Build | `09212c54202e0c2efd9216032d9fa348521d76a3` | W114 收尾批 **真 tip**（W115 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success；交付锚 = `09212c5`——外审 EXT-B P1/EXT-C P2-3：index「唯一入口」此前只锚主批树，本行一次补齐） |
| `48762680781` | Secret scan | `09212c54202e0c2efd9216032d9fa348521d76a3` | W114 收尾批 真 tip（同上） |
| `48789750663` | Build | `bcd4745ecace8d9bb58e90ecd3a9abb45b9dfb45` | W115 主批 tip（**本波收尾批同波补录**，标准动作；主批含 evidence/raw/w115 ⇒ Build+Secret 双行；五 job 全 success、首推即绿——CI verify step 行使 ⑦⑧ + 目录对齐判据） |
| `48789750464` | Secret scan | `bcd4745ecace8d9bb58e90ecd3a9abb45b9dfb45` | W115 主批 tip（同上） |
| `48791357815` | Build | `2d686cc005af47a6f937ade1015f51f875104d04` | W115 收尾批 **真 tip**（W116 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success；本行 commit 即 **最终证据树**——外审四源「两行制第二行仍是浮动 HEAD」收口） |
| `48791357728` | Secret scan | `2d686cc005af47a6f937ade1015f51f875104d04` | W115 收尾批 真 tip（同上；最终证据树同指） |
| `48807559801` | Build | `19bf7b04a54fd374035b61ba15a12eea6222ab38` | W116 主批 tip（**本波收尾批同波补录**，契约㉒ 第三分支标准动作；主批含 evidence/raw/w116 ⇒ Build+Secret 双行；五 job 全 success——Arch guard / Lint / Assemble Debug / Unit tests / Secret scan；**首推即绿**，且本波新增的 `number-reconcile --wave latest` 与判据 ⑨⑩⑪⑫ 在 CI 首次行使即通过） |
| `48807559852` | Secret scan | `19bf7b04a54fd374035b61ba15a12eea6222ab38` | W116 主批 tip（同上） |
| `48808806958` | Build | `fda365dc3c97c22357c2d1a26c82a0a0adf6f691` | W116 收尾批 **真 tip**（W117 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success——Arch guard / Lint / Assemble Debug / Unit tests / Secret scan；本行 commit 即 **最终证据树**，由 W117 index `prev_final_evidence_tree` 承接） |
| `48808806931` | Secret scan | `fda365dc3c97c22357c2d1a26c82a0a0adf6f691` | W116 收尾批 真 tip（同上；最终证据树同指） |
| `48934539984` | Build | `bb5f7772766e127edce8f6d0db4bce5c53980a7b` | W117 主批 tip（**本波收尾批同波补录**，契约㉒ 第三分支；主批含 evidence/raw/w117 ⇒ Build+Secret 双行；五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard 28 guards + mutation selftest；**首推即绿**：⑥层判据（--expect-wave / git 锚 / at 锚）与 strict 对账在 CI 首次行使即通过） |
| `48934539969` | Secret scan | `bb5f7772766e127edce8f6d0db4bce5c53980a7b` | W117 主批 tip（同上） |
| `48935124022` | Build | `c645a9a0c009a20caec58082c12264f7db3d37fe` | W117 收尾批 **真 tip**（W118 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard；本行 commit 即 **最终证据树**，由 W118 index `prev_final_evidence_tree` 承接） |
| `48935123970` | Secret scan | `c645a9a0c009a20caec58082c12264f7db3d37fe` | W117 收尾批 真 tip（同上；最终证据树同指） |
| `48956738300` | Build | `4a657ce3da6ae5a1f3cbd6636a4a81d977938249` | W118 主批 tip（**本波收尾批同波补录**，契约㉒ 第三分支；主批含 evidence/raw/w118 ⇒ Build+Secret 双行；五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard；**首推即绿**：⑦层判据（⑩″ at 时间线 / ⑬ 静默控制纸面锚 / expect-wave 钉 index 锚 / ⑭ 占位符扫描 / 覆盖面指纹锚）在 CI 首次行使即通过） |
| `48956738531` | Secret scan | `4a657ce3da6ae5a1f3cbd6636a4a81d977938249` | W118 主批 tip（同上） |
| `48957520827` | Build | `44b1a7bdce275aecd98731b187724ece1594c577` | W118 收尾批 **真 tip**（W119 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard；本行 commit 即 **最终证据树**，由 W119 index `prev_final_evidence_tree` 承接） |
| `48957520854` | Secret scan | `44b1a7bdce275aecd98731b187724ece1594c577` | W118 收尾批 真 tip（同上；最终证据树同指） |
| `48968638095` | Build | `f08405fa9ae8ca1414f51d4b1a7c1cd3d10aeff5` | W119 主批 tip（**本波收尾批同波补录**，契约㉒ 第三分支；主批含 evidence/raw/w119 ⇒ Build+Secret 双行；五 job 全 success；首推即绿：第八层判据（⑩″ 全纸时间线 / ⑬ 脚本锚 / ⑭ 扩面 / ⑫ 钉波 / ⑮ 措辞 / ⑯-b / ⑯-c）在 CI 首次行使即通过） |
| `48968638094` | Secret scan | `f08405fa9ae8ca1414f51d4b1a7c1cd3d10aeff5` | W119 主批 tip（同上） |
| `48969215141` | Build | `04c51d2ca03037f384f91ab56a2fa7384600a950` | W119 收尾批 **真 tip**（W120 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard；本行 commit 即 **最终证据树**，由 W120 index `prev_final_evidence_tree` 承接） |
| `48969215195` | Secret scan | `04c51d2ca03037f384f91ab56a2fa7384600a950` | W119 收尾批 真 tip（同上；最终证据树同指） |
| `48986133357` | Build | `75d143551913f524c379354d7ee9eeedc2893b05` | W120 主批 tip（**本波收尾批同波补录**，契约㉒ 第三分支；主批含 evidence/raw/w120 ⇒ Build+Secret 双行；五 job 全 success；首推即绿：第九层判据（⑯-d 内容稳定 / ⑬ 函数体 / ⑮ 语义族 / 指纹命中数 / G24 五锚）在 CI 首次行使即通过） |
| `48986133354` | Secret scan | `75d143551913f524c379354d7ee9eeedc2893b05` | W120 主批 tip（同上） |
| `48986759188` | Build | `baba574ff813e6e4e418ecb35e7f23c99b4e818a` | W120 收尾批 **真 tip**（W121 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard；本行 commit 即 **最终证据树**，由 W121 index `prev_final_evidence_tree` 承接） |
| `48986759285` | Secret scan | `baba574ff813e6e4e418ecb35e7f23c99b4e818a` | W120 收尾批 真 tip（同上；最终证据树同指） |
| `49029885835` | Build | `f167ba35c995087fc0886ac7f21aa87b05d35b0c` | W121 主批 tip（**本波收尾批同波补录**，契约㉒ 第三分支；主批含 evidence/raw/w121 ⇒ Build+Secret 双行；五 job 全 success；首推即绿：⑩ 轻量 attestation 块 step 首次行使 success，unit-tests 内 attest-selftest（主批 NOTE）+ verify_spec_truth（release asset 对账）首次行使即通过） |
| `49029885929` | Secret scan | `f167ba35c995087fc0886ac7f21aa87b05d35b0c` | W121 主批 tip（同上） |
| `49030460066` | Build | `e9de14188891dcb57cacb613a651cc907987ebeb` | W121 收尾批 **真 tip**（W122 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success——Arch guard 150812960349 / Unit tests 150812960552 / Lint 150812960581 / Assemble Debug 150812960596 / Secret scan 150812960598；本行 commit 即 **最终证据树**，由 W122 index `prev_final_evidence_tree` 承接） |
| `49030460039` | Secret scan | `e9de14188891dcb57cacb613a651cc907987ebeb` | W121 收尾批 真 tip（同上；最终证据树同指） |
| `49090455644` | Build | `7ee98fef819fb2324645de5d66d1ae5f0e0a844a` | W122 主批 tip（**本波收尾批同波补录**，契约㉒ 第三分支；主批含 evidence/raw/w122 ⇒ Build+Secret 双行；五 job 全 success——Arch guard 151005524367 / Unit tests 151005524548 / Lint 151005524649 / Assemble Debug 151005524671 / Secret scan 151005524681；首推即绿：`select_run` 修复后的 attest NOTE、`--emit` 40hex 校验、spec-truth v122 全量对账首次行使即通过） |
| `49090455612` | Secret scan | `7ee98fef819fb2324645de5d66d1ae5f0e0a844a` | W122 主批 tip（同上） |
| `49091071261` | Build | `02376781b02d7ad42b9a0c45e1c0b70e0acde372` | W122 收尾批 **真 tip**（W123 首笔补登记；收尾批含 evidence ⇒ Build+Secret 双行；五 job 全 success；本行 commit 即 **最终证据树**，由 W123 index `prev_final_evidence_tree` 承接；`created` 2026-12-13T09:10:00Z） |
| `49091071249` | Secret scan | `02376781b02d7ad42b9a0c45e1c0b70e0acde372` | W122 收尾批 真 tip（同上；最终证据树同指；`created` 2026-12-13T09:10:00Z） |
| `49117353671` | Build | `5e74922c67a6ff0d3d50e945539177e3c603cab4` | W123 首推主批（**红，如实登记**：Unit tests 步 selftest-paper 缺 PASS 行（g6 纸当时只有摘要无逐条）+ number-reconcile 源缺失（绿纸未随批）——两处均为**证据纸缺陷**，代码与 JVM 全绿（本地 fulltest 1136/0/0/0）；修复批重推取绿 run，本行留痕不销） |
| `49117353649` | Secret scan | `5e74922c67a6ff0d3d50e945539177e3c603cab4` | W123 首推主批（**红，如实登记**：端点标识形态——g7 纸 note 把厂商词面字面写进笔记；纸面修正见修复批） |
| `49119659644` | Build | `f1fa1a69a216b4a0fa79615002f4f16f24e6979e` | W123 修复批（**Build 红如实登记**：⑯-d 内容稳定锚——index code_tree 暂指主批 5e74922 ⇒ 对主批旧纸对比，修复批改写的 note 行判丢失；收尾批 code_tree 切换修复批（纸终态所在提交）后一致；Secret scan 同批绿） |
| `49119659616` | Secret scan | `f1fa1a69a216b4a0fa79615002f4f16f24e6979e` | W123 修复批（success；g7 纸词面修正生效） |
| `49120664648` | Build | `71768fc` | W123 收尾批1（**Build 红如实登记**：paper-binding 三 FAULT 全在 g6 纸——缺 OK G10 静默控制行（V9）/ 缺 ⑯-b 执行头行 / 纸 commit 与 index code_tree 不一致；前两行主批 g6 本就缺（首推红因之一），重建时漏补。已由收尾批2 4ccc223 补齐） |
| `49120664712` | Secret scan | `71768fc` | W123 收尾批1（success） |
| `49121659613` | Build | `4ccc223` | W123 收尾批2（**Build 红如实登记**：差集判据查 BASE_SHA=71768fc 的双 run 未登记（当时漏录收尾批1 run）；已由收尾批3 补录。g6 锚行修复本身生效——本批 paper-binding/⑯-d/spec-truth 全过，仅差集一步红） |
| `49121659742` | Secret scan | `4ccc223` | W123 收尾批2（success） |
| `49122621067` | Build | `2f00bd2` | W123 收尾批3（**Build 红如实登记**：placeholders 锚——g0 纸追加说明里写了「BASE_SHA=」占位字面（权威面不得残留占位符）；已由收尾批4 改写为具体值表述） |
| `49122621274` | Secret scan | `2f00bd2` | W123 收尾批3（success） |
| `49123448945` | Build | `486713e` | W123 收尾批4（**Build 红如实登记**：spec-truth 覆盖面指纹不符——build.yml RECONCILE_SPEC_SHA 常量仍为 W121 旧值 2d57912b，本波 numbers.json 指纹 f7dc8f98 未 bump（每波随 numbers.json 变更的常量，漏项）；已由收尾批5 bump） |
| `49123448893` | Secret scan | `486713e` | W123 收尾批4（success） |
| `49124769122` | Build | `51c39e2` | W123 收尾批5（**Build 红如实登记**：⑩ attest——attest 按 head=code_tree（f1fa1a6）查询得修复批红 run（49119659644，⑯-d 历史）⇒ fail-closed；code_tree 已回退 pending 走 W122 同款 NOTE 路径，收尾批回填绿 run 提交后 attest 才有对账对象） |
| `49124769061` | Secret scan | `51c39e2` | W123 收尾批5（success） |
| `49126241269` | Build | `88de689d9856537eef719614203849567ce84650` | W123 收尾批6（**success——本波首个绿 Build**：code_tree 回退 pending ⇒ attest/⑯-d/spec-truth 全 NOTE；五 job 全绿；本提交即代码树回填对象） |
| `49126241303` | Secret scan | `88de689d9856537eef719614203849567ce84650` |
| `49127280367` | Build | `21940f9` | W123 收尾批7（**Build 红如实登记**：⑩ attest 登记表校验——code_tree 88de689d 在 w105 §五以短 sha `88de689` 登记，parse_registry_heads 要求 40hex 完整 head 命中 ⇒ fail-closed；本批改 40hex 后命中） |
| `49127280328` | Secret scan | `21940f9` | W123 收尾批7（success） |
| `49128058134` | Build | `b716ea3` | W123 收尾批8（**success——最终证据树**：attest 登记表 40hex 修正后全链绿；本提交 = W123 波 final tip，双 run 由 W124 首笔在 index `prev_final_evidence_tree` 承接） |
| `49128058018` | Secret scan | `b716ea3` | W123 收尾批8（success；最终证据树同指） | W123 收尾批6（success） |
| `49129371313` | Build | `dafdf3dc09335d2b1714f3d594d5c72e1ccfb80b` | W123 终批9（W124 首笔补登；success） |
| `49129371266` | Secret scan | `dafdf3dc09335d2b1714f3d594d5c72e1ccfb80b` | W123 终批9（success；与 Build 同 head） |
| `49130442901` | Secret scan | `b322eb16094f39db35fd14f6d65a766d2b7ba0e2` | W123 真 tip（纯 docs ⇒ 仅 Secret 单行，paths-ignore 既定口径；success） |
| `49147600515` | Build | `a05e9da569cbb84ecf6ea2c469505871df4baebf` | W124 主批（**Build 红如实登记**：Verify evidence manifests —— index-anchors prev 错指 + 三项 at 本地时间；修复批 a7d36ea 已修） |
| `49147600537` | Secret scan | `a05e9da569cbb84ecf6ea2c469505871df4baebf` | W124 主批（success） |
| `49148250444` | Build | `05150cdc88bcc7d6c0299e504e173064294c8098` | W124 登记批 tip（**Build 红如实登记**：spec-truth asset prev 旧值；asset 已独立 API 重传修正，收尾批重跑） |
| `49148250432` | Secret scan | `05150cdc88bcc7d6c0299e504e173064294c8098` | W124 登记批 tip（success） |
| `50022665194` | Build | `afe656d557dadbba83c9121217568ec76941d989` | W131 收尾批4（末批，纯文档收口）tip（W132 首笔补登记；分支① 含 evidence/raw/w131 ⇒ 双行；五 job 全 success） |
| `50022665372` | Secret scan | `afe656d557dadbba83c9121217568ec76941d989` | W131 收尾批4 tip（同上；success。本行 commit 即 W131 最终证据树，由 W132 index `prev_final_evidence_tree` 承接） |
| `50086010433` | Build | `d6e048990d8318546015fb21a8081857bc49c89c` | W132 主批 tip（本波收尾批同波补登；分支① 含 evidence/raw/w132 ⇒ 双行；五 job 全 success——Unit tests / Lint baseline / Arch guard / Assemble Debug / Secret scan） |
| `50086010390` | Secret scan | `d6e048990d8318546015fb21a8081857bc49c89c` | W132 主批 tip（同上；success；`created` 2026-12-17T15:15:58Z） |
| `50086928315` | Build | `99d30351c93f529866df91b8a91d0e554205586e` | W132 收尾批（真 tip；W133 首笔补登；五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan） |
| `50086928139` | Secret scan | `99d30351c93f529866df91b8a91d0e554205586e` | W132 收尾批 tip（同上；success；`created` 2026-12-17T15:20:13Z，公开 API 实取 completed/success/push。本行 commit 即 W132 最终证据树，由 W133 index `prev_final_evidence_tree` 承接） |
| `50251913342` | Build | `8328abbff12287534c1a419eddcd129a1f9a2d36` | W133 主批 tip（本波收尾批同波补登；分支① 含 evidence/raw/w133 ⇒ 双行；五 job 全 success——Unit tests / Lint baseline / Arch guard / Assemble Debug / Secret scan） |
| `50251913281` | Secret scan | `8328abbff12287534c1a419eddcd129a1f9a2d36` | W133 主批 tip（同上；success；`created` 2026-12-18T07:53:46Z） |
| `50252744403` | Build | `2e13e24518a66bc8e54b0b77d40a13a0fcfcab23` | W133 收尾批（真 tip；W134 主批首笔补登；五 job 全 success——Unit tests / Lint baseline / Arch guard / Assemble Debug / Secret scan） |
| `50252744462` | Secret scan | `2e13e24518a66bc8e54b0b77d40a13a0fcfcab23` | W133 收尾批 tip（同上；success；`created` 2026-12-18T07:59:51Z，公开 API 实取 completed/success/push。本行 commit 即 W133 最终证据树，由 W134 index `prev_final_evidence_tree` 承接） |
| `50279281942` | Build | `95465de363e4143dee9bfb73bde63919df775b66` | W134 主批 tip（**Build 红如实登记**：Verify evidence manifests —— index-anchors 承接链 prev_final_evidence_tree=2e13e24 未在 w105 §五 登记表命中（主批漏登记表补登）；修复批同波补登本表后由收尾批回填 code_tree） |
| `50279281861` | Secret scan | `95465de363e4143dee9bfb73bde63919df775b66` | W134 主批 tip（同上；success；`created` 2026-12-18T10:47:16Z） |
| `50282706358` | Build | `6b7352e9ada48fbf922fb90a765420206937a8da` | W134 修复批 tip（**success**——w105 §五 补登后 index-anchors 全链绿；五 job 全 success；本提交 = 唯一绿 Build 代码提交，收尾批 code_tree 回填对象） |
| `50282706493` | Secret scan | `6b7352e9ada48fbf922fb90a765420206937a8da` | W134 修复批 tip（同上；success；`created` 2026-12-18T11:08:40Z） |
| `50283442295` | Build | `502e8d88c6967b5d76dc99c4f19c90936b5992fe` | W134 收尾批（真 tip；W135 主批首笔补登；五 job 全 success——Unit tests / Lint baseline / Arch guard / Assemble Debug / Secret scan） |
| `50283442260` | Secret scan | `502e8d88c6967b5d76dc99c4f19c90936b5992fe` | W134 收尾批 tip（同上；success；`created` 2026-12-18T11:13:12Z，公开 API 实取 completed/success/push。本行 commit 即 W134 最终证据树，由 W135 index `prev_final_evidence_tree` 承接） |
| `50317918548` | Build | `7300ddd89641835a6c8847d203aec869055db387` | W135 主批 tip（**Build 红如实登记**：Unit tests —— verify_spec_truth release asset `spec-w135/spec.json` HTTP 404，asset 上传落在 CI 检查窗之后；其余四 job 全 success。asset 现补上传并联网对账 OK，修复批重跑绿） |
| `50317918306` | Secret scan | `7300ddd89641835a6c8847d203aec869055db387` | W135 主批 tip（success；`created` 2026-12-18T14:40:57Z，公开 API 实取 completed/success/push） |
| `50321128523` | Build | `66cbe42f3a6b35015d9217069e101392505e912f` | W135 修复批 tip（**success**——五 job 全 success：Unit tests / Lint / Arch guard / Assemble Debug / Secret scan；spec-truth asset 已就位，code_tree 回填对象） |
| `50321128455` | Secret scan | `66cbe42f3a6b35015d9217069e101392505e912f` | W135 修复批 tip（success；`created` 2026-12-18T14:58:36Z，公开 API 实取 completed/success/push） |
| `50322363697` | Build | `d22828f9cc31d0b4693e3c89def81dfef23046be` | W135 收尾批（真 tip；W136 主批首笔补登；五 job 全 success——Unit tests / Lint / Arch guard / Assemble Debug / Secret scan；含 evidence/raw/w135 ⇒ 触发 Build） |
| `50322364095` | Secret scan | `d22828f9cc31d0b4693e3c89def81dfef23046be` | W135 收尾批 tip（同上；success；`created` 2026-12-18T15:05:06Z，公开 API 实取 completed/success/push。本行 commit 即 W135 最终证据树，由 W136 index `prev_final_evidence_tree` 承接） |
| `50375701962` | Build | `dc64246cd730f46797ddfc9deed6527ba2cbb8b1` | W136 主批 tip（**Build 红如实登记**：Verify evidence manifests —— paper-timeline FAULT，`g7_secretgate_w136.txt` 纸头 at=19:00Z 早于纸内 ts=19:42:56Z；修复批同波订正后重跑绿，本提交非绿 Build 代码提交） |
| `50375707904` | Secret scan | `dc64246cd730f46797ddfc9deed6527ba2cbb8b1` | W136 主批 tip（同上；success；`created` 2026-12-18T19:51:11Z，公开 API 实取 completed/success/push） |
| `50379701057` | Build | `c7324673190bd4f130137b52898bea0d815235f8` | W136 修复批 tip（**Build 红如实登记**：① Verify evidence manifests —— paper-timeline FAULT，绿纸纸头 at=20:12Z 早于纸内 ts=20:14Z（修复批2 订正）；② Secret scan job 红 = trufflehog 安装脚本拉取 HTTP 000（runner 网络抖动，gitleaks 本身 no leaks found）；本提交非绿 Build 代码提交） |
| `50379701254` | Secret scan | `c7324673190bd4f130137b52898bea0d815235f8` | W136 修复批 tip（同上；success；`created` 2026-12-18T20:15:17Z，公开 API 实取 completed/success/push） |
| `50383038517` | Build | `9eb5ce342b752fe7062ff6a2f0072a6f63f5fa0d` | W136 修复批2 tip（**success**——五 job 全 success：Unit tests / Lint / Arch guard / Assemble Debug / Secret scan；本提交 = 唯一绿 Build 代码提交，收尾批 code_tree 回填对象） |
| `50383038521` | Secret scan | `9eb5ce342b752fe7062ff6a2f0072a6f63f5fa0d` | W136 修复批2 tip（同上；success；`created` 2026-12-18T20:34:48Z，公开 API 实取 completed/success/push） |
| `50385800600` | Build | `a696fa1` | W136 收尾批 tip（**Build 红如实登记**：Verify evidence manifests —— paper-binding FAULT，index code_tree=9eb5ce3 但 g6 纸缺 commit 行（W131 同型纸锚）；修复批3 补行后重跑） |
| `50385800509` | Secret scan | `a696fa1` | W136 收尾批 tip（同上；success；`created` 2026-12-18T20:51:04Z，公开 API 实取 completed/success/push） |
| `50387470784` | Build | `5c3c857919d9944e24bf50e54368983785f5a44b` | W136 修复批3 tip（**success**——五 job 全 success：Unit tests / Lint / Arch guard / Assemble Debug / Secret scan；本提交 = W136 唯一绿 Build 代码提交即最终证据树，由 W137 index `prev_final_evidence_tree` 承接；W137 主批首笔补登） |
| `50387470797` | Secret scan | `5c3c857919d9944e24bf50e54368983785f5a44b` | W136 修复批3 tip（同上；success；`created` 2026-12-18T21:20Z，公开 API 实取 completed/success/push） |
| `50389275983` | Secret scan | `f4fc54d98b7bddd239dc7cd487d8e3d0a5c14734` | W136 文档收尾批 tip（纯 docs 不触发 Build；Secret scan success；`created` 2026-12-18T21:11:31Z，公开 API 实取 completed/success/push。本行 commit = W136 波次最后提交 = W137 BASE，⑯-c 幂等承接） |
| `50414587156` | Build | `2a4214afa7caed2f8676e19d13d18b79c762dd18` | W137 主批 tip（**Build 红如实登记**：index-anchors 四字段形态 + paper-timeline at 未来 + Unit tests exit 2 连锁；修复批订正） |
| `50414587000` | Secret scan | `2a4214afa7caed2f8676e19d13d18b79c762dd18` | W137 主批 tip（**Secret scan 红如实登记**：g5 标题含设备序列号（值不录）⇒ RED；gitleaks 本身 no leaks found；修复批删序列号） |
| `50416890007` | Build | `3d8044f98d59907f3496ebd9898ac99aa6668856` | W137 修复批 tip（**Build 红如实登记**：prev_final_evidence_tree 短 sha + verify 纸 at 早于纸内 ts；修复批2 订正） |
| `50416889940` | Secret scan | `3d8044f98d59907f3496ebd9898ac99aa6668856` | W137 修复批 tip（**Secret scan 红如实登记**：w105 登记行复述序列号（脱敏疏漏）⇒ RED；修复批2 值不录订正） |
| `50418972623` | Build | `8b74c21092e66b7970b07d77909beb5aa26de63e` | W137 修复批2 tip（**Build 红如实登记**：承接链 prev 不在 w105 §五命中（登记行短 sha）；修复批3 补全 40hex） |
| `50418972503` | Secret scan | `8b74c21092e66b7970b07d77909beb5aa26de63e` | W137 修复批2 tip（success；`created` 2026-12-19T00:33:56Z，公开 API 实取 completed/success/push） |
| `50420738450` | Build | `5c5ad5ac18f6e30acc8cdc81d7e5f8f701c2a47d` | W137 修复批3 tip（**Build 红如实登记**：⑯-c 承接链幂等 prev != BASE；修复批4 回归 BASE） |
| `50420738543` | Secret scan | `5c5ad5ac18f6e30acc8cdc81d7e5f8f701c2a47d` | W137 修复批3 tip（success；`created` 2026-12-19T00:48:11Z，公开 API 实取 completed/success/push） |
| `50422057200` | Build | `199c87d618fd156950b2c513c6fe02cb73f89ed9` | W137 修复批4 tip（**Build 红如实登记**：修复批3/4 双 run 未登记（UNREGISTERED_RUN）；修复批5 补登） |
| `50422057355` | Secret scan | `199c87d618fd156950b2c513c6fe02cb73f89ed9` | W137 修复批4 tip（success；`created` 2026-12-19T00:59:32Z，公开 API 实取 completed/success/push） |
| `50423454891` | Build | `792c0910021153a723ad476aa529deef7d70038c` | W137 修复批5 tip（首跑红：spec-truth asset prev 过期；**重跑（attempt 2）success——五 job 全 success：Unit tests / Lint / Arch guard / Assemble Debug / Secret scan**；本提交 = W137 唯一绿 Build 代码提交，收尾批 code_tree 回填对象） |
| `50423454933` | Secret scan | `792c0910021153a723ad476aa529deef7d70038c` | W137 修复批5 tip（success；`created` 2026-12-19T01:11:06Z，公开 API 实取 completed/success/push） |
| `50425393693` | Secret scan | `60be51c` | W137 修复批6 tip（纯 docs 不触发 Build；Secret scan success；`created` 2026-12-19T01:28:06Z，公开 API 实取 completed/success/push） |
| `50427675046` | Build | `9a33134afc700c1a23181481982d1f87f4067a34` | W137 收尾批 tip（W138 首笔补登；分支① 含 evidence/raw/w137 ⇒ 双行；五 job 全 success——Unit tests / Lint / Arch guard / Assemble Debug / Secret scan） |
| `50427675083` | Secret scan | `9a33134afc700c1a23181481982d1f87f4067a34` | W137 收尾批 tip（同上；success；`created` 2026-12-19T01:49:09Z，公开 API 实取 completed/success/push。本行 commit 即 W137 最终证据树，由 W138 index `prev_final_evidence_tree` 承接） |
| `50449186525` | Build | `8a7d5d1e7f6921065a2b1e7a6ad478155e19980f` | W138 修复批1 tip（**Build 红如实登记**：paper-binding g6 commit 行提前于 code_tree 回填 + paper-timeline g10 at 早于纸内 ts / verify 纸缺头；修复批2 订正） |
| `50449186597` | Secret scan | `8a7d5d1e7f6921065a2b1e7a6ad478155e19980f` | W138 修复批1 tip（success；`created` 2026-12-19T05:30:26Z，公开 API 实取 completed/success/push） |
| `50449496760` | Build | `6c9e7bae4c7a4dfc00d97a99a719955f6bf91df9` | W138 修复批2 tip（**Build 红如实登记**：UNREGISTERED_RUN——修复批1 双 run 未登记；修复批3 补登） |
| `50449496821` | Secret scan | `6c9e7bae4c7a4dfc00d97a99a719955f6bf91df9` | W138 修复批2 tip（success；`created` 2026-12-19T05:33:41Z，公开 API 实取 completed/success/push） |
| `50449972111` | Secret scan | `31b0ca906bad518b2fc169bda5d064e7288ef943` | W138 修复批3 tip（纯 docs 不触发 Build；Secret scan success；`created` 2026-12-19T05:39:01Z，公开 API 实取 completed/success/push） |
| `50450621096` | Build | `f84bdef3a2b2e8fddc920e6906c14b46e42994cb` | W138 修复批4 tip（**success——本波唯一绿 Build 代码提交**：五 job 全 success——Unit tests / Lint / Arch guard / Assemble Debug / Secret scan；本提交 = W138 code_tree 回填对象） |
| `50450621093` | Secret scan | `f84bdef3a2b2e8fddc920e6906c14b46e42994cb` | W138 修复批4 tip（success；`created` 2026-12-19T05:46:10Z，公开 API 实取 completed/success/push） |
| `50451270278` | Build | `e49ca37f55026c34366010f15f9c9015470406c8` | W138 收尾批 tip（**Build 红如实登记**：⑩ attestation g6 纸缺 `selftest <p>/<t> PASS` 纸锚 note 行；修复批5 补行） |
| `50451270275` | Secret scan | `e49ca37f55026c34366010f15f9c9015470406c8` | W138 收尾批 tip（success；`created` 2026-12-19T05:53:34Z，公开 API 实取 completed/success/push） |
| `50451968256` | Build | `3a6efb6de62f7e42fc29f1ea1956c38baacd0248` | W138 修复批5 tip（**Build 红如实登记**：UNREGISTERED_RUN——收尾批双 run 未登记；修复批6 补登） |
| `50451968153` | Secret scan | `3a6efb6de62f7e42fc29f1ea1956c38baacd0248` | W138 修复批5 tip（success；`created` 2026-12-19T06:01:28Z，公开 API 实取 completed/success/push） |
| `50478223661` | Build | `a696b5311973835b0ca7f2d612bfa9c095196988` | W138 修复批6 tip（**success——五 job 全 success**：Unit tests / Lint / Arch guard / Assemble Debug / Secret scan） |
| `50478223677` | Secret scan | `a696b5311973835b0ca7f2d612bfa9c095196988` | W138 修复批6 tip（success；`created` 2026-12-19T10:49:25Z，公开 API 实取 completed/success/push。本行 commit = W138 波次真 tip，由 W139 首笔承接） |
| `50478662523` | Secret scan | `f0dbbd61ccbef1f58404dcfd5c70e0679866c322` | W138 最终收尾批 tip（纯 docs 不触发 Build；Secret scan success；`created` 2026-12-19T10:53:15Z，公开 API 实取 completed/success/push） |
| `50478929095` | Build | `1f3bdc7d16c359de5b9a1d3e48720052d13616e4` | W138 终态订正批 tip（**Build 红如实登记**：UNREGISTERED_RUN——docs 收尾批 Secret run 未登记；修复批7 补登） |
| `50478929116` | Secret scan | `1f3bdc7d16c359de5b9a1d3e48720052d13616e4` | W138 终态订正批 tip（success；`created` 2026-12-19T10:57:24Z，公开 API 实取 completed/success/push） |
| `50479426604` | Build | `db78f194a97e0a4a1723b588123bd4b198f1f018` | W138 修复批7 tip（**success 五 job 全绿**：UNREGISTERED_RUN 补登后全链通过） |
| `50479426546` | Secret scan | `db78f194a97e0a4a1723b588123bd4b198f1f018` | W138 修复批7 tip（success；`created` 2026-12-19T11:04:30Z，公开 API 实取 completed/success/push。本行 commit = W138 波次真 tip，由 W139 首笔承接） |
| `50479918137` | Secret scan | `b8a0d5054894ce3b7dd92bfb85b226f8e4f18f40` | W138 最终收尾批 tip（纯 docs 不触发 Build；Secret scan success；`created` 2026-12-19T11:07:53Z，公开 API 实取 completed/success/push。本行 commit = W138 波次真 tip，由 W139 首笔补登） |
| `50489644014` | Build | `8129141c6effb34c52bbc8c303895d7ddf13a059` | W139 主批 tip（五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；主批含 evidence/raw/w139 ⇒ 双行；首推即绿；本提交 = W139 唯一绿 Build 代码提交 = code_tree 回填对象） |
| `50489644008` | Secret scan | `8129141c6effb34c52bbc8c303895d7ddf13a059` | W139 主批 tip（success；`created` 2026-12-19T12:52:06Z，公开 API 实取 completed/success/push） |
| `50414587156` | Build | `2a4214afa7caed2f8676e19d13d18b79c762dd18` | W137 主批 tip（**Build 红如实登记**：① index-anchors FAULT —— 四机器字段未用行首裸形态（只改了 code_tree）；② paper-timeline FAULT —— g1~g10/verify 纸头 at 写到未来（00:05~01:10Z > 提交上界 23:59Z）；③ Unit tests exit 2 = verify 链 fail-closed 连锁。修复批同波订正后重跑） |
| `50414587000` | Secret scan | `2a4214afa7caed2f8676e19d13d18b79c762dd18` | W137 主批 tip（**Secret scan 红如实登记**：g5_device_w137.txt 标题含设备序列号（隐私铁律：序列号不入仓，值此处不录）⇒ RED sensitive leak hit；gitleaks 本身 no leaks found。修复批删序列号后重跑） |
| `50508987267` | Build | `32cef96795204c15cc244768f45f68706549a81c` | W140 主批 tip（五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；`created` 2026-12-19T16:07:31Z，公开 API 实取 completed/success/push；主批含 evidence/raw/w140 ⇒ 双行；本提交 = W140 唯一绿 Build 代码提交 = code_tree 回填对象） |
| `50508987227` | Secret scan | `32cef96795204c15cc244768f45f68706549a81c` | W140 主批 tip（**failure 如实登记**：台账符号指路自检 RED——W140 段旧测试名反引号不在 *.kt；修复批1 去引号后绿；红 run 不销不掩；`created` 2026-12-19T16:07:31Z，公开 API 实取） |
| `50509202060` | Secret scan | `6d9a742cdd34fc7aed3969b2f5d09ce1d943ba32` | W140 修复批1 tip（docs-only 不触发 Build；Secret scan success；`created` 2026-12-19T16:09:39Z，公开 API 实取 completed/success/push） |
| `50490090177` | Build | `c87dba912954f8578b7f4a880b89b21d41817d49` | W139 收尾批 tip（五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；收尾批含 evidence 改动 ⇒ 双行；`created` 2026-12-19T12:57:01Z，公开 API 实取 completed/success/push） |
| `50490090127` | Secret scan | `c87dba912954f8578b7f4a880b89b21d41817d49` | W139 收尾批 tip（success；`created` 2026-12-19T12:57:01Z，公开 API 实取 completed/success/push） |
| `50509550118` | Build | `1b4d9d7e8ee9bac294c0cab26661b82832bd82a7` | W140 收尾批 tip（五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；收尾批含 evidence/raw/w140 ⇒ 双行；`created` 2026-12-19T16:12:55Z，公开 API 实取 completed/success/push） |
| `50509550164` | Secret scan | `1b4d9d7e8ee9bac294c0cab26661b82832bd82a7` | W140 收尾批 tip（success；`created` 2026-12-19T16:12:55Z，公开 API 实取 completed/success/push。本行 commit = W140 波次真 tip，由 W141 首笔承接） |
| `50539749495` | Build | `b97ee12056f7888cd0ed59ed6091e6f55190584a` | W141 主批 tip（**Build 红如实登记**：`register_late_anchor --verify-all` DRIFT L1423——主批全局替换 scanned 2452→2464 时误伤台账 W90 历史 sha 两处；修复批1 回写 sha 并刷新 verify 纸；红 run 不销不掩；`created` 2026-12-19T21:06:38Z，公开 API 实取） |
| `50539749497` | Secret scan | `b97ee12056f7888cd0ed59ed6091e6f55190584a` | W141 主批 tip（success；`created` 2026-12-19T21:06:38Z，公开 API 实取 completed/success/push） |
| `50541148245` | Build | `f2648b0286b1c034231191015195bbc094b58e90` | W141 修复批1 tip（**Build 红如实登记**：UNREGISTERED_RUN——主批双 run 未登记（该批应登而未登）；修复批2 补登；`created` 2026-12-19T21:20:25Z，公开 API 实取） |
| `50541148293` | Secret scan | `f2648b0286b1c034231191015195bbc094b58e90` | W141 修复批1 tip（success；`created` 2026-12-19T21:20:25Z，公开 API 实取 completed/success/push） |
| `50543155405` | Build | `4c982fb694613ad77dcd777bc869f63f85cd87f4` | W141 修复批2 tip（**success——五 job 全 success = 本波唯一绿 Build 代码提交**：Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；本提交 = W141 code_tree 回填对象；`created` 2026-12-19T21:40:28Z，公开 API 实取 completed/success/push） |
| `50543155273` | Secret scan | `4c982fb694613ad77dcd777bc869f63f85cd87f4` | W141 修复批2 tip（success；`created` 2026-12-19T21:40:28Z，公开 API 实取 completed/success/push） |
| `50543961497` | Build | `ee2087002c2f143fb4d7ab01c88cf40ea2230bf6` | W141 收尾批 tip（五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；收尾批含 evidence ⇒ 双行；⑩ attest + spec-truth + ⑯-d 首次全量行使通过；`created` 2026-12-19T21:48:38Z，公开 API 实取 completed/success/push） |
| `50543961582` | Secret scan | `ee2087002c2f143fb4d7ab01c88cf40ea2230bf6` | W141 收尾批 tip（success；`created` 2026-12-19T21:48:38Z，公开 API 实取 completed/success/push。本行 commit = W141 波次真 tip，由 W142 首笔承接） |
| `50560047025` | Build | `107e994125927981ac5569e819da685d263c39ad` | W142 主批 tip（**Build 红如实登记**：verify-manifests BAD——主批内 numbers.json 收窄 verify 源 pattern 发生在 gen-manifest 之后 ⇒ MANIFEST 哈希过期（rows=16 verified=15）；修复批1 重生成；红 run 不销不掩；`created` 2026-12-20T00:33:34Z，公开 API 实取） |
| `50560047092` | Secret scan | `107e994125927981ac5569e819da685d263c39ad` | W142 主批 tip（success；`created` 2026-12-20T00:33:34Z，公开 API 实取 completed/success/push） |
| `50560926010` | Build | `5647ab39b3990eea12e9ac12ef26345861ce2e37` | W142 修复批1 tip（**success——五 job 全 success = 本波唯一绿 Build 代码提交**：Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；本提交 = W142 code_tree 回填对象；`created` 2026-12-20T00:43:56Z，公开 API 实取 completed/success/push） |
| `50560925956` | Secret scan | `5647ab39b3990eea12e9ac12ef26345861ce2e37` | W142 修复批1 tip（success；`created` 2026-12-20T00:43:56Z，公开 API 实取 completed/success/push） |
| `50562048709` | Build | `d657c9e9f4e717bb61f0de336aac7716e3a19395` | W142 收尾批 tip（success——五 job 全 success：Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan；⑩ attest + spec-truth + ⑯-d 内容稳定锚全量行使通过；`created` 2026-12-20T00:55:56Z，公开 API 实取 completed/success/push。本行 commit = W142 波次真 tip，由 W143 首笔承接） |
| `50562048760` | Secret scan | `d657c9e9f4e717bb61f0de336aac7716e3a19395` | W142 收尾批 tip（success；`created` 2026-12-20T00:55:56Z，公开 API 实取 completed/success/push） |
| `50587558949` | Build | `c8e534cf805f5efaef99b557be879cedd5816530` | W143 主批 tip（**failure 如实登记**——verify-manifests BAD(hash)：numbers.json 收窄 verify 源 pattern 发生在 gen-manifest 之后 ⇒ MANIFEST 哈希过期 rows=13 verified=12；W142 同款教训重演）；`created` 2026-12-20T05:45:39Z，公开 API 实取 completed/failure/push |
| `50587558943` | Secret scan | `c8e534cf805f5efaef99b557be879cedd5816530` | W143 主批 tip（success；`created` 2026-12-20T05:45:39Z，公开 API 实取 completed/success/push） |
| `50589821376` | Build | `c71fdb39d8feed19193f7ce19bda72f6a0a66a53` | W143 修复批2 tip（**failure 如实登记**——G16 中文硬编码 VIOLATION（fail 消息含中文）+ verify-manifests BAD(hash)（numbers line_cap 对齐后未重生成 MANIFEST，第三次同款））；`created` 2026-12-20T06:12:11Z，公开 API 实取 completed/failure/push |
| `50589821341` | Secret scan | `c71fdb39d8feed19193f7ce19bda72f6a0a66a53` | W143 修复批2 tip（**failure 如实登记**——3b-ext：g4 残留本机路径字面 4 处（脱敏正则漏小写形态））；`created` 2026-12-20T06:12:11Z，公开 API 实取 completed/failure/push |
| `50590489210` | Build | `170ad1cd35f75488cf6499bfe2af0604007810a8` | W143 修复批3 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批2 双 run 应登未登）；`created` 2026-12-20T06:19:45Z，公开 API 实取 completed/failure/push |
| `50590489167` | Secret scan | `170ad1cd35f75488cf6499bfe2af0604007810a8` | W143 修复批3 tip（success——3b-ext 脱敏修复生效）；`created` 2026-12-20T06:19:45Z，公开 API 实取 completed/success/push |
| `50591223112` | Build | `419837801c1b95a06e79ceadccc55726b501a21f` | W143 修复批4 tip（**success 五 job 全 success——本波唯一绿 Build 代码提交候选 = code_tree 回填对象**；`created` 2026-12-20T06:28:01Z，公开 API 实取 completed/success/push） |
| `50591223170` | Secret scan | `419837801c1b95a06e79ceadccc55726b501a21f` | W143 修复批4 tip（**failure 如实登记**——3b-ext：ledger/w105/handoff 注记复述了 g4 漏脱敏的本机路径字面，3b-ext 扫全树含 docs）；`created` 2026-12-20T06:28:02Z，公开 API 实取 completed/failure/push |
| `50597219634` | Build | `81af6d8deb387280a6107f829232d746bc44b196` | W143 修复批5 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批4 双 run 应登未登）；`created` 2026-12-20T07:35:55Z，公开 API 实取 completed/failure/push |
| `50597219601` | Secret scan | `81af6d8deb387280a6107f829232d746bc44b196` | W143 修复批5 tip（success——3b-ext 措辞修复生效）；`created` 2026-12-20T07:35:55Z，公开 API 实取 completed/success/push |
| `50597841792` | Build | `f0f3b359e4921d337b53779ea71417650652f762` | W143 修复批6 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批5 双 run 应登未登）；`created` 2026-12-20T07:43:10Z，公开 API 实取 completed/failure/push |
| `50597841777` | Secret scan | `f0f3b359e4921d337b53779ea71417650652f762` | W143 修复批6 tip（success）；`created` 2026-12-20T07:43:10Z，公开 API 实取 completed/success/push |
| `50598826535` | Build | `071a6aa5c9a984647d871ddf9aba4e7183dd1caa` | W143 收尾批 tip（**success 双 run 全绿**——W144 首笔按契约㉒ 补登记）；`created` 2026-12-20T07:54:31Z，公开 API 实取 completed/success/push |
| `50598826549` | Secret scan | `071a6aa5c9a984647d871ddf9aba4e7183dd1caa` | W143 收尾批 tip（success——W144 首笔按契约㉒ 补登记）；`created` 2026-12-20T07:54:31Z，公开 API 实取 completed/success/push |
| `50611316362` | Build | `fd33cbb3518277008181ffb149ef91a329ff4d35` | W144 主批 tip（**failure 如实登记**——G10 LiquidGlassModifier.kt 610>600 + G11 liquidGlass() 171>120 + Unit tests selftest-paper-latest 缺 g6 纸 fail-closed）；`created` 2026-12-20T10:06:46Z，公开 API 实取 completed/failure/push |
| `50611316377` | Secret scan | `fd33cbb3518277008181ffb149ef91a329ff4d35` | W144 主批 tip（**failure 如实登记**——3b-ext：g5_typing.txt 首行设备标识形态命中，修复批改占位描述）；`created` 2026-12-20T10:06:46Z，公开 API 实取 completed/failure/push |
| `50621402470` | Build | `1619cff7885793a06ff3755e1c90110d57ea30cf` | W144 修复批1 tip（**failure 如实登记**——G11 liquidGlass() 125>120（G11 统计含签名至闭括号，拆分后仍差 5 行）+ Unit tests selftest-paper-latest 缺 g6 纸 fail-closed；G10 已复位 47988）；`created` 2026-12-20T11:51:31Z，公开 API 实取 completed/failure/push |
| `50621402411` | Secret scan | `1619cff7885793a06ff3755e1c90110d57ea30cf` | W144 修复批1 tip（success——g5 脱敏修复生效）；`created` 2026-12-20T11:51:31Z，公开 API 实取 completed/success/push |
| `50622121115` | Build | `2ad177a9d0905e8723ae84ede51e2a69ff926f53` | W144 修复批2 tip（**failure 如实登记**——仅 Unit tests selftest-paper-latest 缺 g6 纸（selftest 33m 独占后台运行中）；**Arch guard 绿 = G10/G11 复位**（liquidGlass() 110≤120）、Assemble/Secret/Lint 绿；本批 = 本波最后代码提交）；`created` 2026-12-20T11:58:55Z，公开 API 实取 completed/failure/push |
| `50622121060` | Secret scan | `2ad177a9d0905e8723ae84ede51e2a69ff926f53` | W144 修复批2 tip（success）；`created` 2026-12-20T11:58:55Z，公开 API 实取 completed/success/push |
| `50624181517` | Build | `b214951b0f5212e26afec5a7a4298b07b7708836` | W144 修复批3 tip（**failure 如实登记**——paper-binding BASE 绑定：纸 head 须 == index base（071a6aa），g6 纸 head 当时=fd33cbb 不符；Arch guard/Secret/Lint/Assemble 绿）；`created` 2026-12-20T12:19:12Z，公开 API 实取 completed/failure/push |
| `50624181560` | Secret scan | `b214951b0f5212e26afec5a7a4298b07b7708836` | W144 修复批3 tip（success）；`created` 2026-12-20T12:19:12Z，公开 API 实取 completed/success/push |
| `50624989219` | Build | `a7184788adc48553649135be039a0b1a61ebc352` | W144 修复批4 tip（**failure 如实登记**——paper-binding：g6 commit=fd33cbb 具体值而 index code_tree 仍 pending（互斥状态）；Arch guard/Secret/Lint/Assemble 绿）；`created` 2026-12-20T12:27:00Z，公开 API 实取 completed/failure/push |
| `50624989148` | Secret scan | `a7184788adc48553649135be039a0b1a61ebc352` | W144 修复批4 tip（success）；`created` 2026-12-20T12:27:00Z，公开 API 实取 completed/success/push |
| `50629097050` | Build | `befd87cb441a3a329b54711218d51cb1f1cbddd4` | W144 修复批5 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批4 双 run 应登未登（修复批6 推送时 BASE 链检查）；g6 BASE clone 重跑 52/52 自洽 OK）；`created` 2026-12-20T13:07:26Z，公开 API 实取 completed/failure/push |
| `50629097052` | Secret scan | `befd87cb441a3a329b54711218d51cb1f1cbddd4` | W144 修复批5 tip（success）；`created` 2026-12-20T13:07:26Z，公开 API 实取 completed/success/push |
| `50629864560` | Build | `7bf2cc12bbf9af4e9e7a7cbe765ca6eff9b65999` | W144 修复批6 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批5 双 run 应登未登；verify-manifests 87/1193 rc=0 + g6 自洽 OK + paper-timeline 过）；`created` 2026-12-20T13:14:55Z，公开 API 实取 completed/failure/push |
| `50629864539` | Secret scan | `7bf2cc12bbf9af4e9e7a7cbe765ca6eff9b65999` | W144 修复批6 tip（success）；`created` 2026-12-20T13:14:55Z，公开 API 实取 completed/success/push |
| `50630604419` | Build | `1c8597256a20fa2da7e49c5f80d892cb3b4f11fa` | W144 修复批7 tip（**failure 如实登记**——number-reconcile 首次真跑暴露 numbers.json wave 声明 144(数字) != 目标波 w144；verify-manifests 87/1193 rc=0 + run 登记 2/2 过）；`created` 2026-12-20T13:21:58Z，公开 API 实取 completed/failure/push |
| `50630604327` | Secret scan | `1c8597256a20fa2da7e49c5f80d892cb3b4f11fa` | W144 修复批7 tip（success）；`created` 2026-12-20T13:21:58Z，公开 API 实取 completed/success/push |
| `50631362584` | Build | `f29d87d43aa879d84a8b13603d9ba9cef3212345` | W144 修复批8 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批7 双 run 应登未登；number-reconcile wave 已修、verify 全过）；`created` 2026-12-20T13:29:27Z，公开 API 实取 completed/failure/push |
| `50631362570` | Secret scan | `f29d87d43aa879d84a8b13603d9ba9cef3212345` | W144 修复批8 tip（success）；`created` 2026-12-20T13:29:27Z，公开 API 实取 completed/success/push |
| `50632073284` | Build | `f45f11f28caa52221a4f9453774352bf8ef9975c` | W144 修复批9 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批7 双 run 应登未登；number-reconcile 已到指纹步）；`created` 2026-12-20T13:36:12Z，公开 API 实取 completed/failure/push |
| `50632073309` | Secret scan | `f45f11f28caa52221a4f9453774352bf8ef9975c` | W144 修复批9 tip（success）；`created` 2026-12-20T13:36:12Z，公开 API 实取 completed/success/push |
| `50632874305` | Build | `0859421c88e1815a3c1a6542f7a8024aaf656ca7` | W144 修复批10 tip（**failure 如实登记**——UNREGISTERED_RUN：修复批9 双 run 应登未登；number-reconcile 指纹已对齐（Ordinal c3dce642），verify 全过）；`created` 2026-12-20T13:44:06Z，公开 API 实取 completed/failure/push |
| `50632874407` | Secret scan | `0859421c88e1815a3c1a6542f7a8024aaf656ca7` | W144 修复批10 tip（success）；`created` 2026-12-20T13:44:06Z，公开 API 实取 completed/success/push |
| `50633521224` | Build | `fb6c048dab21c47a580830dd5bebb3f4b9503aff` | W144 修复批11 tip（**failure 如实登记**——CI 全量 test :core-design:testDebugUnitTest 2 例红：GlassTintCallSitesTest / WallpaperScrimContrastTest 源码钉仍指 LiquidGlassModifier.kt（拆分后字面已迁 GlassRenderCache.kt）；number-reconcile 绿 + attest NOTE + run 登记全过）；`created` 2026-12-20T13:50:25Z，公开 API 实取 completed/failure/push |
| `50633521166` | Secret scan | `fb6c048dab21c47a580830dd5bebb3f4b9503aff` | W144 修复批11 tip（success）；`created` 2026-12-20T13:50:25Z，公开 API 实取 completed/success/push |
| `50634789920` | Build | `da967a8a425505a740b2f57c7e55050d1673011b` | W144 修复批12 tip（**success 五 job 全绿——本波唯一绿 Build 代码提交 = code_tree 回填对象**；Arch guard / Unit tests / Secret / Lint / Assemble 全 success）；`created` 2026-12-20T14:02:33Z，公开 API 实取 completed/success/push |
| `50634789929` | Secret scan | `da967a8a425505a740b2f57c7e55050d1673011b` | W144 修复批12 tip（success）；`created` 2026-12-20T14:02:33Z，公开 API 实取 completed/success/push |
| `50635757140` | Build | `b94b7f62759ee0ddfa38a46c95ea7395da52b9a2` | W144 收尾批2 tip（**failure 如实登记**——⑯-d paper-stability：g6 dirty 行在收尾批被改写（白名单只许回填 commit / 更新 at / 追加行）；number-reconcile 绿 + attest 已到执行）；`created` 2026-12-20T14:12:19Z，公开 API 实取 completed/failure/push |
| `50635757094` | Secret scan | `b94b7f62759ee0ddfa38a46c95ea7395da52b9a2` | W144 收尾批2 tip（success）；`created` 2026-12-20T14:12:19Z，公开 API 实取 completed/success/push |
| `50636499764` | Build | `2a47bd633a1ae1290742971b42ae50e9cb2c4d3c` | W144 收尾批3 tip（**failure 如实登记**——UNREGISTERED_RUN：收尾批2 双 run 应登未登；verify-manifests 全过 + g6 自洽 OK）；`created` 2026-12-20T14:19:19Z，公开 API 实取 completed/failure/push |
| `50636499789` | Secret scan | `2a47bd633a1ae1290742971b42ae50e9cb2c4d3c` | W144 收尾批3 tip（success）；`created` 2026-12-20T14:19:19Z，公开 API 实取 completed/success/push |
| `50637361734` | Build | `a5cd07eb288022b1bbde4b2609073c57a193ea71` | W144 收尾批4 tip（**success 五 job 全绿——⑩ attest OK run=50634789920 selftest=52/52 PASS + verify 87/1193 rc=0**）；`created` 2026-12-20T14:27:05Z，公开 API 实取 completed/success/push |
| `50637361683` | Secret scan | `a5cd07eb288022b1bbde4b2609073c57a193ea71` | W144 收尾批4 tip（success）；`created` 2026-12-20T14:27:05Z，公开 API 实取 completed/success/push |
| `50638278610` | Secret scan | `cf895bacda97c41957f672df7b192d77cfb24e0f` | W144 收尾批5 tip（success；纯 docs 不触发 Build ⇒ 仅 Secret 单行；W145 首笔按契约㉒ 补登）；`created` 2026-12-20T14:35:38Z，公开 API 实取 completed/success/push |
| `50655918519` | Build | `d39ecce34d50ec7d7b379b961ef476fc5becf685` | W145 主批 tip（**success 五 job 全绿——Arch guard / Unit tests / Lint / Assemble / Secret scan**）；`created` 2026-12-20T17:20:10Z，公开 API 实取 completed/success/push |
| `50655918528` | Secret scan | `d39ecce34d50ec7d7b379b961ef476fc5becf685` | W145 主批 tip（success）；`created` 2026-12-20T17:20:10Z，公开 API 实取 completed/success/push |
| `50656467179` | Build | `26f24e5a849fb41ac1ec7689f8e36746a6162f20` | W145 收尾批 tip（success 五 job 全绿；code_tree 回填 + 终态 verify 纸批）；`created` 2026-12-20T17:25:14Z，公开 API 实取 completed/success/push（W146 首笔按契约㉒ 补登） |
| `50656467260` | Secret scan | `26f24e5a849fb41ac1ec7689f8e36746a6162f20` | W145 收尾批 tip（success）；`created` 2026-12-20T17:25:14Z，公开 API 实取 completed/success/push（W146 首笔按契约㉒ 补登） |
| `50690381983` | Build | `957420614fd45043511179ea9ad6652f824ed8d4` | W146 主批 tip（**success 五 job 全绿——Arch guard (29 guards + mutation selftest) / Unit tests 1381 / Lint / Assemble / Secret scan**）；`created` 2026-12-20T22:45:10Z，公开 API 实取 completed/success/push |
| `50690382082` | Secret scan | `957420614fd45043511179ea9ad6652f824ed8d4` | W146 主批 tip（success）；`created` 2026-12-20T22:45:10Z，公开 API 实取 completed/success/push |
| `50690810747` | Build | `c6311acb63d803810d038d3dd925d899754f7635` | W146 收尾批 tip（success 五 job 全绿；code_tree 回填 + 终态 verify 纸批）；`created` 2026-12-20T22:49:30Z，公开 API 实取 completed/success/push（W147 首笔按契约㉒ 补登） |
| `50690810864` | Secret scan | `c6311acb63d803810d038d3dd925d899754f7635` | W146 收尾批 tip（success）；`created` 2026-12-20T22:49:30Z，公开 API 实取 completed/success/push（W147 首笔按契约㉒ 补登） |
| `50711821556` | Build | `ab2c50b29b4dad12f60e81217a62640ef84e0f18` | W147 主批 tip（**success 五 job 全绿——Arch guard (29 guards + mutation selftest) / Unit tests 1383 / Lint / Assemble / Secret scan**）；`created` 2026-12-21T02:05:39Z，公开 API 实取 completed/success/push |
| `50711821549` | Secret scan | `ab2c50b29b4dad12f60e81217a62640ef84e0f18` | W147 主批 tip（success）；`created` 2026-12-21T02:05:39Z，公开 API 实取 completed/success/push |
| `50712413372` | Build | `2a02f60668bd0a72766c21cc8f9cb748f76f2569` | W147 收尾批 tip（**success 五 job 全绿——Assemble Debug / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests / Secret scan；code_tree 回填 + 终态 verify 纸批**）；`created` 2026-12-21T02:10:38Z，公开 API 实取 completed/success/push（W148 首笔按契约㉒ 补登） |
| `50712413387` | Secret scan | `2a02f60668bd0a72766c21cc8f9cb748f76f2569` | W147 收尾批 tip（success）；`created` 2026-12-21T02:10:38Z，公开 API 实取 completed/success/push（W148 首笔按契约㉒ 补登） |
| `50742595700` | Build | `475dfd6d4f66c91ed126d7ce308b6fa55a2b6b6b` | W148 主批 tip（**success 五 job 全绿——Assemble Debug / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests 1387 / Secret scan**）；`created` 2026-12-21T06:24:05Z，公开 API 实取 completed/success/push |
| `50742595940` | Secret scan | `475dfd6d4f66c91ed126d7ce308b6fa55a2b6b6b` | W148 主批 tip（success）；`created` 2026-12-21T06:24:05Z，公开 API 实取 completed/success/push |
| `50743868190` | Build | `997dab41e683d7a07d960f55280112eba0c77cbd` | W148 收尾批 tip（**success 五 job 全绿——Assemble Debug / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests 1387 / Secret scan；code_tree 回填 475dfd6d + attest OK（run=50742595700 selftest=52/52）+ spec-truth OK 全量行使 + 终态 verify 纸批**）；`created` 2026-12-21T06:33:23Z，公开 API 实取 completed/success/push（W149 首笔按契约㉒ 补登） |
| `50743868110` | Secret scan | `997dab41e683d7a07d960f55280112eba0c77cbd` | W148 收尾批 tip（success）；`created` 2026-12-21T06:33:23Z，公开 API 实取 completed/success/push（W149 首笔按契约㉒ 补登） |
| `50754127264` | Build | `e93600ee423d758732338c1c532b2fd10de67ba4` | W149 主批 tip（**success 五 job 全绿——Assemble Debug (JDK 21) / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests 1388 / Secret scan**）；`created` 2026-12-21T07:46:48Z，公开 API 实取 completed/success/push |
| `50754127229` | Secret scan | `e93600ee423d758732338c1c532b2fd10de67ba4` | W149 主批 tip（success）；`created` 2026-12-21T07:46:48Z，公开 API 实取 completed/success/push |
| `50755190135` | Build | `0d596912aad42957326e9e9fce58bd99fb9e5cd4` | W149 收尾批 tip（**success 五 job 全绿——Assemble Debug (JDK 21) / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests 1388 / Secret scan；code_tree 回填 e93600ee + attest OK（run=50754127264 selftest=52/52）+ spec-truth OK 全量行使 + 终态 verify 纸批**）；`created` 2026-12-21T07:54:20Z，公开 API 实取 completed/success/push（W150 首笔按契约㉒ 补登） |
| `50755190271` | Secret scan | `0d596912aad42957326e9e9fce58bd99fb9e5cd4` | W149 收尾批 tip（success）；`created` 2026-12-21T07:54:20Z，公开 API 实取 completed/success/push（W150 首笔按契约㉒ 补登） |
| `50764476435` | Build | `16adb0981029c375c479bbad3433e0d5188f9b55` | W150 主批 tip（**success 五 job 全绿——Unit tests 1389 / Assemble Debug (JDK 21) / Arch guard (29 guards + mutation selftest) / Lint (baseline gate) / Secret scan**）；`created` 2026-12-21T08:54:45Z，公开 API 实取 completed/success/push |
| `50764476449` | Secret scan | `16adb0981029c375c479bbad3433e0d5188f9b55` | W150 主批 tip（success）；`created` 2026-12-21T08:54:45Z，公开 API 实取 completed/success/push |
| `50765622073` | Build | `de6734fec5bd7884e2268c05c8478de737956645` | W150 收尾批 tip（**success 五 job 全绿——Assemble Debug (JDK 21) / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests 1389 / Secret scan；code_tree 回填 16adb098 + attest OK（run=50764476435 selftest=52/52）+ spec-truth OK 全量行使 + 终态 verify 纸批**）；`created` 2026-12-21T09:01:56Z，公开 API 实取 completed/success/push（W151 首笔按契约㉒ 补登） |
| `50765622091` | Secret scan | `de6734fec5bd7884e2268c05c8478de737956645` | W150 收尾批 tip（success）；`created` 2026-12-21T09:01:56Z，公开 API 实取 completed/success/push（W151 首笔按契约㉒ 补登） |
| `50784959767` | Build | `a7e463513004b3ad7e87c3462e4141a651ecb6b8` | W151 主批 tip（**success 五 job 全绿——Arch guard (29 guards + mutation selftest) / Secret scan (gitleaks + trufflehog) / Unit tests 1391 / Assemble Debug (JDK 21) / Lint (baseline gate)**）；`created` 2026-12-21T10:55:17Z，公开 API 实取 completed/success/push |
| `50784959954` | Secret scan | `a7e463513004b3ad7e87c3462e4141a651ecb6b8` | W151 主批 tip（success）；`created` 2026-12-21T10:55:17Z，公开 API 实取 completed/success/push |

本波自身 tip run 由下一波首笔按契约㉒ 分支补登记（本波一次 push，不硬写本波 tip）。【W106 订正】上句「下一波」已由 W106 首笔兑现：本波（W105）tip `dc39eb5` 双 run `48081922462` / `48081922542` 已补入本表，四字段公开 API 实取 completed/success/push@`dc39eb5`；差集实测见 `evidence/raw/w106/g0_ci_runs_w106.txt`。【W107 订正】W106 tip `c9acb25` 双 run `48097487431` / `48097487858` 已由 W107 首笔补入本表（公开 API 实取 completed/success/push@`c9acb255`，`created` 2026-12-08T15:45:35Z / 15:45:36Z）；索引见 `evidence/raw/w107/g0_errata_index_w107.txt` §三。【W108 订正】W107 tip `d771e9a` 双 run `48119355752`（Build，五 job 全 success）/ `48119355889`（Secret scan）由 W108 首笔补入本表（公开 API 实取 completed/success/push@`d771e9a7`，`created` 2026-12-08T17:31:45Z）；索引见 `evidence/raw/w108/g0_ci_runs_w108.txt` §一。【W109 补登】W108 tip `3532d06` 双 run `48262275497`（Build，五 job 全 success：Arch guard / Unit tests / Secret scan / Lint / Assemble）/ `48262275288`（Secret scan）由 W109 首笔补入本表（公开 API 实取 completed/success/push@`3532d06`，`created` 2026-12-09T08:35:23Z）；索引见 `evidence/raw/w109/g0_ci_runs_w109.txt` §一。【W110 补登】W109 tip `8140b57` 双 run `48331472320`（Build）/ `48331472298`（Secret scan）由 W110 首笔补入本表（公开 API 实取 completed/success/push@`8140b578`，`created` 2026-12-09T15:03:29Z）；索引见 `evidence/raw/w110/g0_ci_runs_w110.txt` §一。【W111 补登】W110 两批结构三 run 由 W111 首笔补入本表：主批 `d805b51` 双 run `48359758767`（Build，五 job 全 success）+ `48359758887`（Secret scan，公开 API 实取 completed/success/push@`d805b51f`，`created` 2026-12-09T17:17:19Z）——主批含 evidence/raw/w110 ⇒ 分支① 双行；收尾批 `100c3ec9` 纯 docs ⇒ 分支② 仅 Secret 单行 `48360401385`（completed/success/push@`100c3ec9`，`created` 2026-12-09T17:20:27Z）。W110 派单卡曾把主批误称「本波 tip」且四份交付件全无收尾批 run 待办（外审 P1），本行按「主批 + 收尾批」两段口径一次补齐；差集实测见 `evidence/raw/w111/g0_ci_runs_w111.txt`。【W111 结构订正】W111 为两批结构且**收尾批含 evidence（.txt）⇒ Build 触发**，verify step 查 BASE_SHA（= 主批 tip `5fab0c3`）的 run 登记 ⇒ 按旧契约「本波 tip 归下一波」则必红（收尾批 Build `48488023962` 实红，红因 = 结构性坑非代码缺陷）。处置：主批 tip 双 run 与收尾批双 run 均在**修复提交内**同波补登记（run 已完成、四字段公开 API 实取，属事实补录）；契约㉒ 增补第三分支——**收尾批含 evidence ⇒ 主批 tip run 须同波登记**（否则 CI verify 必红），W112 起按三分支口径执行。【W112 补登 + 用户裁决】W111 为四批结构（主批 `5fab0c3` → 收尾 `a5c20e9` → 修复 `4934a46` → 收尾补记 `3891502`）：修复批双 run `48489150420`（Build，五 job 全 success）/ `48489150404`（Secret scan）+ 收尾补记 tip（纯 docs ⇒ 仅 Secret 单行）`48489883403` 由 W112 首笔补入本表（公开 API 实取 completed/success/push@`4934a462`、`38915021`，`created` 2026-12-10T06:39:43Z / 06:45:05Z）；W111 交付件曾把修复批误称「最终 tip」而真 tip `3891502` 全树 0 命中（外审 P1 第十二次循环）。**用户字面（W112）**：收尾批一含 evidence 就红这件事「以简要的方式直接不管（即此批红也可以算通过）」——收尾批结构性红不再要求当波修复闭环，红 run 如实登记即可；tip run 登记仍按「末批 tip 由下一波首笔补登记」执行（三选项终局裁决仍待字面、不代裁）。【W113 补登】W112 为**单笔提交** `3ca5c92`（含 evidence/raw/w112 ⇒ Build+Secret 双行，契约㉒ 分支①）：双 run `48557363523`（Build，五 job 全 success）/ `48557363153`（Secret scan）由 W113 首笔补入本表（公开 API 实取 completed/success/push@`3ca5c922`，`created` 2026-12-10T13:32:10Z）；索引见 `evidence/raw/w113/g0_ci_runs_w113.txt`。本波（W113）自身 tip run 由 W114 首笔按契约㉒ 分支补登记。【W114 补登 + 同波补录】W114 为两批结构（主批 `f2b7b1a` → 收尾批）：主批双 run `48761012225`（Build，五 job 全 success，首推即绿）/ `48761012278`（Secret scan）按契约㉒ 第三分支由**本波收尾批**同波补入本表（公开 API 实取 completed/success/push@`f2b7b1a0`，`created` 2026-12-11T10:09:55Z）；索引见 `evidence/raw/w114/g0_ci_runs_w114.txt`。本波收尾批 tip run 由 W115 首笔补登记。【W115 补登】W114 收尾批（**真 tip**，交付锚）`09212c5` 双 run `48762681051`（Build，五 job 全 success）/ `48762680781`（Secret scan）已由 W115 首笔补入本表（公开 API 实取 completed/success/push@`09212c542`，`created` 2026-12-11T10:20:22Z）；差集实测见 `evidence/raw/w115/g0_ci_runs_w115.txt`。【W116 补登 + 交付锚闭包】W115 收尾批 **真 tip** `2d686cc` 双 run `48791357815`（Build，五 job 全 success）/ `48791357728`（Secret scan）由 W116 首笔补入本表（公开 API 实取 completed/success/push@`2d686cc005`，`created` 2026-12-11T13:22:21Z / 13:22:20Z）；索引见 `evidence/raw/w116/g0_ci_runs_w116.txt`。**交付锚闭包（外审 EXT-B P1-2 / EXT-C P2-5 / EXT-E P2 三源同向）**：提交不能包含自己的 sha（自指悖论），故「最终证据树」改为**链式承接**——每批 index ① 的 `prev_final_evidence_tree` 钉上一批的收尾批 commit，且该值必须在本表命中（判据 ⑪ 机器对账，外部真值 = 本表 run head_sha）。W115 终态 = `2d686cc`，由 W116 index 承接；W115 自身 index 为锁件，**不回改**（散文本历史形态登记豁免）。本波（W116）自身 tip run 由 W117 首笔补登记。【W117 补登 + 登记表 40 位化】W116 收尾批 **真 tip** `fda365d` 双 run `48808806958`（Build，五 job 全 success）/ `48808806931`（Secret scan）由 W117 首笔补入本表（公开 API 实取 completed/success/push@`fda365dc3`，`created` 2026-12-11T15:01:38Z）；索引见 `evidence/raw/w117/g0_ci_runs_w117.txt`。同笔（E-117-01，外审四源 P1）：本表 head 列**全量回填 40 位 hex**（本地 git 历史实取，37 行），判据 ⑪ 同步收紧为**全 40 位全串比对 + git 对象库锚**（W116 的前 7 位前缀口径留下第 8–40 位手抄错位不红的 28-bit 缺口）。本波（W117）自身 tip run 由 W118 首笔补登记。【W117 同波补录】W117 主批 `bb5f777` 双 run `48934539984`（Build，五 job 全 success，首推即绿）/`48934539969`（Secret scan）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`bb5f7772766e`，`created` 2026-12-12T05:08:07Z）。本波收尾批 tip run 由 W118 首笔补登记。【W118 补登】W117 收尾批 **真 tip** `c645a9a0` 双 run `48935124022`（Build，五 job 全 success）/ `48935123970`（Secret scan）由 W118 首笔补入本表（公开 API 实取 completed/success/push@`c645a9a00`，`created` 2026-12-12T05:14:31Z）；索引见 `evidence/raw/w118/g0_ci_runs_w118.txt`。本波（W118）自身 tip run 由 W119 首笔补登记。【W118 同波补录】W118 主批 `4a657ce` 双 run `48956738300`（Build，五 job 全 success，首推即绿）/`48956738531`（Secret scan）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`4a657ce3da6a`，`created` 2026-12-12T09:11Z 前后）。本波收尾批 tip run 由 W119 首笔补登记。【W119 补登】W118 收尾批 **真 tip** `44b1a7bd` 双 run `48957520827`（Build，五 job 全 success）/ `48957520854`（Secret scan）由 W119 首笔补入本表（公开 API 实取 completed/success/push@`44b1a7bdce27`，`created` 2026-12-12T09:24:52Z）；索引见 `evidence/raw/w119/g0_ci_runs_w119.txt`。W118 交付件遗留的两处数字分裂（派单卡 APK 字节数 / Python 单测条数）与复核命令形态由 W119 勘误回填登记，不回改 W118 证据锁件。【W123 补登】W122 收尾批 **真 tip** `0237678` 双 run `49091071261`（Build，五 job 全 success）/ `49091071249`（Secret scan）由 W123 首笔补入本表（公开 API 实取 completed/success/push@`02376781b`，`created` 2026-12-13T09:10:00Z）；索引见 `evidence/raw/w123/g0_ci_runs_w123.txt`。本波（W123）自身 tip run 由 W124 首笔补登记。

【W139 首笔补登】W138 最终收尾批 **真 tip** `b8a0d50` Secret run `50479918137` 由 W139 首笔补入本表（公开 API 实取 completed/success/push@`b8a0d505`，`created` 2026-12-19T11:07:53Z；纯 docs 不触发 Build ⇒ 仅 Secret 单行）；索引见 `evidence/raw/w139/index.md` §①。本波（W139）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W139 收尾批回填】W139 主批 `8129141` 双 run `50489644014`（Build，五 job 全 success）/ `50489644008`（Secret scan，success）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`8129141c`，`created` 2026-12-19T12:52:06Z；主批含 evidence/raw/w139 ⇒ 双行；首推即绿，本提交 = 唯一绿 Build 代码提交 = code_tree 回填对象）。本波收尾批自身 tip run 由下一波首笔按契约㉒ 补登记。

【W140 首笔补登】W139 收尾批 **真 tip** `c87dba9` 双 run `50490090177`（Build，五 job 全 success）/`50490090127`（Secret scan，success）由 W140 首笔补入本表（公开 API 实取 completed/success/push@`c87dba912`，`created` 2026-12-19T12:57:01Z）；索引见 `evidence/raw/w140/index.md` §①。本波（W140）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W140 同波补录】W140 主批 `32cef96` 双 run `50508987267`（Build，五 job 全 success）/`50508987227`（Secret scan，**failure 如实登记**——w46-ledger-symbol-check 旧测试名反引号 RED）与修复批1 `6d9a742`（docs-only）Secret run `50509202060`（success）由本波收尾批同波补入本表（公开 API 实取 completed/push@`32cef967` / `6d9a742c`，`created` 2026-12-19T16:07:31Z / 16:09:39Z）。本波收尾批自身 tip run 由下一波首笔按契约㉒ 补登记。

【W141 首笔补登】W140 收尾批 **真 tip** `1b4d9d7` 双 run `50509550118`（Build，五 job 全 success）/`50509550164`（Secret scan，success）由 W141 首笔补入本表（公开 API 实取 completed/success/push@`1b4d9d7e`，`created` 2026-12-19T16:12:55Z）；索引见 `evidence/raw/w141/index.md` §①。本波（W141）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W141 同波补录】W141 主批 `b97ee12` 双 run `50539749495`（Build，**failure 如实登记**——`register_late_anchor --verify-all` DRIFT L1423：主批全局替换 scanned 2452→2464 时误伤台账 W90 历史 sha 两处）/`50539749497`（Secret scan，success）与修复批1 `f2648b0` 双 run `50541148245`（Build，**failure 如实登记**——UNREGISTERED_RUN：主批双 run 未登记，该批应登而未登）/`50541148293`（Secret scan，success）由本波修复批2 同波补入本表（公开 API 实取 completed/push@`b97ee120` / `f2648b02`，`created` 2026-12-19T21:06:38Z / 21:20:25Z；红 run 不销不掩）。本波（W141）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W141 收尾批回填】W141 修复批2 `4c982fb` 双 run `50543155405`（Build，五 job 全 success——**本波唯一绿 Build 代码提交 = code_tree 回填对象**）/`50543155273`（Secret scan，success）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`4c982fb6`，`created` 2026-12-19T21:40:28Z）。本波收尾批自身 tip run 由下一波首笔按契约㉒ 补登记。

【W142 首笔补登】W141 收尾批 **真 tip** `ee20870` 双 run `50543961497`（Build，五 job 全 success——⑩ attest + spec-truth + ⑯-d 内容稳定锚首次全量行使通过）/`50543961582`（Secret scan，success）由 W142 首笔补入本表（公开 API 实取 completed/success/push@`ee208700`，`created` 2026-12-19T21:48:38Z）；索引见 `evidence/raw/w142/index.md` §①。本波（W142）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W142 同波补录】W142 主批 `107e994` 双 run `50560047025`（Build，**failure 如实登记**——verify-manifests BAD：主批内 numbers.json 收窄 verify 源 pattern 发生在 gen-manifest 之后 ⇒ MANIFEST 哈希过期）/`50560047092`（Secret scan，success）由本波修复批1 同波补入本表（公开 API 实取 completed/push@`107e9941`，`created` 2026-12-20T00:33:34Z；红 run 不销不掩）。本波（W142）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W142 收尾批回填】W142 修复批1 `5647ab3` 双 run `50560926010`（Build，五 job 全 success——**本波唯一绿 Build 代码提交 = code_tree 回填对象**）/`50560925956`（Secret scan，success）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`5647ab39`，`created` 2026-12-20T00:43:56Z）。本波收尾批自身 tip run 由下一波首笔按契约㉒ 补登记。

【W143 首笔补登】W142 收尾批 **真 tip** `d657c9e` 双 run `50562048709`（Build，五 job 全 success——⑩ attest + spec-truth + ⑯-d 内容稳定锚全量行使通过）/`50562048760`（Secret scan，success）由 W143 首笔补入本表（公开 API 实取 completed/success/push@`d657c9e9`，`created` 2026-12-20T00:55:56Z）；索引见 `evidence/raw/w143/index.md` §①。本波（W143）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W143 同波补录】W143 主批 `c8e534c` 双 run `50587558949`（Build，**failure 如实登记**——verify-manifests BAD(hash)：numbers.json 收窄 verify 源 pattern（rows 1187→1185 实测对齐）发生在 gen-manifest 之后 ⇒ MANIFEST 哈希过期 rows=13 verified=12；W142 同款教训第二次重演，修复批1 重生成 MANIFEST 后本地全链绿）/`50587558943`（Secret scan，success）由本波修复批1 同波补入本表（公开 API 实取 completed/push@`c8e534cf`，`created` 2026-12-20T05:45:39Z；红 run 不销不掩）。本波（W143）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W143 修复批2/3 补登】修复批2 `c71fdb3` 双 run `50589821376`（Build，**failure 如实登记**——G16 中文硬编码 + numbers line_cap 对齐后未重生成 MANIFEST 第三次同款）/`50589821341`（Secret scan，**failure 如实登记**——3b-ext g4 残留本机路径字面 4 处（脱敏正则漏小写形态））与修复批3 `170ad1c` 双 run `50590489210`（Build，**failure 如实登记**——UNREGISTERED_RUN：修复批2 双 run 应登未登）/`50590489167`（Secret scan，success——脱敏修复生效）由本波修复批4 同波补入本表（公开 API 实取 completed/push@`c71fdb39` / `170ad1cd`，`created` 2026-12-20T06:12:11Z / 06:19:45Z；红 run 不销不掩）。本波（W143）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W143 修复批4/5 补登】修复批4 `4198378` 双 run `50591223112`（Build，**success 五 job 全 success = 本波唯一绿 Build 代码提交候选 = code_tree 回填对象**）/`50591223170`（Secret scan，**failure 如实登记**——3b-ext 注记复述路径字面）已由修复批6 补入本表（公开 API 实取 completed/push@`41983780`，`created` 2026-12-20T06:28:01Z / 06:28:02Z）。修复批5 `81af6d8` 双 run 由收尾批回填。红 run 不销不掩。

【W143 修复批5/6 补登（收尾批）】修复批5 `81af6d8` 双 run `50597219634`（Build，**failure 如实登记**——UNREGISTERED_RUN：修复批4 双 run 应登未登）/`50597219601`（Secret scan，success——3b-ext 措辞修复生效）与修复批6 `f0f3b35` 双 run `50597841792`（Build，**failure 如实登记**——UNREGISTERED_RUN：修复批5 双 run 应登未登）/`50597841777`（Secret scan，success）由本波收尾批补入本表（公开 API 实取 completed/push@`81af6d8d` / `f0f3b359`，`created` 2026-12-20T07:35:55Z / 07:43:10Z；红 run 不销不掩）。本波（W143）自身 tip run 由下一波首笔按契约㉒ 补登记。

## 六、边界与守恒

- 0 Kotlin 行、0 判据脚本改动；`TOTAL_LINE_CAP 43500` 不解冻；全仓 43463（余 37 不结转）。
- 台账状态列零动（216/53/153/10）；零销账；零新增 G 编号 / CI job / 模块；模块 21。
- MANIFEST_w104 锁 9 件一字未动；本波证据入 `evidence/raw/w105/` 新目录， MANIFEST_w105 锁 8 件（绿纸 late arrival 不锁）。
- 隐私：无截图 / 端点标识 / 设备型号 / serial / 凭据 / 本机路径 / 整段 logcat 入仓；deviceLogTail 仅本波 3 行且过脱敏门；设备侧 logcat 全系统 34358 行未回灌、未入仓。
- 六面生产代码与结构专波顺延（未开工、非「维持现状」），不制造空接口 vacuous 判据。
【W119 同波补录】W119 主批 `f08405fa` 双 run `48968638095`（Build，五 job 全 success）/`48968638094`（Secret scan）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`f08405fa9ae8`，`created` 2026-12-12T11:26:57Z）。本波收尾批 tip run 由 W120 首笔补登记。
【W120 首笔补登】W119 收尾批 **真 tip** `04c51d2c` 双 run `48969215141`（Build，五 job 全 success）/ `48969215195`（Secret scan）由 W120 首笔补入本表（公开 API 实取 completed/success/push@`04c51d2ca0`，`created` 2026-12-12T11:33:13Z）；索引见 `evidence/raw/w120/g0_ci_runs_w120.txt` §一。

【W120 同波补录】W120 主批 `75d14355` 双 run `48986133357`（Build，五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard (29 guards)）/`48986133354`（Secret scan）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`75d14355`，`created` 2026-12-12T14:33:42Z；主批含 evidence/raw/w120 ⇒ Build+Secret 双行，第九层判据在 CI 首次行使即通过）。本波收尾批 tip run 由 W121 首笔补登记。

【W121 首笔补登】W120 收尾批 **真 tip** `baba574f` 双 run `48986759188`（Build，五 job 全 success）/ `48986759285`（Secret scan）由 W121 首笔补入本表（公开 API 实取 completed/success/push@`baba574ff81`，`created` 2026-12-12T14:40:17Z）；索引见 `evidence/raw/w121/g0_ci_runs_w121.txt` §一。本波（W121）自身 tip run 由 W122 首笔补登记。

【W121 同波补录】W121 主批 `f167ba3` 双 run `49029885835`（Build，五 job 全 success——Unit tests / Lint baseline / Assemble Debug / Secret scan / Arch guard (29 guards + mutation selftest)，含 **Emit selftest attestation block (⑩ 轻量形态)** 新 step）/`49029885929`（Secret scan）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`f167ba35c995`，`created` 2026-12-12T21:42:10Z；裁决 1/2 的 CI 对账锚在主批首次行使即通过）。本波收尾批 tip run 由 W122 首笔补登记。

【W122 首笔补登】W121 收尾批 **真 tip** `e9de141` 双 run `49030460066`（Build，五 job 全 success——Arch guard 150812960349 / Unit tests 150812960552 / Lint 150812960581 / Assemble Debug 150812960596 / Secret scan 150812960598；**⑩ 轻量 attestation 与仓外真值源在收尾批 CI 全量路径首次行使通过**：Unit tests job 日志实取 `attest-selftest: OK run=49029885835 head=f167ba35c995 selftest=52/52 PASS` + `spec-truth: OK wave=w121 spec_sha=52ff44f9041c… numbers=aaedcd6a5f2c…`，见 `evidence/raw/w121/g0_ci_runs_w121.txt` 补登段）/ `49030460039`（Secret scan）由 W122 首笔补入本表（公开 API 实取 completed/success/push@`e9de141`，`created` 2026-12-12T21:48:00Z）。本行 commit 即 W121 **最终证据树**，由 W122 index `prev_final_evidence_tree` 承接。

【W123 补登】W122 收尾批 **真 tip** `0237678` 双 run `49091071261`（Build，五 job 全 success）/ `49091071249`（Secret scan）由 W123 补入本表（公开 API 实取 completed/success/push@`02376781b`，`created` 2026-12-13T09:10:00Z）；索引见 `evidence/raw/w123/g0_ci_runs_w123.txt`。【W123 同波补录】W123 为九批连环红结构（主批 `5e74922` 双 run `49117353671`（Build，failure——证据纸锚问题）/ `49117353649`（Secret scan，failure），公开 API 实取 `created` 2026-12-13T13:47:03Z；红链经修复批逐批收口，最终绿 = 收尾批 `b716ea3`（**最终证据树**）双 run `49128058134`（Build，success）/ `49128058018`（Secret scan，success），`created` 2026-12-13T15:30:04Z；终批 `dafdf3d`（文档订正）双 run `49129371313`（Build，success）/ `49129371266`（Secret scan，success），`created` 2026-12-13T15:42:28Z）。本波（W123）自身 tip run 由 W124 首笔补登记。

【W124 补登 + 实取勘误】W123 终批 **真 tip** `dafdf3d` 双 run `49129371313`（Build，success）/ `49129371266`（Secret scan，success）由 W124 首笔补入本表（公开 API 实取 completed/success/push@`dafdf3dc`，`created` 2026-12-13T15:42:28Z）。【W124 同波补录】W124 主批 `a05e9da` 双 run `49147600515`（Build，failure——六 FAULT 证据纸锚）/ `49147600537`（Secret scan，success），`created` 2026-12-13T18:33:54Z；收尾批 `2cfb9fe` 双 run `49148587129`（Build，五 job 全 success）/ `49148587155`（Secret scan，success），`created` 2026-12-13T18:43:16Z；终批 `2d4cc3d`（纯 docs）仅 Secret 单行 `49148878285`（success），`created` 2026-12-13T18:45:57Z。**勘误（公开 API 实取对本波登记纠错）**：本波交付件曾把主批双 run 误记为 `49148587129`/`49148587155`（实为收尾批 `2cfb9fe` 的 run），本行按 API 实取纠正，红 run 不销不掩。W124 终批 `2d4cc3d` 即 W124 **最终证据树**，由 W125 index `prev_final_evidence_tree` 承接。

【W125 补登】W125 主批 `eed99a5` Build `49279304846`（failure，三 FAULT 证据纸锚）+ 修复批 `8bb47f7` Build `49280417469`（failure）+ 修复批2 `deec4bb` Build `49280964590`（failure，三红链已如实登记 w105 前文口径）；**收尾批 `952014a` 双 run `49281575534`（Build，五 job 全 success）/ `49281575495`（Secret scan，success）**，公开 API 实取 completed/success/push@`952014a9`，`created` 2026-12-14T12:02:11Z。本行 commit 即 W125 **最终证据树**，由 W126 index `prev_final_evidence_tree` 承接。本波（W125）自身 tip run 由 W126 首笔补登记——**本行即该补登**（W126 波内落笔）。

【W130 首笔补登】W129 收尾批 **真 tip** `58a87f6` 双 run `49607893405`（Build，五 job 全 success）/ `49607893680`（Secret scan）由 W130 首笔补入本表（公开 API 实取 completed/success/push@`58a87f67`，`created` 2026-12-15T17:52:49Z）；run 实取记录见 `evidence/raw/w130/index.md` §①。本行 commit 即 W129 **最终证据树**，由 W130 index `prev_final_evidence_tree` 承接。本波（W130）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W130 同波补录】W130 主批 `0c4793c` 双 run `49973700319`（Build，五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan，首推即绿）/`49973700347`（Secret scan）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`0c4793cd`，`created` 2026-12-17T04:11:39Z；主批含 evidence/raw/w130 ⇒ Build+Secret 双行）。本波收尾批 tip run 由下一波首笔补登记。

【W131 首笔补登】W130 收尾批 **真 tip** `535e83d` 双 run `49974814058`（Build，五 job 全 success）/ `49974814063`（Secret scan）由 W131 首笔补入本表（公开 API 实取 completed/success/push@`535e83da`，`created` 2026-12-17T04:19:54Z）；run 实取记录见 `evidence/raw/w131/index.md` §①。本行 commit 即 W130 **最终证据树**，由 W131 index `prev_final_evidence_tree` 承接。本波（W131）自身 tip run 由下一波首笔按契约㉒ 补登记。

【W131 同波补录】W131 主批 `bbd37c1` 双 run `50013534016`（Build，failure——五 FAULT 证据纸锚：⑩″ at 时区 ×4 + g6 抬头缺总数声明 + 契约㉒ 承接链未登记）/ `50013534437`（Secret scan，success），公开 API 实取 created 2026-12-17T08:47:02Z；红 run 不销不掩。订正批 `cf80338` 双 run `50015877559`（Build，failure——`RUN_ID_RE` 4 字头正则不认 5 字头新代 run id，`--check-runs` 空输入 rc=2；五 FAULT 本身已全清）/ `50015878131`（Secret scan，success），created 2026-12-17T09:00:51Z。

【W131 收尾批同波补录】W131 订正批2 `cf11b8a` 双 run `50017411337`（Build，五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan）/ `50017411351`（Secret scan）由本波收尾批同波补入本表（公开 API 实取 completed/success/push@`cf11b8a9`，`created` 2026-12-17T09:09:28Z）。本行 commit 即 W131 **唯一 Build 绿提交**（W123 先例口径：代码树锚 = 本波唯一 Build 绿提交），由本波 index `code_tree` 回填。

【W131 收尾批2 同波补录】W131 收尾批 `aae6b89` 双 run `50018993165`（Build，failure——绿纸缺 `at` 行 + g6 纸缺 `commit` 身份行，⑩/⑩″ 在 code_tree 回填后首次全量行使）/ `50018993233`（Secret scan，success），公开 API 实取 created 2026-12-17T09:18:15Z；红 run 不销不掩。两处纸面缺行由收尾批2 按 ⑯-d 身份行白名单补齐（g6 `commit =` 回填 / 绿纸 `at =` `cmd =` 补齐）。

【W131 收尾批3 同波补录】W131 收尾批2 `6a017f0` 双 run `50020266337`（Build，failure——⑩ attest 纸锚：g6 纸缺 `selftest <p>/<t> PASS` 摘要行）/ `50020266426`（Secret scan，success），公开 API 实取 created 2026-12-17T09:25:23Z；红 run 不销不掩。note 摘要行随收尾批3 追加（同值去重口径，与 numbers.json 源不冲突）。

【W131 收尾批4 同波补录】W131 收尾批3 `3b5270a` 双 run `50021536818`（Build，五 job 全 success——Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan）/ `50021536839`（Secret scan）由本波收尾批4 同波补入本表（公开 API 实取 completed/success/push@`3b5270ae`，`created` 2026-12-17T09:32:32Z）。本行 commit 即 W131 **证据面终态**（⑩ attest + spec-truth CI 全量路径首次整波行使通过）；本波实际末批 = 收尾批4（纯文档收口），由 W132 index `prev_final_evidence_tree` 承接。W131 交付判据 = 订正批2 `cf11b8a` 双 run（唯一代码提交锚，已登记）+ 收尾批3 `3b5270a` 双 run（证据面终态锚，本行）。
