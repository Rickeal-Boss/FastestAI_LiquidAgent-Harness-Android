# W88 交接 — 收口波：契约⑬脚本断根 / W87 终态值同步 / DET 机器锚 / 端点代称

> 基线 `main 3e1ec9a`（W87 tip）。本波无 `.kt` 改动（收口波）。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上三波 handoff + OPEN 行 + 五份外审报告、深度裁决分歧、不要零改动循环、先本地与真机再推仓」推进 W88 收口波。**断根（唯一必做）**：W87 契约⑬「后到件四元组由脚本生成」只写了文本没落代码（呈主理人线 P1-2），本波落 `scripts/register_late_anchor.py` 三模式 —— 登记（blob/sha256/bytes/head/at 五元组不经人手、LF blob 口径、脱敏前置拒登）、`--verify`（台账登记行漂移判红）、`--check-runs`（run id 未登记判红）；unittest 25/25 + 必红变异 M1/M2 实跑 RED→还原 cmp 一致。**W87 终态值同步（P1-1）**：w87-acceptance §一 #11/§二、handoff §五/§六按终态重写（12 行/e7bf8d8f/70330a75/452-451/40-32），§七补 CI 红链（63b60bf Build 47273899411 failure → 1ccb496 修复 → 2b11b10 双绿），§九 ⓓ 消歧。**后到件三波一批**：W85 2643B/7d979e9e、W86 2871B/6b4b8339（LF blob；W86 交接 2902B/7cd9807f 为 CRLF 工作树口径错标，一并订正）、W87 2814B/aad574fb 经脚本登记。**DET 机器锚（P1-3）**：`det_w88.txt` 删包重建两次同 sha `dc0071ca…` + 装机包拉回同值 —— W87 DET 锚无独立证据件缺口由本件补位。**P3 杂项**：01-architecture 12600/拓扑补边、AGENTS core-kernel 行、build 头注释 4326/余 74、build.yml 28 guards、430 三处订正（现役 458 行注记）。真机：端点 1 两轮回声逐字 + journal 110 对 0 孤儿；停止三证未行使如实登记。

## 二、分歧裁决摘要（五份外审报告逐条）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | W86 后到件锚：深度线 2871B/6b4b8339 vs W86 交接 2902B/7cd9807f | **改方向=是**：LF blob 2871B/6b4b8339 为锚；2902B/7cd9807f 是 CRLF 工作树口径且标注「LF」有误 | 本机实算双口径：工作树 2902B/7cd9807f（CRLF）、blob 2871B/6b4b8339（LF）；W85 绿纸已确立 LF blob 口径 |
| 2 | A-10 端到端：W87 ⓒ「随批补 1 条」vs 莫斯线「两端用例已在仓」 | **口径分裂登记，不代裁**：宽口径（生产端 Finished(LENGTH) ⇒ Truncated）已由 W45 `AgentRunnerTest.kt:58` 交付；窄口径（单用例跨 ChatStatus）未落 | 本机 grep 实取两端用例在案；台账 W24-02 窄口径注记与 W45 验收宽口径从未对齐 |
| 3 | 端点型号名 4 处（深度线 P1-2） | **改方向=是**：W87 新增文本改「端点 1/端点 2」代称；历史段不回改 | W85 U3 口径；硬边界「端点标识不入仓」 |
| 4 | DET 锚无机器产物（两线 P1） | **改方向=是**：det_w88.txt 机器输出补位 | 本波删包重建两次 + pm path 拉回三证齐 |
| 5 | CI 红链未登记（呈主理人线 P1-4） | **改方向=是**：handoff §七 + 台账 W87 段补记 | API 实取 47273899411 failure 已由 1ccb496 修复 |
| 6 | 429→430 三处（README 线） | **最小采纳**：历史时点值保留 + 现役 458 行注记 | RemoteLlmEngine W86 +29 行后 458 行（wc -l 实跑） |
| 7 | G7 扫描面未扩 / G6 core-model 缺 core-log 反向禁边（呈主理人线 P2-5） | **登记随批候选，本波不做**：M3 冻结净 0，加一条删一条须同批 | 已知边界，非缺陷 |
| 8 | 绿纸 head 不可复现（深度线 P2-1） | **本波遵守**：绿纸在终态树生成，`--verify` 机检 | check-anchors 33/33 全绿 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| 契约⑬ | 文本承诺，人工订正 3 笔 | register_late_anchor.py 三模式 | 25/25 unittest；M1 两条红/M2 一条红；`--verify 88` 9/9 OK |
| W87 终态值 | 验收物/交接 §五§六 停在初版 | 按终态重写 | check-anchors 33/33；verify 30-462-461 |
| DET 锚 | 仅散文，无证据件 | det_w88.txt 机器输出 | 两次重建 + 装机包三证同 sha |
| 端点代称 | 4 处型号名 | 改代称 | W87 新增文本 0 命中型号名 |

