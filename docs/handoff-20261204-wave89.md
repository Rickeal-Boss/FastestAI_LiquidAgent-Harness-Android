# W89 交接 — 代码修补波：锚点工具断根 / 运行期 IO 有界读 / G7 扩面 / CI 接入 --verify-all

> 基线 `main 8c61834`（W88 tip）。本波为代码波（4 个 `.kt` 文件 + 3 个 Python 脚本 + 守卫/CI/文档）。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上三波 handoff + OPEN 行 + 五份外审报告 + 深度裁决分歧 + 本地/真机先跑再推仓」推进 W89 代码修补波。**主线 = 外审连续两轮未修的运行期缺陷 + W88 引入的锚点工具缺陷**。**锚点工具断根（外审 P1）**：`register_late_anchor.py` 的 `quad_tuple` 从「blob 走工作树、sha/bytes 可退 index」的混合口径改为**工作树单源** —— 读一次字节 → `hash-object --stdin` 得 blob → 同一份字节算 sha256/bytes（按 `git check-attr text` 决定是否 CRLF→LF 归一，保持 LF blob 口径与历史 9 行登记值可复核）；`check-anchors.py` 同步删除 `git show :path`（index）回退 —— 该回退在「已入仓 + 工作树已改 + 未 staged」时会静默假绿（外审实测坐实）。**脚本硬化 4 闸**：POSIX 绝对路径 `isabs` 拒登 + `realpath` 必须在 ROOT 下（`commonpath` 判前缀）、`wave` 前缀校验（`evidence/raw/w<wave>/`）、`head` 走 `merge-base --is-ancestor`（手写随机 40 hex 判红）、`--check-runs` 用 `--exclude=<自身 basename>` 破「docs 内文件必 grep 到自己」的循环论证。**CI 接入**：新增 `--verify-all`（全台账跨段扫所有 `late_anchor:` 行逐行复算），并入 `build.yml` 现有 `unit-tests` 的 `Verify evidence manifests` step —— 兑现 W87 ⓒ 钩子「终态锚搬 CI（不新增 job）」，让「抄错」在推送时红而不是下一波审查时被人数出来。**运行期 IO（外审两轮 P0）**：`BoundedRead` 新增 `bytes()` 字节维重载（+1 字节探测超限）；`AttachmentImporter.importImage` 的 `readBytes()` 无界读改为读取侧封顶 32MB（源上限，与 1.5MB 编码后上限区分），超限 fail-closed；`importText` 删除私有 `readUtf8Capped`（8KB 块解码会把跨块多字节字符解成 U+FFFD）改 `BoundedRead.utf8()`。**守卫面**：G7 扫描面补 `core-design-liquid/src/main`（W87 拆出的 4326 行新模块此前是「零业务」判据盲区）、G6 `core-model` 禁止边补 `core-log`/`core-kernel`/`core-context`（历史漏项），selftest 新增 G7-liquid case（30→32）。**端点名清零（A 方案）**：`changed_files_report_w87.txt` 两行型号名改代称 + `MANIFEST_w87` 重生成。真机：端点 1 工具链闭环（file_write→file_read，设备侧 14 B 实读）+ 端点 2 严格逐字回声；journal 114/114 结算；停止三证未行使如实登记。

