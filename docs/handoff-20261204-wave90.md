# W90 交接 — 代码修补波：锚点工具 CI 门禁 fail-closed 四联

> 基线 `main d5b7914`（W89 tip）。本波代码改动全在 `scripts/`（Python 工具链）+ 一处测试文件尾换行，**零生产 `.kt` 改动**。推仓与 CI 状态见 §七。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上三波 handoff + OPEN 行 + 四份外审报告、深度分析裁决分歧及方向、本地+adb 调试、真机没问题推仓、交外部审查」推进 W90 代码修补波。**主线 = 把 W89 接入 CI 的锚点门禁从「值可信但入口有缝」收口到 fail-closed**。四份外审收敛的真缝三处一次断根：① **归一口径分叉（外审 P1-A）** —— W89 把四元组改成工作树单源后，`register_late_anchor.py` 只在 `git check-attr text` == `set` 时归一 CRLF，`check-anchors.py` 无条件归一；`.gitattributes` 首行 `* text=auto` 让 `.py`/`.log`/`.csv`/无扩展名文件返回 `auto`，两脚本对同一 CRLF 文件算出不同 sha256（实测 6 B / `58055bdc…` vs 4 B / `911169dd…`），当前 10 个锚点全是 `.txt` 侥幸未中招 ⇒ 新建 `scripts/_anchor_bytes.py` 共享模块，`set`/`auto` 归一、`binary` 不归一，两脚本同 import。**② 畸形行静默跳过（呈主理人线 P0）** —— `LATE_LINE_RE` 只匹配完整行，改坏一个字段即被跳过、rows 10→9 仍 rc=0，已进 CI ⇒ 假绿放行；新增 `malformed_late_lines()`，判据 key on 行首形态 `late_anchor: path=`（实测台账 14 行含裸词、其中 4 行散文，裸词会误判），畸形行计入 bad。**③ `..` 跨段登记（呈主理人线 P2）** —— 纯 `startswith` 放行 `evidence/raw/w89/../w88/x` ⇒ normpath + 禁 `..` 分量。加两处卫生（删死代码 `blob_content()`、测试文件补尾换行）。**挂账方向项一律不代裁**：W22-03 顺延 17 波、W5-02/W9-08 并车、W22-05/W23-05 合并、W22-02/W23-02 注销均呈用户。方案席 spawn 遇 429（配额耗尽），按主理人铁律接手裁决与实现、不重试 spawn。真机三免费池端点（端点 2 逐字 / 端点 1 逐字 / 端点 3 工具链落盘）；journal 117/117 零孤儿。

## 二、分歧裁决摘要（四份外审逐条，全文见 `docs/w90-dispatch.md`）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 归一口径：共享模块 vs 各写 | **共享模块** `_anchor_bytes.py` | 实测 `.log` 分叉 6B vs 4B |
| 2 | 畸形行判红：裸词 vs 行首形态 | **行首形态** `late_anchor: path=` | 台账 4 行散文含裸词会误判 |
| 3 | `..` 跨段 | **normpath + 禁分量** | 实测 rc=0 放行 |
| 4 | 死代码 `blob_content()` | **删** | 零调用点 |
| 5 | 测试文件尾换行 | **补 LF** | 实读无尾换行 |
| 6 | W5-02/W9-08 并车 | **不并**：W5-02 销账权在用户、W9-08 出口判据未满足 | `:84`/`:155` |
| 7 | W22-03 FreezeClock 前提消失 | **维持顺延**：方向二选一属用户单点 | `:436`；W59 M1 分层 |
| 8 | W22-05/W23-05 合并、W22-02/W23-02 注销 | **不合并/不注销**：用户单点 | `:438/:461/:435/:458` |
| 9 | 结构专波必改面扩 9 处 | **采纳为派单卡模板纪律** | G7 盲区教训制度化 |
| 10 | G24 新守卫 | **否决本波**：M3 净 0、28 条口径 | BoundedRead 已有 @Test |
| 11 | RUN_ID_RE 长度耦合 | **降级 P3 不修** | 巧合正确、无收益 |
| 12 | 变更报告缺失 | **修订措辞**，不补造历史件 | W89 §八⑤ 与实物不符 |
| 13 | G6 三条禁边 selftest | **降级 P2 登记** | W89 已临时树实跑 |
| 14 | G20 反向对账 | **降级 P2** | 新增判据面、M3 净 0 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| 归一口径 | register `set` / check-anchors 无条件 | `_anchor_bytes.normalize_bytes` 共享 | CRLF `.log` 两脚本 sha 相等；42/42 unittest |
| 畸形行 | `LATE_LINE_RE.search` 不匹配 ⇒ 静默跳过 rows 10→9 rc=0 | `malformed_late_lines` 行首形态 ⇒ BAD | DEADBEEF rc=1；散文 0 误判 |
| `..` 跨段 | 纯 startswith 放行 rc=0 | normpath + 禁 `..` 分量 | rc=1 |
| 死代码 | `blob_content()` 零调用 | 删 | grep 0 命中 |
| 尾换行 | `.kt` 末字节 `}` | 补 LF | 末字节 `}\n` |
| Python unittest | 33 | +9（4+3+2） | **42**，EXPECTED_TESTS 966 不变 |