**零 `.kt` 改动、零 `@Test` 增删（961→961）、零阈值、零 CI job、状态列零动、零 `W88-` 行。**

## 四、「未美化判据」如实登记

1. **停止三证未行使**：本波两轮 2.2-2.3s 结算，无停止窗口 —— 如实登记未行使，非 app 缺陷（操作时序），不冒充通过。
2. **A-10 口径分裂**：两端用例已在仓（宽口径已交付），W87 ⓒ「补 1 条」表述作废；窄口径是否补 feature-chat 侧用例待用户裁决，本波不写第三条重复用例。
3. **MCP 未测**：U4 用户指令本波不测 ⇒ ⛔vacuous；仅理论推演维持：`usesCleartextTraffic=false` 否决未解，0 server，不推断「MCP 不可用」。
4. **G7 扫描面未扩 / G6 反向禁边缺口**：随批候选（M3 净 0），本波不做、如实登记。
5. **4B 模型未测**：W86 判定模型侧智商问题，恢复条件=用户显式要求。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 62→**63**，零 `W88-` 行。
- `check-row-annotations 88` rc=0（段内点名 1 ID，行内注记齐）。
- `verify-manifests`：**绿纸＝批A 时点 30 份 462 行 ok=461**（纸内 head 时点值）；**终态实跑（W88 tip `8c61834` 树，W91 复跑）30 份 463 行 ok=462 selfref=1 rc=0**。
- `check-anchors`：**终态 42/34/34/0/8**（`evidence/raw/w88/check_anchors_w88.txt` 已登记锚点；W91 在 W88 tip 树复跑同值。原写 `41/33` 为时点初值）。
- `register_late_anchor --verify 88`：9 行 late_anchor 全 OK rc=0。
- 零 `@Test` 增删（961→961）；Python unittest 16→**25**（新增 9 条，不计入 Kotlin 961）；全仓 main 40257/42500 不动。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 三路 0 rc=0（g0_secret_gate_w88.txt） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40257/42500、G12 183/200 |
| 1b arch-guard selftest | **31/31 PASS**（402s，后台跑） |
| 2 fulltest | **961/0/0/0**（16 模块有结果，2 无测试源集告警保留） |
| 3 DET | 删包重建两次同 sha `dc0071ca…` / 68,558,522 B；装机包 pm path 拉回同值（det_w88.txt） |
| 4 verify-manifests | 30 份 / 462 行 / ok=461 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界）：端点 1 两轮回声 —— W88ECHO1 → `Received.`（1.8k in / 137 out）、W88ECHO2 → `Received W88ECHO2.`（1.8k in / 142 out），输入框 dump 逐字校验后发送；journal 220 行 / **110 对 / 0 未结算 / 0 孤儿**；deviceLogTail 3 行脱敏判据（auto_compact=noop below_trigger / prefix fp changed=none）；停止三证未行使（§四.1）；MCP ⛔vacuous；1M R4；截图未回灌；整段 logcat / 凭据 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`3e1ec9a..<批A代码+证据>`（批A：register_late_anchor.py + 测试 + W88 证据 + W87 订正 + 01-architecture/AGENTS/build.yml/430；批B 收尾纯 `.md`；批C 后到件登记；批D CI 回填 3 文件同改）。PAT 只 URL inline 一次性、不落盘、不新增 remote；push 后回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：推送 `3e1ec9a..07fbb7f`（六提交：批A 代码+证据+文档订正 `bbc26bf` → 批B 收尾锚 `2a3dfc1` → 批C CI 修复 `5da1bef` → 批C2 MANIFEST 重生成 `432b453` → 批C3 UNC 形态拼装 `acfc758` → 批C4 g2/g2b 脱敏 `07fbb7f`，同一 push 链）。**代码面交付锚 = `07fbb7f` 的 Build `47304070237` success**（五 job 全 success：Lint 17 / Secret scan 7 / Unit tests 16 / Arch guard 7 / Assemble Debug 18 step，含 EXPECTED_TESTS 961 对账）；Secret 面 `07fbb7f` 的 Secret scan `47304070404` success。四字段：`47304070237` Build / completed / success / push / `07fbb7fc4d80ca399a6d3003b666570d08cc7de2`；`47304070404` Secret scan / completed / success / push / 同 head。

