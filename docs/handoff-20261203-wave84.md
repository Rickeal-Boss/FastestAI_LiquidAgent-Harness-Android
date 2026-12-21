# W84 交接 — 收口波：CI 全链回填 / 契约⑧终态执行 / 生成器入仓口径 / 描述句纪律

> 基线 `main 77fe18b`（W83 tip）。代码批 `bb1df23`。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上十波 handoff + OPEN 行、深度裁决分歧、先本地与真机再推仓 CI、不要零改动循环」推进。六份外审（呈主理人线 / W80–W83 四波合订线 / W83 深度线 / 七波线 / W81–W83 线 / W83 修补线）分歧逐条裁决（§二）。**本波是 W83 的收口波，不是新代码波**：① CI 全链回填到 W83 tip（六 run 四字段实取，补 `2ed8d75` 第二次 Secret 红与 `77fe18b` 最终绿，推送行改七提交）；② 契约⑧在 tip 终态**真正执行一次**（`check-anchors` 输出另立 `evidence/raw/w84/`，W83 证据件字节冻结）；③ `gen-manifest.py` 修成「照跑产物 == 入仓清单」（默认排除清单自身与绿纸，`--with-late` 保留诊断面）；④ `check-anchors.py` 的 summary 从单值 `entries` 改五元组 `scanned/checked/ok/mismatches/empty`（两次遗留的 P2 断根）；⑤ `w82-dispatch.md` 删与 A-12 订正冲突的矛盾句；⑥ `w83-acceptance.md` 补绿纸锚点节（恢复台账 / 验收物 / 交接三处同值）；⑦ 收尾契约新增「描述句写形态名不写字面量」+「docs 文本过 3b-ext 形态预检」两条。真机：三模型逐字（A ✅ / B ✅ / C 固定输出 ⛔ 模型侧）+ 停止三证（A 上行使）+ journal 80 对 0 孤儿。

## 二、分歧裁决摘要（逐条，全文口径见台账 W84 段）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | CI 回填范围（呈主理人线 P1-1 / 深度线 P2-2） | **改方向=是**：补 `2ed8d75`（Secret 二次红 / Build 绿）、`253756d`（无独立 run）、`77fe18b`（最终 Secret 绿）；推送行改七提交 | 六 run 四字段 curl 实取，runs 列表 25 条核对 |
| 2 | 终态重跑 `check-anchors`（P1-2） | **改方向=是**：输出另立 w84 目录；W83 证据件字节冻结 | 现役复算 `scanned=28 checked=20`，W83 纸 head 停在 `c06463b` |
| 3 | `entries` 口径（P2-2/P2-4 两次遗留） | **改方向=是**：改五元组，`checked == OK + MISMATCH` | 旧值 28 与 20 条 OK 行对不上 |
| 4 | `gen-manifest` 与入仓清单不同源（P2-3） | **改方向=是**：默认排除两类后到件 | 旧版跑 83 产 13 行 vs 入仓 11 行 |
| 5 | `w82-dispatch` :142 矛盾句（P2-1） | **改方向=是**：删矛盾句、保留 xargs 口径纪律 | 与同文件 A-12 订正直接冲突；六份外审一致点名 |
| 6 | U3 逐字栏被脱敏（深度线 P2-3） | **改方向=部分**：标注「脱敏转述」+ 语义逐字保留，**不回写 provider 字面** | 制品硬边界要求 provider 名不入制品；逐字栏被加工须显式声明 |
| 7 | 3b-ext 文档描述句白名单（深度线 P3-3） | **改方向=否**：不加白名单（白名单即新旁路）；改收尾契约「描述写形态名」+ docs 预检 | W47/W82/W83 三次教训：任何扫描面收窄都是洞 |
| 8 | selftest 生产入口推广到四闸门（四波线建议 3） | **本波不做**：登记后续波 | 本波已是收口波，四闸门逐个加生产路径用例属新增判据工程 |
| 9 | `retryMillis` 消费 / 显式 LENGTH / 账本体检（七波线建议 4 等） | **维持观察**：不新开号、不冒充已收 | A-9/A-10/A-11 已有裁决；本波非代码波 |
| 10 | `core-design` 拆分 / `core-kernel` 二选一 | **悬置**：等用户字面 | 用户本波未给值；W16-03 责任面维持 OPEN |

