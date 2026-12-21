# W91 交接 — P0 端点标识底座 + 功能第一车：沙箱树状懒加载 / 系统分享 / 主页入口

> 基线 `main ba5e573`（W90 tip）。本波 = 四份 W90 外审 P0 收口 + 用户字面功能第一车（⑥ 树 / ④ 分享 / 主页入口替换）；①② 源码预览追认现役（零代码）。推仓与 CI 状态见 §七。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上三波 handoff + OPEN 行 + 四份外审报告、深度分析裁决分歧及方向、W91 开始加入新功能、本地 + adb 调试、真机没问题推仓、交外部审查」推进。**P0（先做）**：四份 W90 外审收敛的「端点型号名回归」一次收口——W90 新增文本 12 处 + 端点 4 的型号名/provider 缩写 4 处全部改代称（历史段不回改）；新建 `scripts/check_endpoint_names.py` 把「零回灌」变成机器判据：**行级双键白名单**（`<sha256>  <path>`，两键同中才豁免——文件级会被台账追加击穿、单键会被「历史行搬新文件」击穿，W48→W49 同型）、词表运行时拼装（脚本自排除）、探针哨兵负控、`scanned==0` 与缺册均 rc=2；本地 `w46` 与 CI `secret-scan.yml` **同脚本单源**接入；`--selftest` 逐词正控 + 双键真实端到端（审查后补强）。三锚复核：重生成 `MANIFEST_w90` 后全仓 `verify-manifests` rc=0，绿纸只含计数快照 ⇒ 字节不变、W90 `late_anchor` 不漂移。`LATE_START_RE` 放宽堵 `path =`/`PATH=` 变体（+3 用例）。W88 五组数值按终态订正（W88 tip 树实跑 30/463/462、42/34/34/0/8；9 行 / 11 行 / 6 红 / 13 run）。**功能第一车（用户字面）**：⑥ 沙箱由逐层下钻改**树状懒加载**（单层 `listDir` 复用、canonical 判定原样、展开才读盘、折叠保缓存、300 可见节点上限、缩进上限 6 层、错误改 inline 横幅）；④ **系统分享导出**（`ACTION_SEND` + `FileProvider`，authority `${applicationId}.sandbox`，paths 只含 `harness/workspace/`；越界/无接收方走失败 Toast 不静默）；主页顶栏 Settings 图标 → **沙箱工作空间入口**（设置保留底部 Tab）；①② `TEXT_EXTENSIONS` 22 项源码文本预览 = 用户字面「不渲染、入口对 20+ 扩展名开放」的现役形态，零代码归 ⓑ。**审查后补强**：`scanned==0` 判故障、缺册由 `cmd_scan` 判 2、双键 selftest 改真实端到端、`--rebuild-book` 自排除、词表裸 provider 缩写改区分大小写、`LATE_LINE_RE` 尾部锚、错误不吞树、cap 文案、缩进上限、toggle 双击竞态、分享越界不静默；Kotlin `@Test` 966→**978**（同提交 `EXPECTED_TESTS`）。**挂账方向项一律不代裁**；W5-02 / W9-08 到点预设执行（行内注记、状态列零动）。

