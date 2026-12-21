# W118 验收物 — 判据射程与终态自洽收口波（四份 W117 回执聚合 + ⑩″/⑬ 双锚 + expect-wave 全局钉波 + 覆盖面指纹锚 + 冷启沙箱页门闩）

> 交付口径：本件 + `docs/w118-dispatch.md` + `docs/handoff-20261212-wave118.md` + `evidence/raw/w118/index.md` = **四处数字相等**，且由 `scripts/number-reconcile.py` 逐格机器比对（含台账 W118 段专属句式 + verify 第 6 键；CI `unit-tests` job 末位执行，`--wave "$CURRENT_WAVE"` 显式波号 + 覆盖锚 + `--expect-spec-sha` 覆盖面指纹锚）。数字：arch-guard PASS ok=27 vacuous=1 violation=0 fault=0、行位 **43695/46000（余 2305）**、fulltest **1116/0/0/0** = EXPECTED_TESTS '1116'、selftest **52/52 PASS**、verify rows=760、scanned=1965、本波功能占比 13/41 = 31.7%、累计 **61/200 = 30.5%** ⚠️、journal 见 g5。

## 一、交付摘要

| # | 项 | 状态 | 说明 |
|---|---|---|---|
| 1 | 占位符回填 + ⑭ fail-closed 扫描（E-118-01，S1，2 源） | ✅ | dispatch 占位字面回填 `48/159 = 30.2%`（docs 非锁件）；index 占位字面锁件勘误登记；⑭ 对最新波 index + 四交付件扫大写下划线占位字面（allowlist = 合法 CI 常量名），命中 ⇒ rc=2；单测 ×4 |
| 2 | expect-wave 钉进 index 锚（E-118-02，S1，2 源） | ✅ | `check_index_anchors(root, expect_wave)`：按波号取 index 目录（M13′ 伪造更大波号链时 index 锚不被拖走）；指定波缺 index ⇒ fail-closed；不传保留旧口径；单测 ×3 |
| 3 | 覆盖面指纹锚（E-118-03，S1，1 源） | ✅ | `--expect-spec-sha`：spec 全部 (key, file) 目标对集合 sha256 与 CI 常量 `RECONCILE_SPEC_SHA` 对账；等数量换靶必红（M12′）；pattern 不进指纹；`--selftest` 六→八形态（+指纹正控 / 换靶负控） |
| 4 | 冷启沙箱文件页门闩（E-118-04，S1，2 源） | ✅ | `AppContainer.activeSandboxRootWhenReady()`（同 `toolRegistryWhenReady` 门闩）+ `SandboxFilesViewModel` suspend provider + `AppNavHost` 换线；JVM 2 用例（门闩未开取根 0 次 / 开后恰 1 次）；真机冷启文件页**时序无关区分度正控**（default 探针不复显 + 当前会话探针复显 1 项）+ rotate / 分支回归 |
| 5 | ⑬ 静默控制纸面锚（E-118-05，S2，1 源） | ✅ | `SILENT_CONTROL_OK_LINES`：g6 纸必须含 g10-exc OK 行（V9 堵口——删 `run_g10_exc_control` 调用 ⇒ 下一波纸缺行 ⇒ FAULT）；本波 g6 纸 OK 行在链（正控）；单测 ×2 |
| 6 | ⑩″ at 时间线锚（E-118-06，S2，2 源） | ✅ | 纸 at（分钟精度）≥ 纸内**其余行**最晚时间戳（`PAPER_BODY_TS`）——追加内容不更新 at 的三次实锤形态机械抓；本波全部纸 at = 最后修改时刻；w117 三纸锁件勘误登记；单测 ×2 |
| 7 | 离线判据降级标注（E-118-07，S2，2 源） | ✅ | test_w86 显式 SKIP（离线副本树可见跳过，非 TypeError 假红）；g8 纸 note + 本表四态标注「CI/git 可用时」限定；「全链零 FAULT」措辞统一降级为「声明绑定 + 条件成立时必红」 |
| 8 | 措辞统一（E-118-08，P3） | ✅ | 「LINE_CAPS 22 条 + G10 例外表 1 张（两表分列）」；「number-reconcile --selftest 八形态」；w117 锁件措辞偏差勘误登记；W118 交付件带尾换行 |
| 9 | g7 note 单值纪律（E-118-09，P3） | ✅ | 本波 g7 纸单值（终值一次取定）；w117 g7 锁件勘误登记 |
| 10 | 契约㉒ W117 收尾批双 run 首笔补登 | ✅ | `48935124022`（Build，五 job 全 success）/ `48935123970`（Secret）@ `c645a9a0` 补入 w105/w111 §五（40hex，公开 API 实取 05:14:31Z）；本波 tip 由 W119 首笔补登记 |
| 11 | MCP | ⛔vacuous | 用户明示不测 |

## 二、边界四栏（ⓐ/ⓑ/ⓒ/ⓓ）+ 常驻八件

