# W122 派单卡 — 功能波首波（W9-03 缓存主线 / W11-03 二值订正 + 发现 A + W121 外审 P1/P2 收口）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在继续；老规矩外审报告（四份 W121 报告）；
> 现在开始功能波……只有两波解决排期内的所有问题，任务繁重；排期为 W124 测 MCP，W125 UI 大改波
> （如果 MCP 问题需要修复则 W126 以上为 UI 大改波）；MCP 现在暂不测试；老规矩进行本地功能 adb 调试
> （工作空间里编译工具），老规矩推仓库及 CI 构建……收尾契约验收物」。
> **本波 = W121 裁决 3 排期后的首个功能波**：功能主线 W9-03 缓存兼容（含 W11-03「cache_invalidated
> 二值过度声明」订正）+ 发现 A（`enable_thinking` 不再无条件 true），同波收口 W121 四份外审的
> P1/P2/P3（g0 纸假 run id 勘误 / `attest-selftest.py` 单提交波 NOTE 死分支 / 仓外真值源 CI 实取留痕 /
> `--emit` 40hex 校验）。src/main Kotlin 净增 **+51 行**（功能 17 / KDoc 34），`@Test` **1117 → 1120**，
> Python 单测 **203** 条（W121 的 196 +7）。
> **BASE = `e9de14188891dcb57cacb613a651cc907987ebeb`**（W121 收尾批真 tip = 最终证据树）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W122 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **43754/46000（余 2246）**；本波净增 +51（功能 17 / KDoc 34 / 空行 0）；LINE_CAPS 22 条与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W121 收尾批真 tip `e9de1418` 双 run `49030460066` / `49030460039` 本波首笔补登（40hex，公开 API 实取）；本波 tip 由 W123 首笔补登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ 轻量 attestation + 仓外真值源（W121 上线）**首次在功能波上行使** | 收尾批 CI 全量对账；W121 首推两行已作为 CI 实取留痕补登（g0 纸） |
| 7 | 方向 2 剩余口径 | 本波为**功能波首波**，分母解冻 | 本波 **17/51 = 33.3%** ⚠️；累计 **78/251 = 31.1%** ⚠️（≥70% 周期/截止波/补救仍待字面） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 无 UI 大改；仅压缩确认框文案订正与错误条清除（缺陷收口，非版式） |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| 功能波 | 「现在开始功能波」「只有两波解决排期内的所有问题」「W124 测 MCP / W125 UI 大改波」 | 本波开工 W9-03 缓存主线（含 W11-03）+ 发现 A（首候选二选二，§二） |
| 外审 | 「老规矩外审报告」（四份 W121 报告） | 全读 → 聚合 E-POOL（§四）；P1/P2/P3 同波收口 |
| MCP | 「MCP 现在暂不测试」 | ⛔vacuous（按指令） |
| 真机 | 「老规矩进行本地功能 adb 调试（工作空间里编译工具）」 | android-verify-loop 老方法：回归六项 + M9 功能判据（g5） |
| 推送 | 「老规矩推仓库及 CI 构建」 | 两阶段推送（主批 + 收尾批），release `spec-w122` asset 主批前上传 |
| 收尾 | 「收尾契约验收物」 | index.md 五段 + BASE / 代码树 / 最终证据树 三术语 + 一处由下一波承接 |

## 二、功能落点（本波唯一主体）

| 项 | 用户/台账依据 | 实现 | 判据 |
|---|---|---|---|
| **W9-03 缓存主线** | 台账 W9-03：会话级压缩「尾部追加摘要」不改写已缓存前缀；待证 = 真机 M9「尾置 SYSTEM 摘要被端点接受」 | 无新算法：S3 形态（头锚 4 + 砍中段 + 尾部机械系统摘要）保持；本波补**真机 M9** 判据并与 W11-03 同车 | 真机：导入 60 条 → 32K 档压缩 → 发送；run 成对 settled（无 400）；`cached=4336(cumulative)`（UI 64.5%）⇒ 头锚段缓存仍命中（g5） |
| **W11-03 二值过度声明** | 台账 W11-03：`cache_invalidated` 二值 false/true 与实况不符，需改 `partial / head_anchor_preserved` + 断点归因 | `ConversationOps` 三处写点统一为 `cache_invalidated=partial head_anchor_preserved=true cut_after=4`；`PROBE_FORMS` 同步；压缩确认框文案由「命中为 0」订正为「头锚之后重建、最老一段仍命中」 | JVM：`DiagnosticLogSinkTest` 三态断言（新形态落盘 / 旧二值形态**不再**落盘）；真机：账行实取 + 缓存命中实证 |
| **发现 A** | W17/W19 外审：「非 OR style 分支内 `enable_thinking` 硬编码 true」（W19 定级潜伏面、W121 转功能波首候选） | `OpenAiCompatibleAdapter.applyReasoningStyle` 两个 bool 形态按 `effectiveThinkingMode` 下发（OFF⇒false，其余⇒true）；`canHardOff` 补两个 bool 形态（真关可达），降级信号不再谎报 | JVM：`OpenAiCompatibleAdapterTest` 2 条（OFF 必 false + 正控 ON；能力位 false 保旧字节）+ `EndpointCapabilitiesTest` 1 条；真机 ⛔vacuous（设备端点全 NONE）如实登记 |
| **真机缺陷收口** | 本波真机实摔：成功压缩后上一次 noop 的 `errorMessage` 不清 | `compressContext` 成功路径 `errorMessage = null` | 真机两段式复现：128K 试压失败 → 切 32K 成功 ⇒ 错误条消失（g5） |