## 二、分歧裁决摘要（五份外审逐条，全文见 `docs/w89-dispatch.md`）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 四元组修法：深度线「同一份字节三算」 vs 莫斯线「hash-object -w」 | **深度线 + 莫斯线方案 2 合体：工作树单源**；否决 `-w`（向对象库写悬空对象）、否决全 index（W88 已登记 9 行全失效） | 工作树口径 = 被登记的字节就是磁盘上的字节，漂移检测语义最正确 |
| 2 | 端点名：A（redact 冻结件） vs B（声明已知边界） | **A**，范围限定 w87 一件 | 硬边界不能用「冻结」豁免；W32 等 56 个历史件按「历史段不回改」不动 |
| 3 | `--check-runs` 自证 | **修**：排除输入自身 | 外审复现坐实（假 id 100% 假绿） |
| 4 | POSIX 绝对路径 | **修**：isabs + realpath 双闸 | 正则只挡 Windows 形态 |
| 5 | `wave` 未使用 | **修**：前缀校验 | 外审 P3 |
| 6 | head 只验格式 | **修**：merge-base 祖先 | 外审 P3 |
| 7 | CI 接入方式 | **采纳 `--verify-all` 并入现有 step** | M3 净 0（不加 job） |
| 8 | G7 扩面 / G6 补边 | **采纳**（G7 扩面即触发条件成立） | 莫斯线两轮 P1 |
| 9 | roadmap 条数 23/26 vs 28 | **标注历史时点值**，不删历史行 | 莫斯线 P2-B |
| 10 | G19 空转 | **登记已知非缺陷** | 莫斯线 P2-C |
| 11 | importImage/readUtf8Capped | **本波修**（落安全区） | 莫斯线连续两轮 P0；行数预算到点预设 A |
| 12 | 文本预检脚本 | **不单开**，登记已知边界 | 不为收口再开收口波 |
| 13 | 最老两行挂账并车 | **不并** | 波次聚焦 |
| 14 | A-10 口径 | **到点预设：维持宽口径** | 用户未给字面 |
| 15 | 行数预算 | **到点预设 A：只落安全区** | 用户未给字面 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| 四元组 | blob 工作树 / sha·bytes 可退 index（部分暂存不同源） | 工作树单源三算 + clean 过滤 | 同源回归用例绿；旧口径必红（M1） |
| check-anchors | `git show :path` index 回退 ⇒ 部分暂存假绿 | 删 index 回退，工作树单源 | 42/34/34/0/8 rc=0 |
| 路径闸 | 仅 Windows 盘符/UNC 形态 | isabs + realpath commonpath | POSIX abs / `..` 逃逸 rc=1 |
| wave | 参数未使用 | 前缀校验 | 错波路径 rc=1 |
| head | 仅 40 hex 格式 | merge-base --is-ancestor | fake head rc=1 |
| check-runs | docs 内文件自证 | `--exclude` 自身 | docs 内假 id rc=1 |
| verify-all | 无（靠人记得跑） | 全台账扫描 + CI step | 篡改一行 sha ⇒ rc=1 |
| importImage | `readBytes()` 无界 ⇒ OOM | `BoundedRead.bytes(32MB)` fail-closed | 超限拒绝；正常照片通过 |
| importText | 私有 8KB 块解码（跨块 U+FFFD） | `BoundedRead.utf8()` | 截断点回退字符边界 |
| G7 | 只扫 core-design（新模块盲区） | 加 core-design-liquid/src/main | selftest G7-liquid 必红 |
| G6 | core-model 漏 core-log/kernel/context | 补三条禁止边 | 18 模块零命中 |
| @Test | 961 | +5（BoundedRead 3 + AttachmentImporter 2） | **966**，EXPECTED_TESTS 同提交对账 |

**生产代码 4 文件（+~56 行）+ 3 脚本硬化 + 守卫/CI；零阈值、零新增 Gradle 模块 / CI job / G 编号、状态列零动、零 `W89-` 行。**

## 四、「未美化判据」如实登记