| 栏 | 内容 | 本波状态 |
|---|---|---|
| ⓐ 永久边界 | 1M 满窗真压 / MCP vacuous / 46000 硬顶（第 3 次也是最后一次扩容，触顶只拆不拓）/ 本仓纯 API 不含端侧推理 | 维持 |
| ⓑ 已结案 | ⑭ 占位符扫描、expect-wave 钉 index 锚、覆盖面指纹锚、⑬ 静默控制纸面锚、⑩″ at 时间线锚、冷启沙箱页门闩、离线降级标注、措辞统一、契约㉒ W117 补登 | 本波新增 |
| ⓒ 条件钩子 | **⑩ 执行来源认证**（CI selftest attestation，EXT-I/EXT-J 方向裁决请求，CONFLICT 裁决见派单卡 §E-POOL）；**⑪ 登记表自签余量**（M11 残余：离线副本树退回登记表对账）；**冷启门闩一次性全局闸**（rotate/branch 无二次门闩——B8 语义下窗口不成立，P3 观察不修）；**LiquidBottomTabs 拆分承诺**（W2U-2 出口，cap 1012 锚定，见台账 W117 段）；D3 消费者 / D4 终点对账（骨架已落另批）；B7 端点方差；B10 真机毫秒窗口；`--verify-all` 前置遮蔽 run 差集（既有结构余量） | 维持 + 登记 |
| ⓓ 待字面 | **≥70% 累计核算周期/截止波/未达标补救（累计 30.5% ⚠️，连续五波）**；**两阶段推送偏离 `new.md`「单笔 push 最干净」的追认（连续四波）**；policy.yaml 格式；A5；CPM；会话列表 UI；隐私重写；锁件回改追认；tip 三选项终局；销账三件套；UI 大改具名波号；E-POOL CONFLICT 清单化机制；功能占比 ⚠️ 解除条件；LiquidBottomTabs 拆分排期；判据基建转功能主线节奏 | **不代裁** |

**常驻八件**与派单卡 §〇 表逐项一致（权威面四处：派单卡 §〇 = 本件 §二 = 交接 §五 = 台账 W118 段）。

## 三、四态判定（关键项）

| 判据 | 四态 | 依据 |
|---|---|---|
| 判据 ⑩″ at 时间线锚 | ✅ 必红 | 纸 at 早于纸内最晚 ts ⇒ 必红（新单测，tmp git 仓）；at ≥ 全部内容 ts ⇒ 不红（正控防空转） |
| 判据 ⑬ 静默控制纸面锚 | ✅ 必红 | 纸缺 g10-exc OK 行 ⇒ 必红（新单测）；OK 行在链 ⇒ 不红（正控）；清单空 = vacuous ⇒ 也 FAULT（防清空绕过） |
| 判据 ⑭ 占位符扫描 | ✅ 必红 | 交付件含大写下划线占位字面 ⇒ 必红（新单测 ×2）；干净树 ⇒ 不红；指定波目录缺失 ⇒ fail-closed |
| expect-wave 钉 index 锚 | ✅ fail-closed | 伪造 w120 假链 + `--expect-wave 116` ⇒ index 锚仍查 w116（新单测）；指定波缺目录 ⇒ FAULT；不传保留旧口径（回归单测） |
| 覆盖面指纹锚 | ✅ 非恒真 | 换靶（同数量改 file）⇒ 指纹不符 rc=2（`--selftest` 负控形态）；指纹对上 ⇒ rc=0（正控）；数量锚（6/30）继续在链 |
| 判据 ⑨⑩⑪⑫ ⑥层（W116/W117 全数保留） | ✅ 保留 | g8 全链零 FAULT（git 可用条件射程如实标注）；M8/M9/M10/M13 负控继承 |
| 冷启沙箱文件页门闩 | ✅ JVM 判别性 + 真机时序无关正控 | 门闩契约 2 用例；真机 default 探针不复显（修复前形态 = 显示探针）+ 当前会话探针复显 1 项（防假 0 项）+ rotate / 分支回归；窗口本体不可靠复现（与 W117 g5 同，如实） |
| 功能占比 ≥70% | ⚠️ 呈字面 | 本波 13/41 = 31.7%；累计 61/200 = 30.5% ⚠️ |
| D3 / D4 | ⛔ 不适用（骨架） | 无生产消费者 / 无 run 终点对账，另批 |
| MCP 端到端 | ⛔vacuous | 用户明示不测 |

**离线降级如实声明**：`--selftest-paper-latest` 在无 `.git` 副本树跑时，⑩′/⑪″ 以 NOTE 跳过（判据 ⑪′ 登记表全串对账、⑩″⑬⑭ 纯文本锚仍在）；带 git 的 CI 全量行使。全套 Python 单测带 git 全绿（130 条）；离线副本树 1 SKIP（test_w86 head 元不可核，显式跳过非假红）。

## 四、数字摘要（单源，来自证据件）

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致 caps锚=294e1578；**43695/46000（余 2305）** | `g1_archguard_w118.txt` |
| fulltest | tests=1116 failures=0 errors=0 skipped=0 | `g3_fulltest_w118.txt` |
| selftest | 52/52 PASS（独占；CASES 48 + 控制 4；g10-exc 静默 OK 行在链 = ⑬ 正控） | `g6_selftest_w118.txt` |
| 编译 | BUILD SUCCESSFUL；APK 70111220 B；sha256 `5f5cac1af0ef542da05daa6f7d8ffa7ed439dcbb2b93178c293f29b7e8997b3e` | `g4_build_w118.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1965） | `g2` / `g7` |
| 真机 | 冷启文件页区分度正控（default 探针不复显）；当前会话探针复显 1 项；rotate / 分支后文件页 0 项；工具页 14；journal 成对；tmp 0；装机 sha256 逐字节一致；deviceLogTail 2 行脱敏 | `g5_device_w118.txt` |
| selftest-paper | W118 纸零 FAULT（⑦层判据在链；离线 NOTE 降级如实登记） | `g8_selftest_paper_w118.txt` |
| 数字对账 | 6 指标 0 mismatch；`--selftest` 八形态全 PASS；W117 锁定 spec 回归 rc=0 | `g10_number_reconcile_w118.txt` |
| 功能占比 | 本波 13/41 = 31.7%；累计 **61/200 = 30.5%** ⚠️ | `g9_funcshare_w118.txt` |

（本表数字与派单卡 §五 / 交接 §四 / index ④ / 台账 W118 段四处相等，机器对账在链。）