## 三、W121 外审收口（E-POOL 11 键，§四）

| 键 | 来源 | 处置 | 判据 |
|---|---|---|---|
| E-122-01（P1） | 四源：g0 纸负控假 run id 字面入纸 ⇒ `--check-runs` rc=1 与 note 矛盾 | W121 证据是最终证据树锁件 ⇒ **不回改**（⑯-d 纪律），勘误入 W122 g0 纸；W122 起负控一律描述性占位 | `--check-runs` 对 W122 纸 rc=0（run_ids=3 unregistered=0）；W121 纸历史值在勘误留痕 |
| E-122-02（P2） | A 报告 P2-1：`attest-selftest.py` 单提交波 NOTE 判定在「排除当前 run」之后 ⇒ 死分支、单提交波假红 | 抽 `select_run()`：**先判 NOTE 再排除**；main 走该函数 | 7 条新单测（单提交波 NOTE 可达 / 两阶段排除 / 无 run / 非 Build 忽略 / `--emit` 40hex 正负控）；attest 单测 19 → 26 |
| E-122-03（P2） | A 报告 P2-2：仓外 asset 只有本地预演，缺 CI 实取留痕 | W121 收尾批 Unit tests job（150812960552）日志实取两行（`attest-selftest: OK run=49029885835 …` / `spec-truth: OK wave=w121 …`）补登 g0 纸 | g0 纸末段 + W122 收尾批 CI 同型两行 |
| E-122-04（P3） | A 报告 P3-1：`--emit --code-tree` 无 40hex 校验（短 sha 会写进 asset） | `verify_spec_truth.py --emit` 前置 `HEX40` 校验，短值 rc=2 + 可读报错 | 2 条单测（短 sha 拒 / 40hex 收） |
| E-122-05（P3） | A 报告 P3-2：step summary 与机器链无数据连接，措辞易误读 | 口径登记：summary 为展示，机器链 = API run/jobs + job 日志（派单卡/交接明写，不改 CI 结构） | 交付件口径一致 |
| E-122-06（P3） | A 报告 P3-3：绿纸身份形态与 W120 不一致（短 head / 无 commit 行） | W122 绿纸按 W120 形态：`head=<40hex BASE>` + `commit=<主批 sha>` + flag 全量 | 收尾批绿纸与本卡一致 |
| E-122-07（P3） | C 报告 P3-1：注入点可在 CI 中通过改 workflow 指向仓内伪造件 | 登记为「CI 配置为仓内可写文本」的既有根（⑩ 第 4 层边界同型），本波不扩脚本面；已写进交接边界 | 如实登记，不宣称闭合 |
| E-122-08（P3） | C 报告 P3-3：`parse_selftest_summary` 取首个匹配 | 现状单行输出；不改（多行属假设性风险），登记边界 | 交接 §七 边界 |
| E-122-09（P3） | C 报告 P3-4：⑮ 证据纸面为设计排除 | 维持既有设计（W120 已登记），不扩面 | 台账边界延续 |
| E-122-10（P3） | 本波真机：`errorMessage` 残留 | 已修（§二） | g5 两段式复现 |
| E-122-11（P3） | 本波：压缩确认框「缓存命中为 0」与 partial 语义冲突 | 文案订正（保留代价警示，不改成「不影响」） | 字符串 diff + 真机实证（cached 64.5%） |