1. **停止三证未行使**：本波 4 个 run 均在 2.2-64.5s 内完成结算，未构造停止窗口 —— 如实登记未行使，非 app 缺陷（操作时序），不冒充通过。
2. **端点 1/端点 2 首轮未逐字回引**：两轮模型均反问澄清（`W89ECHO1`/`W89ECHO2`），改用强制逐字题面后端点 2 逐字回引成立；端点 1 未重试强制题面 —— 逐字回引属模型侧行为，非 app 缺陷，不写成「回声通过」。
3. **MCP 未测**：用户指令本波不测 ⇒ ⛔vacuous；仅理论推演维持：`usesCleartextTraffic=false` 否决未解，0 server，不推断「MCP 不可用」。
4. **G19 空转**：`VACUOUS=1` 为有意棘轮（core-engine 无日志调用点），非缺陷；修掉一条就把棘轮改小，绝不为变绿改大。
5. **4B 模型未测**：W86 判定模型侧智商问题，恢复条件=用户显式要求。
6. **A-10 / 行数预算**：用户未给字面 ⇒ 按 W88 ⓓ 到点预设执行（维持宽口径 / 只落安全区），不代裁、不写第三条重复用例。
7. **首编不作锚**：首编 69,251,940 B / `71cb8490…` 与删包重建差 693,418 B（增量残留），按 W82 口径不作锚。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 63→**64**，零 `W89-` 行。
- `check-row-annotations 89` rc=0（NO_IDS：纯裁决段）。
- `verify-manifests`：全仓 **31 份 / 474 行 / ok=473 / bad=0 / selfref=1 / backslash=31 rc=0**；`--wave 87` 12/12、`--wave 88` 11/11、`--wave 89` 11/11。
- `check-anchors`：`scanned=42 checked=34 ok=34 mismatches=0 empty=8`。
- `register_late_anchor --verify 88`：9/9 OK rc=0；`--verify-all`：10/10 OK rc=0。
- 零 `@Test` 增删之外：+5（961→**966**）；Python unittest 25→**33**（新增 8 条，不计入 Kotlin 966）；全仓 main 40257→**40295**（+38）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 三路全 0 rc=0（g0_secret_gate_w89.txt） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40295/42500、G6 18 模块、G7 扩面 OK、G12 183/200、G20 149 |
| 1b arch-guard selftest | **32/32 PASS**（517s，后台跑；G7 两条 case 均 PASS） |
| 2 fulltest | **966/0/0/0**（16 模块有结果，2 无测试源集告警保留） |
| 3 DET | 删包重建两次同 sha `d319eaf1…` / 68,558,522 B；装机包 pm path 拉回同值（det_w89.txt） |
| 4 verify-manifests | 31 份 / 474 行 / ok=473 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界）：端点 1 两轮回声（W89ECHO1 反问澄清 1.8k/767；工具链 file_write 21ms→file_read 27ms→W89TOOLLOOP_OK，设备侧 workspace/w89.txt 14 B 实读，tools=2 activeMs=64519）；端点 2 两轮（W89ECHO2 反问澄清；`Reply_with_exactly_W89-PROBE-7Q4_and_nothing_else` → 逐字 `W89-PROBE-7Q4`，缓存 92.6%）；journal **started=114 / settled=114 / 0 未结算**；deviceLogTail 3 类脱敏判据（auto_compact=noop below_trigger / prefix fp changed=none / cached=n/a-usage）；停止三证未行使（§四.1）；MCP ⛔vacuous；1M R4；4B 未测；截图未回灌；整段 logcat / 凭据 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`8c61834..<批A 代码+证据+文档>`（批A：4 个 `.kt` + 3 个 Python 脚本 + 测试 + arch-guard/selftest/build.yml/roadmap + w87 证据 redact + w89 证据 11 件 + 台账/交接/验收物；批B 收尾纯 `.md`）。PAT 只 URL inline 一次性、不落盘、不新增 remote；push 后回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：推送 `8c61834..e3b8299`（批A 单提交：4 个 `.kt` + 3 个 Python 脚本 + 测试 + arch-guard/selftest/build.yml/roadmap + w87 证据 redact + w89 证据 11 件 + 台账/交接/验收物；批B 收尾纯 `.md` 随后）。**代码面交付锚 = `e3b8299` 的 Build `47339083676` success**（五 job 全 success，含 EXPECTED_TESTS 966 双向对账与新增的 `--verify-all` step）；Secret 面 `e3b8299` 的 Secret scan `47339083716` success。四字段：`47339083676` Build / completed / success / push / `e3b82996de185742c869a9c3c4d4291c2ab793b8`；`47339083716` Secret scan / completed / success / push / 同 head。

**W89 CI 红链**：本波推送**一次双绿，零判红**（批A 即 Build + Secret 双 success；无形态字面泄漏、无 MANIFEST 过期、无 EXPECTED_TESTS 失配）。批B 收尾为纯 `.md` 提交，按 `paths-ignore` 口径无 Build run，只声明存在（W29：不累计、不宣称 tip）。