**零生产 `.kt` 改动、零 `@Test` 增删、零阈值、零 CI job、零新增 G 编号、状态列零动、零 `W90-` 行。**

## 四、「未美化判据」如实登记

1. **停止三证未行使**：3 run 在 3.1-39.5s 内结算，未构造停止窗口 —— 如实登记未行使，非 app 缺陷，不冒充通过。
2. **MCP 未测**：用户指令本波不测 ⇒ ⛔vacuous；仅理论推演（`usesCleartextTraffic=false` 否决未解、0 server），不推断「MCP 不可用」。
3. **4B 模型未测**：W86 判模型侧智商问题，恢复条件 = 用户显式要求。
4. **端点 4 未测**：端点列表存在但历史判不可用，本波只测 3 个免费池端点。
5. **挂账方向项不代裁**：W22-03 / W5-02 / W9-08 / 两组合并注销均呈用户，状态列零动。
6. **首编不作锚**：本波首编与删包重建同 sha（零生产 Kotlin 改动），按 W82 口径锚仍取删包重建值。
7. **429**：方案席 spawn 配额耗尽 ⇒ 主理人按铁律接手、不重试；四份外审裁决由主理人落笔（非成员产出代写）。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 64→**65**，零 `W90-` 行。
- `check-row-annotations 90` rc=0（NO_IDS：纯裁决段）。
- `verify-manifests`：全仓 **32 份 / 485 行 / ok=484 / bad=0 / selfref=1 / rc=0**；W90 MANIFEST 11/11 OK。
- `check-anchors`：**46/38/38/0/8**；`--verify-all`：**11/11 ok rc=0**。
- Python unittest **33→42**（+9，不计入 Kotlin 966）；Kotlin @Test 966 不变；全仓 main 40295/42500 不变。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 三路全 0 rc=0（g0_secret_gate_w90.txt） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40295/42500、G12 183/200、G20 149（批A 时点；终态 154，W91 复跑） |
| 1b arch-guard selftest | **32/32 PASS**（285s，后台跑） |
| 2 fulltest | **966/0/0/0**（16 模块有结果，2 无测试源集告警保留） |
| 3 DET | 删包重建两次同 sha `d319eaf1…` / 68,558,522 B；装机包 pm path 拉回同值（det_w90.txt） |
| 4 verify-manifests | 32 份 / 485 行 / ok=484 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法 + 锁屏 KEYCODE_MENU 解锁；设备型号属隐私边界）：端点 2 严格逐字 `W90-PROBE-ALPHA`（1.8k/316、activeMs=7529）；端点 1 严格逐字 `W90-PROBE-BRAVO`（1.8k/121，端点切换 + 缓存重建）；端点 3 工具链（file_write 审批 → file_read 38ms → `W90-TOOL-BOLT`，设备侧 `w90bolt.txt` 13 B 实读，tools=2 activeMs=39554，缓存 97.7%）；journal **started=117/settled=117/0 未结算/0 孤儿**；deviceLogTail 三类脱敏判据经 pre_send_gate PASS；停止三证未行使（§四.1）；MCP ⛔vacuous；1M R4；4B 未测；端点 4 未测；截图未回灌；整段 logcat / 凭据 / 未打码账号字段 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`d5b7914..c8b488f`（批A 代码+证据）→ 批B 收尾纯 `.md`（本交接 + 验收物 + 台账 W90 段 + 绿纸登记）。PAT 只 URL inline 一次性、不落盘、不新增 remote；push 后回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：推送 `d5b7914..f1891a7`（批A 代码+证据 `c8b488f` 与批B 收尾 `f1891a7` 同一次 push，GitHub 只在 push head `f1891a7` 起 run）。**代码面交付锚 = `f1891a7` 的 Build `47362788276` success**（五 job 全 success，含 EXPECTED_TESTS 966 对账与 `--verify-all` step）；Secret 面 `f1891a7` 的 Secret scan `47362788251` success。四字段：`47362788276` Build / completed / success / push / `f1891a726c8da58c167005f203b397d191a1f0a1`；`47362788251` Secret scan / completed / success / push / 同 head。