## 二、分歧裁决摘要（四份 W90 外审 + 方案席复核，全文见 `docs/w91-dispatch.md`）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 型号名 redact 范围「12 处」vs 实盘 | **以 grep/门禁实盘为准**：W90 新增文本 20 token / 10 行 / 4 文件（含端点 4 的型号/provider 缩写 4 处） | 逐文件 grep；历史段 15+ 处不回改 |
| 2 | 门禁方案：fixture 文件级册 / 只扫新文件 / 行级单键 / 行级双键 | **行级双键** | 文件级被台账追加击穿；单键被「历史行搬新路径」击穿（W48→W49 同型，方案席实测） |
| 3 | 绿纸是否重出、late_anchor 是否重登记 | **不重出、不重登记** | 绿纸只含计数快照；MANIFEST 重生成后 33/496/495 不变；W90 纸 sha 40d143… / 493 B 实测一致 |
| 4 | `LATE_START_RE` 放宽 vs 保持 | **放宽到 `^\s*>?\s*late_anchor\b`** | 台账 11 行全匹配、行中裸词 0 误判；`path =`/`PATH=` 变体必红 |
| 5 | W88 五组数值：改冻结件 vs 新增终态件 | **按终态订正 + 时点/终态双标注** | W88 tip `8c61834` 树实跑；呈主理人线 P1-4 处方 |
| 6 | ⑥ 树：改造现役 vs 新页并存 | **改造现役（单一树页）** | 用户字面「全部产物（树状列表）」；双页会双份维护 |
| 7 | 树节点上限 | **300 可见节点 + 触顶提示** | 有界读纪律（W89/G24）；触顶不丢缓存 |
| 8 | ④ 形态：ACTION_SEND / SAF 另存 / DocumentsProvider | **ACTION_SEND** | 用户字面「弹出系统分享」；ACTION_VIEW 不引入 |
| 9 | 分享越界（fileFor null） | **失败 Toast，不静默** | 审查 P1-1；与「点了没反应」同一坏形态 |
| 10 | 分享是否进审批穷举表 | **不进** | 表语义 = 模型工具调用产生审批决策；分享是用户手动 UI 出口 |
| 11 | ③ 文件加附件 / ⑤ 会话管理 / ⑦ 任务列表 | **后置（W92+）** | ③ 撞 feature-chat 余 38 + A 预设红区；⑤ 需 W3 持久化（0 实现）；⑦ `PlanUpdated` 全仓 0 生产者（UI 会是死代码） |
| 12 | 主页入口路由 | **沿用 `settings/sandbox`** | 不重构路由；页签高亮归设置属已知 UX 注记（W92 可调） |
| 13 | 「当前会话的沙箱」 | **按全局单一 workspace 实现** | 现役事实；per-session = W3 + 工具根改造，另立波次 |
| 14 | 审查 P1：`--selftest` 双键恒真式 / 缺册用例空转 / `scanned==0` 未实现 | **全收（真端到端 + cmd_scan 断言 + 故障分支）** | 审查实证；修后 M1/M1b/M3/M4 四变异全红 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| 端点标识 | 门禁只扫路径/PAT/serial；型号名靠人记得 | 行级双键白名单 + 词表 + 哨兵负控 + 故障态 | `--scope local` scanned=1514 / legacy_exempt=1354 / unregistered=0 rc=0；M1/M1b/M2/M3/M4 全红 |
| `LATE_START_RE` | `late_anchor:\s*path=`（变体静默跳过） | `^\s*>?\s*late_anchor\b` | `path =` / `PATH=` 变体 malformed=1；台账 11 行 0 误判 |
| 树状列表 | 逐层下钻（enter/up + 面包屑） | 树 + 懒加载 + 缓存 + cap + 缩进上限 + inline 错误 | 真机 29→31→33 项、三级缩进；`SandboxTreeTest` 12 条 |
| 系统分享 | 无出口（ACTION_VIEW 曾明确不引入） | ACTION_SEND + FileProvider（仅 workspace 子树） | 真机 chooser + `typ=text/markdown flg=含 GRANT_READ`；越界 Toast |
| 主页入口 | 顶栏 Settings | 顶栏沙箱入口；设置留底部 Tab | 真机顶栏「沙箱工作空间」、无 Settings |
| ①② 预览 | 现役已满足 | 追认（零代码） | `TEXT_EXTENSIONS` 22 项；真机 `W91-TREE-MD` 源码文本 |
| `@Test` | 966 | +12（树 10 + 常量/needsLoad 2） | **978**（`EXPECTED_TESTS` 同提交） |
| Python unittest | 42 | +17（端点 12 + 变体 3 + 缺册/空扫 2） | **59** |

**零新增挂账号、状态列零动、零 `W91-` 行、零新增 G 编号 / CI job、`TOTAL_LINE_CAP 42500` 不动。**

## 四、「未美化判据」如实登记