| run id | workflow | status / conclusion / event | head | 处置 |
|---|---|---|---|---|
| `47339083676` | Build | completed / **success** / push | `e3b8299` | **代码面交付锚**（五 job 全 success） |
| `47339083716` | Secret scan | completed / **success** / push | `e3b8299` | **Secret 面交付锚** |
| `47340042365` | Secret scan | completed / **success** / push | `5e60dd1` | 批B 收尾（纯 `.md`；W29 只声明存在，不作锚） |

## 八、收尾契约（一次性终止，W89 版）

- ① `check-row-annotations 89` rc=0 ✅；② 状态列 awk 216/53/153/10 ✅、段 64 ✅、零 `W89-` 行 ✅；③ 脱敏 tracked + untracked 复扫 rc=0 ✅（门禁三路全 0）；④ `verify-manifests` rc=0 ✅ 且 W89 绿纸入仓 ✅；⑤ 变更报告按「本波区间 + 提交批次」✅。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29 口径）：不累计、不宣称 tip。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件（绿纸、终态 check-anchors、det/probe）由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：verify-manifests `rows==ok+bad+selfref`、check-anchors `checked==ok+mismatches`、register_late_anchor `ok+bad==rows` 均为机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：本波 +5（961→966），`build.yml` 常量同提交改。
- ⑬ **后到件四元组由脚本生成**：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` 复核漂移；`--verify-all` 全台账复核（W89 起接入 CI）；`--check-runs <file>` 复核 run 登记（排除输入自身）。

**W89 绿纸锚点（当场登记）**：`evidence/raw/w89/verify_manifests_w89_final.txt` git blob `a14d24737aae363e977aabfb7dd289782231befd`、内容 sha256 `20de52fcf5f3e4d72d5374fab842cdb6539ebee8953f92ac53608dfa624c065e` / **2841 B（LF blob 口径）**；summary `manifests=31 rows=474 ok=473 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = 8c618347d48d51894caf6b105697637dc4250220`（绿纸生成时 HEAD）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）

- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解，0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。

### ⓑ 已结案（裁决层关闭，不动状态列）

（无新增。）

### ⓒ 条件触发钩子（带触发信号 + 到点预设）

- **A-10 窄口径用例**：触发信号 = 用户裁决窄口径；到点预设 = 维持宽口径登记（本波已按预设执行）。
- **发现 A**（非 OR style 无条件发 `enable_thinking:true`）：触发信号 = 出现 `supportsReasoning=true` 端点；到点预设 = 维持现状并留痕。
- **--redact-hits 显示层掩码**：随批候选，只在门禁脚本本来就要改时同批落地。
- **四闸门 selftest 生产入口推广**：不逐项推广；确要加须同时删一条同型旧条款（M3 净 0）。
- **G6 补 core-model 剩余禁边 / G7 再扩面**：触发信号 = 下次 arch-guard 改动；加一条删一条净 0。
- **文本预检脚本（收尾批硬门）**：触发信号 = 用户要求；本波登记为已知边界，不单开。

### ⓓ 待字面（必须带截止波 + 到点预设）

- **行数预算裁决（W88 遗留，本波到点预设已执行 A）**：功能只落安全区（core-engine / core-data / feature-tools）；红区（core-agent 6467/6500、feature-chat 3474/3520、feature-settings 3452/3500、core-design-liquid 4326/4400、core-context 1571/1650）只做测试与文档。截止波 = 下一功能波开波前；到点预设 = A（本波已执行）。用户给字面则按字面覆盖。
- **A-10 口径裁决（W88 遗留，本波到点预设已执行）**：维持宽口径已交付登记，窄口径钩子不触发。截止波 = W89（本波已到点）；到点预设已执行。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w89-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W89 段；④ `evidence/raw/w89/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + check-anchors + det + device_probe + journal tail + device log tail + 变异件）；⑤ `scripts/register_late_anchor.py` + `scripts/check-anchors.py` + 测试（diff 可查）；⑥ W87 证据件 redact + MANIFEST_w87 重生成（diff 可查）；⑦ `docs/w89-dispatch.md` 派单卡（裁决留痕）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；停止三证未行使如实登记；A-10 与行数预算按到点预设执行、用户给字面则覆盖；W87 冻结件仅 redact 两行端点名、其余字节未动；首编不作锚。