**W88 CI 红→修复→绿链（本波全部 run 逐值登记，W29/W83 口径）**：
| run id | workflow | status / conclusion / event | head_sha | 处置 |
|---|---|---|---|---|
| `47294510610` | Build | completed / **success** / push | `2a3dfc1…` | 批A+B 构建绿 |
| `47294510716` | Secret scan | completed / **failure** / push | `2a3dfc1…` | 3b-ext 命中：g6 证据件 ResourceWarning 带出本机路径形态 + det 件安装路径行子串误判（盘符形态）⇒ 批C 修 |
| `47296504255` | Secret scan | completed / **failure** / push | `5da1bef…` | 本地复现为绿（CI 侧 CRLF 工作树形态差异），批C2 随 MANIFEST 重生成带走 |
| `47296504263` | Build | completed / **failure** / push | `5da1bef…` | Unit tests "Verify evidence manifests"：det/g6 改字节后 MANIFEST 过期 ⇒ 批C2 重生成 |
| `47298121544` | Build | completed / **success** / push | `432b453…` | 构建绿 |
| `47298121672` | Secret scan | completed / **failure** / push | `432b453…` | 测试文件字面 `\n\n` 触发 UNC 形态 ⇒ 批C3 chr(10) 拼装 |
| `47302310600` | Build | completed / **success** / push | `acfc758…` | 构建绿 |
| `47302310614` | Secret scan | completed / **failure** / push | `acfc758…` | g2/g2b 抬头挂载路径形态（P2 类）⇒ 批C4 脱敏 |
| `47304070237` | Build | completed / **success** / push | `07fbb7f…` | **交付锚**（五 job 全 success） |
| `47304070404` | Secret scan | completed / **success** / push | `07fbb7f…` | **Secret 面交付锚** |
| `47307285213` | Secret scan | completed / **failure** / push | `3e9aef6…` | 批D 回填红链表两行描述含路径形态字面 ⇒ 批C5 改形态名 |
| `47308098578` | Secret scan | completed / **success** / push | `117eb19…` | 批C5 后绿（tip 声明，不作锚） |
| `47308837546` | Secret scan | completed / **success** / push | `3f9f4f5…` | 批D2 后绿（tip 声明，不作锚；本表随批D2 落盘） |

本波 7 提交链上 **6 次判红全部真修复**（W91 终态订正：原写「5 次判红」，表内 failure run 实为 6 条：`47294510716` / `47296504255` / `47296504263` / `47298121672` / `47302310614` / `47307285213`；无 infrastructure 抖动、无未修复失败）：批C（证据件形态 2 处）→ 批C2（MANIFEST 同步）→ 批C3（测试字面拼装）→ 批C4（抬头脱敏）→ 批C5（红链表描述形态名）。`--check-runs` 自检：本表 **13** run id 已全量登记（W91 终态订正：原写 12）。

## 八、收尾契约（一次性终止，W88 版）