1. **停止三证未行使**：本波 4 个 run 在 3.7s / 10.1s / 36.2s / 36.2s 内结算，未构造停止窗口；不冒充通过。
2. **端点 3 回声非逐字**：两次严格回问题面分别回显整句与 `This is the final answer` —— 模型侧指令遵循问题，非 app 缺陷；不写成「回声通过」（端点 2/1 的严格逐字已覆盖）。
3. **分享「接收方读回字节」未行使**：ColorOS 文件管理器保存流两次尝试未落盘（第三方 UI 时序，非本应用失败）；chooser + SEND intent（MIME/授权位）已取得机器证据，字节一致性留待后续波次。
4. **VM 层行为无独立判据**：`delete` 后父层刷新 / `forgetSubtree` / 折叠不重读盘 / `fileFor` 路径语义 = 代码审读结论，不是「已验证」。
5. **MCP 未测**：用户指令本波不测 ⇒ ⛔vacuous；仅理论推演（`usesCleartextTraffic=false` 未解、0 server）。
6. **4B / 端点 4 未测**：历史判定（模型侧智商 / 不可用），恢复条件 = 用户显式要求。
7. **1M 满窗真压（R4）**：永久边界，档位闸 + RoundHeadGate 双阻断未解除。
8. **首编不作锚**：开发席增量构建 69,162,784 B（`2041e78c…`）与删包重建差 569,782 B，DET 锚取 clean 重建 `39b9121b…` / 68,593,002 B；装机前改装 clean 包并拉回同 sha。
9. **`--rebuild-book` 是制度边界**：一键豁免旁路，靠人工审 diff + 提交说明拦截（已在脚本注释登记）。
10. **`.workbuddy/` 已 ignore**（审查 P2-9）；提交用显式路径，不用 `git add -A`。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 65→**66**，零 `W91-` 行。
- `check-row-annotations 91`：OK（W91 段提及 7 个 ID，行内均含 W91 注记）。
- `verify-manifests`：全仓 **33 份 / 496 行 / ok=495 / bad=0 / selfref=1 / rc=0**；W91 MANIFEST 11/11 OK。
- `check-anchors`：**48/40/40/0/8**（`evidence/raw/w91/check_anchors_w91.txt`）。
- `--verify-all`：**15/15 ok rc=0**（W91 新增 4 行：绿纸 / det / probe / check-anchors）。
- Python unittest **42→59**（不计入 Kotlin 978）；Kotlin `@Test` 966→**978**；全仓 main 40295→**40653/42500**（feature-tools 971→1317、feature-chat 3474→3482、app 1141→1145）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 三路全 0 + 端点标识 rc=0（g0_secret_gate_w91.txt） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40653/42500、G20 154、G12 183/200 |
| 1b arch-guard selftest | **32/32 PASS**（419s，后台跑） |
| 2 fulltest | **978/0/0/0**（16 模块有结果，2 无测试源集告警保留） |
| 3 DET | 两次删包重建同 sha `39b9121b…` / 68,593,002 B；装机包拉回同值（det_w91.txt） |
| 4 verify-manifests | 33 份 / 496 行 / ok=495 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法 + 锁屏 KEYCODE_MENU 解锁；设备型号属隐私边界不复述）：端点 2 严格逐字 `W91-PROBE-ALPHA`（1.8k/246）；端点 1 严格逐字 `W91-PROBE-BRAVO`（1.8k/343）；端点 3 工具链（file_write 审批 → file_read 28ms → `W91-TOOL-BOLT`，设备侧 13 B 实读，1.5k/6、缓存 98.5%）；端点 3 回声两次非逐字如实登记；UI 树 29→31→33 项懒加载 + 三级缩进 + 预览 `W91-TREE-MD` + 分享面板（SEND `typ=text/markdown flg=含 GRANT_READ`）+ 顶栏无 Settings 有沙箱入口；journal **122/122 / 0 孤儿**；deviceLogTail 三类判据经 pre_send_gate PASS；停止三证未行使；MCP ⛔vacuous；1M R4；4B / 端点 4 未测；截图未回灌；整段 logcat / 凭据 / 未打码账号字段 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`ba5e573..2bed94f`（批A 代码+证据+文档单提交；批B 收尾纯 `.md` 随后）。PAT 只 URL inline 一次性、不落盘、不新增 remote；push 后回干净 URL。

**本波 CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：推送 `ba5e573..2bed94f`（批A）。**代码面交付锚 = `2bed94f` 的 Build `47410555085` success**（五 job 全 success，含 EXPECTED_TESTS 978 对账、`--verify-all` 与 `verify-manifests`）；Secret 面 `2bed94f` 的 Secret scan `47410554851` success。四字段：`47410555085` Build / completed / success / push / `2bed94f95149…`；`47410554851` Secret scan / completed / success / push / 同 head。本波推送**一次双绿，零判红**。