## 三、代码修法（根因 → 处置 → 判据）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| `gen-manifest.py` 口径 | 目录里有什么就写什么 ⇒ 跑 83 产 13 行（多清单自身 + 绿纸），与入仓 11 行不同源 | 新增 `LATE_RE` 排除 `MANIFEST_w<N>.txt` 与 `verify_manifests_w<N>_final.txt`；`--with-late` 显式包含 | 跑 83 产 **11 行，与 `MANIFEST_w83.txt` 逐字节一致**；`--with-late` 13 行 |
| `check-anchors.py` summary | `entries=28 mismatches=0`，但只有 20 条实际校验（8 条四元组全空被 `continue`） | 输出 `scanned/checked/ok/mismatches/empty` 五元组 | `scanned=28 checked=20 ok=20 mismatches=0 empty=8`；`checked==ok+mismatches` |
| `w82-dispatch.md` :142 | 「R1 的 4079 即分批坑可疑来源」与 A-12 订正矛盾 | 删该括注，保留「逐文件 awk 累加」纪律 | 与同文件 A-12 / §3.4 订正一致 |

**零 `.kt` 改动、零 `@Test` 增删（958→958）、零阈值、零 CI job、零新增 Gradle 模块。**

## 四、「未美化判据」如实登记

1. **端点 C 固定输出**：题面 `Reply verbatim only: W84ECHO3` ⇒ 输出 `This is the final answer`（6 out），与 W83 观察同型。判 **模型侧行为、非 app 缺陷**，不写成「三模型逐字通过」。
2. **端点 C 上 7 次停止尝试全部未产生 `cancelled=true`**：该端固定 6 token、run 在 1–10s 内自然结束；点停止时 run 已收尾（journal 全 `cancelled=false`）。判 **测试构造不成立**，不是停止路径缺陷 —— 停止路径换到端点 A（可长输出）后以同型三证通过。
3. **停止的结算时延**：`activeMs=18293`（点停止 → run 结算 18.3s，含阻塞读等待），与 W83 的 21.4s 同型。如实登记，不写成「秒断」、不当新缺陷。
4. **端点 B 的 W83/W84 差异**：W83 同端对同类题面固定输出固定句（判 ⛔），本波复测逐字通过。本波零 `.kt` 改动 ⇒ 属**端点行为波动**，非 app 变更。
5. **`device_probe_w83.txt` 型号名残留**：模型 B 行保留一处档位型号字面（W83 脱敏漏网）。证据件字节冻结、回改会连锁重锚 MANIFEST / 绿纸 / 三处登记 ⇒ **不回改**，登记于台账 W84 段；本波新证据件已按「端点 A–C 代称 + 大模型档/轻量档」执行。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 58→**59**，零 `W84-` 行。
- `check-row-annotations 84` rc=0（段内只点名 `W16-03`，行内已补 W84 注记）。
- `verify-manifests`：**25 份 / 399 行 / ok=398 / bad=0 / selfref=1 / faults=0 / backslash=31 / rc=0**；w83 11 行 0 反斜杠。
- `check-anchors`：证据批时点 `scanned=28 checked=20 ok=20 mismatches=0 empty=8`；收尾批登记 W84 绿纸后终态 **`scanned=32 checked=24 ok=24`**（见 `evidence/raw/w84/check_anchors_w84_final.txt`）；`--selftest` 11 态 `SELFTEST_FAILS=0`。
- 零 `@Test` 增删（958→958）/ 零阈值 / 零 CI job / 零新增 Gradle 模块。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁四态 | 默认 rc=0 / `PATHS=docs` rc=2+SCOPE_LIMITED / `INTERNAL=1+PATHS=docs` rc=0+`GATE_SCOPE_INTERNAL` / `INTERNAL=1` 空 rc=2+SELF_FAULT |
| 1 门禁 selftest | GREEN `SELFTEST_FAILS=0` rc=0 |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40224/42500、G12 183/200、core-design 12600/12600、core-kernel 449/450 |
| 2b arch-guard selftest | **31/31 PASS**（329s，后台跑） |
| 3 fulltest | **958/0/0/0**（15 模块） |
| 4 DET | 删包重编 sha `d3f25e58…` / 68,558,522 B —— **与 W83 锚点逐字节一致**（零 `.kt` 波） |

真机（端点 A–C 代称，Android 13 有线 adb，唤醒三步法）：A 逐字 `W84ECHO1` ✅（1.8k in / 60 out）、B 逐字 `W84ECHO2` ✅（1.8k in / 136 out）、C 固定输出 `This is the final answer`（1.4k in / 6 out）⛔ 模型侧；停止三证在 A 上：UI 回「发送」/ journal `cancelled=true` activeMs=18293 / 落盘日志 `run cancelled: chars=3750 rounds=1`；journal 160 行 / **80 对 / 0 未结算 / 0 孤儿**（true 10 / false 70）。MCP 未测（U4）；1M 满窗未行使（R4）；截图未回灌；未回灌整段 logcat。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`77fe18b..57fb90e`（**四提交**：代码批 `bb1df23` → 证据批 `8611af6` → 收尾批 `67f3222` → 终态证据 `57fb90e`）。PAT 只作 URL inline 一次性使用、不落盘、不新增 remote；push 后回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：