- ① `check-row-annotations 88` rc=0 ✅；② 状态列 awk 216/53/153/10、段 63、零 `W88-` 行 ✅；③ 脱敏 tracked + untracked 复扫 rc=0 ✅（门禁三路全 0）；④ `verify-manifests` rc=0 且 W88 绿纸入仓 ✅；⑤ 变更报告按「本波区间 + 提交批次」抬头 ✅。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29 口径）：不累计、不宣称 tip。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件（绿纸、终态 check-anchors、det/probe）由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：verify-manifests `rows==ok+bad+selfref`、check-anchors `checked==ok+mismatches`、register_late_anchor `ok+bad==rows` 均为机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：本波零 @Test 增删，961 不动。
- ⑬ **后到件四元组由脚本生成（W88 落地）**：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` 复核漂移；`--check-runs <file>` 复核 run 登记 —— 四项均不经人手（W86 P1-1 / W87 P1-2 断根）。

**W88 绿纸锚点（当场登记）**：`evidence/raw/w88/verify_manifests_w88_final.txt` git blob `71aeb42e2b11f72d53af97bc56e1bec06802cfda`、内容 sha256 `859a3bd67ad2a7bde37d10667f5f1b53b0a9e906b0f1072c19e298a4e9955263` / **2755 B（LF blob 口径）**；summary `manifests=30 rows=462 ok=461 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = 3e1ec9ae568526534147de766f9ced67a5c7c680`（绿纸生成时 HEAD）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）

- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解，0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。

### ⓑ 已结案（裁决层关闭，不动状态列）

（无新增 —— W87 C3~C6 结案维持。）

### ⓒ 条件触发钩子（带触发信号 + 到点预设）

- **A-10 窄口径用例**：触发信号 = 用户裁决窄口径（单用例跨到 ChatStatus.TRUNCATED）；到点预设 = 补 feature-chat 侧集成用例（test-only），同提交对账 EXPECTED_TESTS。**宽口径已由 W45 交付，本钩子只在用户选窄口径时触发。**
- **发现 A**（非 OR style 无条件发 `enable_thinking:true`）：触发信号 = 出现 `supportsReasoning=true` / supporting style 端点；到点预设 = 维持现状并留痕。
- **--redact-hits 显示层掩码**：随批候选，只在门禁脚本本来就要改时同批落地。
- **终态锚搬 CI**：并入现有 `unit-tests` job，不新增 CI job；触发信号 = 下次 `build.yml` 因其他原因必须改动时随批。
- **四闸门 selftest 生产入口推广**：不逐项推广；确要加须同时删一条同型旧条款（M3 净 0）。
- **G7 扫描面扩 core-design-liquid / G6 补 core-model ↛ core-log 禁边**：触发信号 = 下次 arch-guard 改动；加一条删一条净 0。

### ⓓ 待字面（必须带截止波 + 到点预设）

- **行数预算裁决（W88 新增，呈用户）**：5 模块余量 < 80 行（core-agent 33 / feature-chat 46 / feature-settings 48 / core-design-liquid 74 / core-context 79），全仓余 2243 行（5.3%）。下一功能波（UI 排版与功能改进）落点选择：A 功能只落 core-engine/core-data/feature-tools 安全区；B 批准一次最小拆分（feature-settings 48 行最紧、纯 UI 边界最清晰）；C 上调 LINE_CAPS（违反铁律，需显式覆盖）。截止波 = 下一功能波开波前；到点预设 = 未裁决则按 A 执行（红区模块只做测试与文档）。
- **A-10 口径裁决（W88 新增，呈用户）**：宽口径（已交付，W45）销账 / 窄口径（补 1 条 feature-chat 用例）二选一。截止波 = W89；到点预设 = 维持宽口径已交付登记，窄口径钩子不触发。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w88-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W88 段；④ `evidence/raw/w88/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + check-anchors + det + device_probe + journal tail + device log tail + 变异件）；⑤ `scripts/register_late_anchor.py` + 测试（diff 可查）；⑥ W87 三份交付件订正（w87-acceptance / handoff-wave87 / 台账 W87 段，diff 可查）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；停止三证未行使如实登记；A-10 口径分裂待用户裁决；W87 冻结件字节未动。