**历史 run 补登记（W29：只声明存在、不累计、不宣称 tip；本波用 API run 列表做 `--check-runs` 输入，机器比对人肉多抓到 2 条）**：

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47124511441` | Secret scan | completed / success / push | `e63cd0b…` | W85 批C（CI 回填） | 补登记，不作锚 |
| `47149256871` | Secret scan | completed / success / push | `0442e2a…` | W86 批C（CI 回填） | 补登记，不作锚 |
| `47309606438` | Secret scan | completed / success / push | `8c61834…` | W88 tip（批D2） | 补登记，不作锚 |
| `47340484792` | Secret scan | completed / success / push | `d5b7914…` | W89 tip（批C） | 补登记，不作锚 |
| `47363286071` | Secret scan | completed / success / push | `ba5e573…` | W90 tip（批C） | 补登记，不作锚 |
| `47411346794` | Secret scan | completed / success / push | `08c868b…` | W91 批B（纯 `.md` 收尾） | 只声明存在、不作锚（W29） |

`--check-runs`（输入 = 推送后 API 最新 30 条 run id，见 `_scratch` 实跑记录）：**run_ids=30 unregistered=0 rc=0**；批C（本条声明提交）自身的 Secret run 按 W29 由下一波 §七 补登记（机器判据 `--check-runs` 会在下一波把它列为未登记项）（本波两条 + 上表五条 + 更早各波登记齐）。`evidence/raw/w91/ci_runs_w91.txt` 为**推送前** API 快照（30 条，冻结件，不回改）。

## 八、收尾契约（一次性终止，W91 版）

- ① `check-row-annotations 91` rc=0；② 状态列 awk 216/53/153/10、段 66、零 `W91-` 行；③ 脱敏 tracked + untracked 复扫 rc=0（门禁三路 + 端点标识）；④ `verify-manifests` rc=0 且 W91 绿纸入仓；⑤ 变更报告按「本波区间 + 提交批次」表述（无独立件）。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29）：不累计、不宣称 tip。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：`rows==ok+bad+selfref`、`checked==ok+mismatches`、`ok+bad==rows` 均机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：966→978（+12）。
- ⑬ 后到件四元组由脚本生成：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` / `--verify-all` / `--check-runs <file>`。

**W91 绿纸锚点（当场登记）**：`evidence/raw/w91/verify_manifests_w91_final.txt` git blob `3e942e0e59123e8c1121a45c9648cc672a49e06f`、内容 sha256 `40a571e616d6893f656e2ea7881b51ddc263f33b4595ab074068edf20c15a9c9` / **3331 B（LF blob 口径）/ 40 行（全量逐件，非摘要）**；summary `manifests=33 rows=496 ok=495 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = ba5e573…`（生成时 HEAD，非交付锚）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）
- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解、0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。

### ⓑ 已结案（裁决层关闭，不动状态列）
- **①② 应用内 md/HTML 源码预览**：用户字面「源码文本预览、不渲染；入口对所有 20+ 扩展名开放」= 追认现役（`TEXT_EXTENSIONS` 22 项 + `readPreviewHead` 8000 字符 + `Text()`），零 `.kt`；从探路清单删除。

### ⓒ 条件触发钩子 + 跨波登记债（带截止波）
- `--sync` 机械写三处｜截止 W94｜到点预设：文档模板仍不稳定 ⇒ 永久降级为「单源引用 + 三处实测对账」并销案。
- `sensitive_scan` 双实现统一（bash/py 异构）｜截止 W94｜预设：只做「两实现对同一探针同值」交叉用例。
- G6 三条禁边 selftest case｜截止 W94｜预设：加 case 时同步删一条同型旧 case（需用户确认净覆盖取舍）。
- G7 结构变异｜截止 W94｜预设：随 arch-guard 下次必改同批；加一删一净 0。
- G24 新守卫 / G20 反向对账｜触发信号 = 守卫脚本因其他原因必改｜到点预设：加一删一净 0。

### ⓓ 待字面（必须带截止波 + 到点预设）
- **W22-03** journal / FreezeClock 二选一：截止 = 用户给字面为止；预设 = 维持顺延（第 18 波）。
- **W5-02 / W9-08**：W91 到点预设已执行（行内注记、状态列零动）；销账权在用户。
- **W22-05·W23-05 合并 / W22-02·W23-02 注销**：截止 = 用户给字面为止；预设 = 维持现状。
- **沙箱 per-session 归属**：截止 = 用户给字面为止；预设 = 全局单一 workspace（现役）。
- **⑤ 会话管理（W3 前置）**：截止 = 用户给字面为止；预设 = W96+ 单列。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w91-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W91 段；④ `evidence/raw/w91/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + check-anchors + det + device_probe + journal tail + device log tail + mutation + ci_runs）；⑤ `scripts/check_endpoint_names.py` + `scripts/fixtures/w91-endpoint-name-legacy-lines.txt` + `scripts/tests/test_check_endpoint_names.py` + `register_late_anchor.py` / 测试 diff；⑥ `scripts/w46-local-secret-gate.sh` / `secret-scan.yml` / `build.yml` diff；⑦ `docs/w91-dispatch.md` 派单卡（裁决留痕）；⑧ 功能面 Kotlin diff（`feature-tools` / `feature-chat` / `app`）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；停止三证未行使如实登记；W5-02/W9-08 到点预设执行、销账权在用户；首编不作锚；端点 3 回声非逐字属模型侧行为。