**W90 CI 红链**：本波推送**一次双绿，零判红**（Build + Secret 双 success；无形态字面泄漏、无 MANIFEST 过期、无 EXPECTED_TESTS 失配）。批C 收尾为纯 `.md` 提交，按 `paths-ignore` 口径无 Build run，只声明存在（W29：不累计、不宣称 tip）。

| run id | workflow | status / conclusion / event | head | 处置 |
|---|---|---|---|---|
| `47362788276` | Build | completed / **success** / push | `f1891a7` | **代码面交付锚**（五 job 全 success） |
| `47362788251` | Secret scan | completed / **success** / push | `f1891a7` | **Secret 面交付锚** |

## 八、收尾契约（一次性终止，W90 版）

- ① `check-row-annotations 90` rc=0 ✅；② 状态列 awk 216/53/153/10 ✅、段 65 ✅、零 `W90-` 行 ✅；③ 脱敏 tracked + untracked 复扫 rc=0 ✅（门禁三路全 0）；④ `verify-manifests` rc=0 ✅ 且 W90 绿纸入仓 ✅；⑤ 变更报告按「本波变更以 git diff 区间为准，不出独立变更报告件」表述（无独立件，与 W89 修订一致）。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29 口径）：不累计、不宣称 tip。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件（绿纸、终态 check-anchors、det/probe）由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：verify-manifests `rows==ok+bad+selfref`、check-anchors `checked==ok+mismatches`、register_late_anchor `ok+bad==rows` 均为机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：本波零 @Test 增删（仅测试文件尾换行），966 不动。
- ⑬ **后到件四元组由脚本生成**：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` 复核漂移；`--verify-all` 全台账复核（CI step）；`--check-runs <file>` 复核 run 登记（排除输入自身）。

**W90 绿纸锚点（当场登记）**：`evidence/raw/w90/verify_manifests_w90_final.txt` git blob `ac7652220fc2f198f28f9b3007f2df82536ee998`、内容 sha256 `40d143e635bf09165e48c132e5032452f03c1f172f96e277ad45b4254b336dd0` / **493 B（LF blob 口径）**；summary `manifests=32 rows=485 ok=484 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = c8b488fae3a0522b510a6cc479c1b02535ae95ad`（绿纸生成时 HEAD）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）

- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解、0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。

### ⓑ 已结案（裁决层关闭，不动状态列）

（无新增。）

### ⓒ 条件触发钩子（带触发信号 + 到点预设）

- **G24「文件读取必须有界」新守卫**：触发信号 = 下次守卫脚本因其他原因必改；到点预设 = 加一条删一条净 0（守 28 条口径 + selftest 计数）。
- **G6 三条新禁边 selftest case**：触发信号同上；到点预设 = 加 case 增计数时同步删一条同型旧 case。
- **G20 反向对账**：触发信号同上；到点预设 = 加一条删一条净 0。
- **发现 A / --redact-hits / 四闸门 selftest 推广**：维持 W89 ⓒ 纪律，不逐项推广。

### ⓓ 待字面（必须带截止波 + 到点预设）

- **W22-03 journal / FreezeClock 二选一**：截止波 = 用户给字面为止；到点预设 = 维持顺延（不代裁）。
- **W5-02 / W9-08**：截止波 = 下一功能波；到点预设 = W5-02 行级自述闭合但销账权在用户、不动状态列；W9-08 失败路径串联未闭合、不做。
- **W22-05/W23-05 合并、W22-02/W23-02 注销**：截止波 = 用户给字面为止；到点预设 = 维持现状、不代裁。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w90-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W90 段；④ `evidence/raw/w90/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + check-anchors + det + device_probe + journal tail + device log tail + 变异件）；⑤ `scripts/_anchor_bytes.py` + `register_late_anchor.py` + `check-anchors.py` + 测试（diff 可查）；⑥ `docs/w90-dispatch.md` 派单卡（裁决留痕）；⑦ `AttachmentImporterTest.kt` 尾换行（diff 可查）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；停止三证未行使如实登记；挂账方向项按到点预设执行、用户给字面则覆盖；方案席 429 由主理人接手（非成员代写）；首编不作锚。