- **代码面交付锚 = `57fb90e` 的 Build `47080789006` success**（head_sha=`57fb90e…`，事件 push；五 job 全 success —— Unit tests / Assemble Debug (JDK 21) / Arch guard / Lint / Secret scan）。
- **Secret 面 = `57fb90e` 的 Secret scan `47080788884` success**。
- 四字段：`47080789006` Build / success / push / `57fb90e`；`47080788884` Secret scan / success / push / `57fb90e`。
- 本波四提交同一 push ⇒ CI 为 push head 跑，Build 覆盖全部代码改动；终态证据批为纯证据文本，仍在同一 push 内。
- 回填本段后的纯 `.md` 提交按 `paths-ignore` 跳过 Build、只跑 Secret —— 按 W29 只声明存在、不作交付锚。

## 八、收尾契约（一次性终止，W84 版）

- ① `check-row-annotations 84` rc=0 ✅；② 状态列 awk 216/53/153/10、段 59、零 `W84-` 行 ✅；③ 脱敏 tracked + untracked 复扫显式 rc=0 ✅（新增证据件 11 件逐件 `--check` rc=0，门禁默认入口 rc=0）；④ `verify-manifests` rc=0 且 W84 绿纸入仓 ✅；⑤ 变更报告按「本波区间 + 提交批次」抬头 ✅。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29 口径）：不累计、不宣称 tip。
- ⑦ **新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫**（W84 扩展：契约 ⑦ 原先只覆盖证据文本，本波起 docs 同样预检）。
- ⑧ **收尾批落盘后必须重跑 `check-anchors.py` 并把输出入证据**（W83 立、W84 首次在终态真执行：`evidence/raw/w84/check_anchors_w84_final.txt`，`scanned=32 checked=24 ok=24 mismatches=0 empty=8`；W85 订正：本条原指证据批时点件 `check_anchors_w84.txt`（28/20），终态真值以 `_final.txt` 为准）。
- ⑨ **描述句不得抄写被禁字面量**（W84 新增，W83 两次 Secret 红的根因）：文档里描述门禁命中时一律写**形态名**（如「盘符路径形态」「设备序列号形态」），不得把命中字面原样抄进描述句 —— 否则「修复动作」自己重新引入命中（自指递归）。
- ⑩ **门禁/清单生成顺序**：证据件落盘 → 脱敏复扫 rc=0 → `gen-manifest.py`（默认口径，产物须与目录内既有清单同源）→ 提交证据批 → 生成绿纸 → 登记三元组 → 收尾批。
- **W84 绿纸锚点（当场登记）**：`evidence/raw/w84/verify_manifests_w84_final.txt` git blob `3da32fcbb722416f4a665782480a5a38e5b8c32d`、内容 sha256 `70501e76867d8929b3272e1c38b6fc2a3489be5dec109603e0b3efd2f170cef7` / **2411 B（LF blob 口径；工作树 CRLF 不是锚点）**；summary `manifests=26 rows=411 ok=410 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = 8611af634aab9f1c123418adefae5714273292e0`（证据批提交；取证时 HEAD）。双命令：blob id = `git hash-object`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界

- 未做：`core-design` 模块级拆分（用户未给值）；`core-kernel` 二选一；发现 A；两版定版；MCP 端到端；1M 满窗；doze；端点 D；`retryMillis` 消费（登记观察）；显式 LENGTH 端到端（登记观察）；四闸门 selftest 生产入口推广（登记后续波）。
- 不写成通过：MCP ⛔vacuous；1M R4 永久不得写通过；端点 C 逐字 ⛔（模型侧）；「测试全绿」≠「行为级必红已证」；`cancelled=true` 的结算时延不写成「秒断」。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备序列号 / 本机路径 / 私人图片 / 整段 logcat / 截图。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w84-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W84 段 + `W16-03` W84 行内注记；④ `evidence/raw/w84/` 全部件（MANIFEST + 绿纸 + g0/g2/g3/g4/g5 + check-anchors 两件 + 真机 probe / journal tail / 设备日志 tail + DET 哈希）；⑤ W83 文档三处回填（`w83-acceptance.md` §七/§八、`handoff-20261203-wave83.md` §七、`w83-dispatch.md` U3 标注）；⑥ `docs/w82-dispatch.md` 矛盾句订正。

**制品（不含）——硬边界**：会话历史 / 凭据（含本轮 PAT 与任何 token）/ 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；门禁 selftest GREEN 为 W84 实测；MCP ⛔vacuous；1M R4 永久边界；端点 C 逐字 ⛔（模型侧）；`device_probe_w83.txt` 型号名残留属 W83 冻结件、已登记不回改；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）。