## 四、判据（机器输出，证据件入 `evidence/raw/w122/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；29 条；22 模块；G9 十面一致（caps 锚 294e1578）；**43754/46000（余 2246）** | `g1` |
| fulltest | **1120/0/0/0**（skipped=0；= `EXPECTED_TESTS '1120'` 同笔） | `g3` |
| selftest | **52/52 PASS**（独占；1712s） | `g6` |
| 编译 | BUILD SUCCESSFUL；APK **71268704** B；sha256 `8ffbbf8f…53b0`（功能波非零 Kotlin ⇒ 字节变化属预期） | `g4` |
| w55 / w46 / 端点名 | 22 认领 / 14 样本 / 11 哨兵；w46 三路 0（scanned=2044）；端点名 scanned=2026 unregistered=0 | `g2` / `g7` |
| 真机 | 回归六项 ✅ + M9 ✅（尾置 SYSTEM 摘要被接受；cached 4336=64.5%）+ 错误条清除 ✅；发现 A ⛔vacuous | `g5` |
| CI 四字段 | W121 收尾批双 run 本波首笔补登（rc=0）；本波主批双 run 收尾批同波补录 | `g0` |
| verify-manifests | verify rows=815（manifests 见绿纸） | 绿纸 |
| 数字对账 | 8 检查 / 40 targets / 0 mismatch；指纹见 build.yml `RECONCILE_SPEC_SHA` | `g10` |
| Python 单测 | **203** 条（Ran 203 tests OK；离线 1 SKIP 环境面） | `g11` |
| 功能占比 | 本波 17/51 = 33.3% ⚠️；累计 **78/251 = 31.1%** ⚠️ | `g9` |

## 五、边界与守恒

- 模块 22、零新增 G 编号 / CI job / Gradle 模块 / 挂账号；台账状态列零动（216/53/153/10）；零销账。
- `LINE_CAPS` 22 条与 caps 锚 `294e1578` 未动；`TOTAL_LINE_CAP=46000` 未动。
- `MANIFEST_w105–w121` 锁件不回改；W121 g0 纸的 P1 以**勘误**（W122 纸质）处置，不改锁件字节。
- 隐私：不截图；deviceLogTail 3 行过门（`pre_send_gate` PASS）；整段 logcat 未回灌；端点 / 型号 /
  序列号 / 凭据 / 本机路径不复述；PAT 只活在 shell 一次性，不落盘、不入仓、不入证据纸。
- 发现 A 真机不可达（设备端点全 `reasoningStyle=NONE`）⇒ 判据承重由 JVM 单测承担，不注入配置制造可达性。
- 交接正文零复合挂账编号（中文段位表述）。

## 六、push 结构与三术语

两阶段推送：主批（功能代码 + 脚本 + 文档 + 证据，`head = e9de1418`）→ 收尾批（证据纸补
`commit = <主批 sha>` 并同步 `at`、index `code_tree` 回填、`MANIFEST_w122` 重生成、主批 tip 双 run
同波补录、绿纸终态重生成）。收尾批含 evidence ⇒ Build 触发 ⇒ 主批 tip run 同波登记（契约㉒ 第三分支）。
**三术语**：BASE = `e9de1418`（W121 最终证据树）/ 代码树 = 本波主批 commit / 最终证据树 = 本波收尾批
commit（由 W123 首笔在 index `prev_final_evidence_tree` 承接）。本波自身 tip run 由 W123 首笔补登记。
**真值清单节律（常驻）**：主批推送前 `verify_spec_truth.py --wave 122 --emit --code-tree <主批 sha>` →
上传 release `spec-w122` asset → 两批 CI 各对账一次；asset 缺失 ⇒ CI 红（fail-closed）。

## 七、未完成（如实）

- MCP ⛔vacuous（用户明示不测）；B7 `skill_create` 模型侧 ⚠️；B10 真机毫秒窗口 ⚠️；注入面排他性 ⚠️；
  `PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️；D3 消费者 / D4 终点对账 ⚠️。
- 发现 A 真机面 ⛔vacuous（见 §五）；`enable_thinking=false` 的端点级实取留待设备端点出现该 style。
- ⑩ 轻量 attestation 层边界延续（第 4 层「改仓内 + 替换 asset」两次动作残余 ⚠️；主批即伪造 g6 纸
  需 run 产物哈希 / 独立 runner，维持登记不扩张）。
- ⑯-a g0 run 绑定锚仍为手写形态（判据未上线）；G24 selftest case（CASES 48 冻结）⚠️。
- ≥70% 累计口径的核算周期 / 截止波 / 补救 —— 仍待用户字面（本波 31.1% ⚠️，不代裁）。
- UI 大改 A–E 门禁未核销 ⇒ UI 大改仍 ⛔（用户排期 W125 / 若 MCP 需修则 W126 以上）。

## 八、交外审制品

**唯一入口 = 仓内 `evidence/raw/w122/index.md`**（①基线 ②增量 ③已裁决常量与判据谱系 ④证据与制品
⑤外审意见回执）。不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat /
截图 /「建议下一链做什么」。
