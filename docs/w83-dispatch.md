# W83 派单卡 — 锚点校验器 head 覆盖 / 门禁两处收口 / 清单反斜杠可观测 / 拆分参数订正

> 基线 `main 1d7d8f7`（W82 收尾 tip）。现役仓 `harness-v2`。本卡由主理人执笔（方案席 spawn 后 `JSON error: expected ',' or '}' after property value in JSON at position 7726` 失败、零落盘，按「失败 ⇒ 主理人接手、不重试 spawn」处置；审查席基线报告已落盘并四件全部独立实测复现）。
> 三份外审：R1《W82 深度审查与挂账分析及 W83 修补建议》、R2《呈主理人_W82 深度审查·挂账分析·W83 路线修补建议》、R3《W82 增量审查（README 线）》；合订本《W64–W82 十九波深度审查与挂账分析及 W83 路线建议》。
> **裁决前置方法论**（W81 固化）：驳回外审命题前必须逐字引原命题并给现役树必失败复现配方或标注时点差。

---

## 一、用户裁决与输入（逐字登记，不推断）

| 项 | 用户逐字 | 本波落实 |
|---|---|---|
| 节奏 U5 | 「依旧不要『判据升级→全空转→重新取证』零改动循环」 | 每件改动指到行为/证据变化（head 0→13、rc 0→2、报红打文件名、backslash 计数 31），本波零纯判据重跑 |
| 端点 U3 | 「API 免费多模型节点多个模型供测试（all 40rpm free endpoint），密钥留真机」（**脱敏转述**：用户原话含 provider 名，按制品硬边界不重现字面；语义与参数逐字保留） | 真机三模型行使（A/B/C），密钥留设备不回灌 |
| MCP U4 | 「MCP 暂不测试，仅作理论推演」 | ⛔vacuous 维持，不新增端到端判据 |
| 流程 | 「先本地 UI+adb 调试→真机→推仓 CI」 | 本地闸门链 → 真机 → 推仓 → CI 四字段 |
| 交接 U6 | 「handoff 不把推断写成事实」 | 交接逐条标「实测/外审值/推断」 |
| 制品 | 「交外部审查的制品清单不含会话历史/凭据/端点标识/建议下一链做什么」 | 交接 §十 硬边界 |

**未给值、本波悬置（不代裁）**：`core-kernel` 余 1 二选一；`core-design` 模块级拆分（本波只订正参数）；发现 A 方向；两版《我的裁决》定版；`core-overlay` 零测试源集表态。

---

## 二、外审分歧逐条裁决（11 条）

| # | 原命题（逐字摘要） | 实测复核 | 裁决 | 验收判据 |
|---|---|---|---|---|
| A-1 / P1-1 | R1/R3：「`liquid/` 886 行（W82 卡 §3.4），拆出量 1128，新模块 `600\|1400`」 | **W82 卡错，外审成立**。三法同值：`find\|sort\|xargs cat\|wc -l`=4079、`git ls-files\|xargs wc -l`=4079、逐文件 `awk`=4079；33 文件。`motion/` 242 行 ⇒ 合计 **4321 行**；拆后 **8279/12600（余 4321）** | **改方向=是（订文档不动代码）**。§3.4 三数字改 4079/4321/8279、新模块上限 `600\|4400`；`app` import 边 2 文件。**本波不拆**（用户未给值） | `docs/w82-dispatch.md` §3.4 数字 == 实测；本卡 §三.4 同 |
| A-2 / P1-2 | R2：「`check-anchors.py` head 正则零覆盖，selftest 绕过 scan_docs」 | **成立**。审查席 `WINDOW_TOTAL=26 / HEAD_RE_HITS=0`；主理人复算含 head 窗口 20 / 命中 0。形态：`` `head = sha` `` 14 / 裸 10 / `` head = `sha` `` 0 | **改方向=是（已修 c06463b）**。`HEAD_RE` 反引号可选 + 补 selftest 走 `HEAD_RE` 态 | head 非空 **0→13**；26 条 0 误差；反向必红 mismatches=1 |
| A-3 / P2-3 | R1：「`GATE_SELFTEST_INTERNAL=1` 仍静默旁路」 | **成立**。审查席态 3b：树内真路径泄漏 + `INTERNAL=1 PATHS=docs` ⇒ OK/rc=0/零提示 | **改方向=是（已修）**。`INTERNAL=1`+`PATHS` 空 ⇒ rc=2；非空 ⇒ 打 `GATE_SCOPE_INTERNAL` | 带探针 + `INTERNAL=1 PATHS=docs` ⇒ 输出含 `GATE_SCOPE_INTERNAL`；`INTERNAL=1` 空 ⇒ rc=2 |
| A-4 / P3-6 | R1：「tracked 命中无 RED 行 + 汇总行粘连」 | **成立**。`:404` 丢明细、`:447` 拼 `ROUTE2_HITS=0` 整句 | **改方向=是（已修）**。保留 `r1_out` 回放 + `sed` 取纯数字 | 副本树 tracked 探针 rc=1 且打出文件名；`route2(untracked)=0` 可解析 |
| A-5 / P3-5 | R1/R3：「`MANIFEST_w82` 18 处反斜杠」 | **⚠️ 部分**。18 处 ✅；「影响 rc」⛔（`:88` 已归一）；**W79 也 13 处** ⇒ 惯犯 | **改方向=是（可观测化）**。逐件 `backslash=N` + summary 合计；生成器固化 | w82=18 / w79=13 / 合计 31，rc=0；`gen-manifest.py` 产 0 反斜杠 |
| A-6 / P2-1 | R1：「变更报告 `1b64169..HEAD` 漏 W82 证据批」 | **成立**。主理人 `1720a7e..1d7d8f7`=35 文件（原 37 含 W81 24 件） | **改方向=是（重出）**。W83 报告 `1720a7e..c06463b` | 报告 35 文件 == `git diff --stat` |
| A-7 / P3-1 | R2：「`g4` 双 head（`1d4c1aa` 抬头 / `c3bcb76` 原始）」 | **成立**。`:3` head=`1d4c1aa` 16:34:43Z；`:5` 原始 `c3bcb76` 15:54:01Z；代码批 16:02:29Z ⇒ 跑在第 0 车 + dirty | **改方向=是（文档注记，字节不动）**。验收物补 g4 双 head 说明 | 验收物 §五含 g4 身份句 |
| A-8 / P3-3 | R2：「`check_anchors_w82` 23 条覆盖超前」 | **成立**。该件 head=`1d4c1aa` 16:35:30Z 早于证据批/验收物；现跑 26 条 | **改方向=是（收尾批后重跑）**。收尾契约加硬一步 | W83 `check_anchors` 26 条入证据 |
| A-9 | 合订本：「`retryMillis` 零消费十一波，建议收编」 | **⚠️ 部分**。`SseEventParser.kt:15/200/205` 定义解析回填，main 零消费 ✅；「与 W80 只差一步」⛔（W80 走 HTTP 头 `Retry-After`，`HttpTransport.kt:56`→`RemoteLlmEngine.kt:167`，两条通道） | **改方向=否（本波不做）**。功能新增需真机 429+`retry:` 帧可复现；登记 W83 段观察 | 不新开号；W83 段观察句 |
| A-10 | 合订本：「显式 LENGTH 端到端老缺口」 | **成立未行使**。`RemoteLlmEngineStreamFailureTest.kt:106` 有 E3 脏断；正常边界值未覆盖 | **改方向=否（本波不做）**。测试面补强，不影响本波四件 | W83 段观察句 |
| A-11 | 合订本：「账本体检波 153 OPEN 三分类」 | **方向成立但成本不匹配本波** | **改方向=否（不代裁，M1 方向变更）** | 需用户字面 |

**裁决分布**：改方向=是 6（A-1..A-6/A-8）/ 否 3（A-9/A-10/A-11）/ 部分 1（A-5）。

---

## 三、执行路线

### 3.1 波次结构（三提交，交付判据锚代码批）

| 批 | 提交 | 内容 | CI 预期 |
|---|---|---|---|
| 1 | `c06463b` | 脚本三修（check-anchors / verify-manifests / w46-gate） | Build + Secret 双跑（交付锚） |
| 2 | `d350bf4` | `evidence/raw/w83/` 12 件 + `gen-manifest.py` | Secret 跑；Build 跑（证据入 `evidence/raw/*`） |
| 3 | 收尾批 | 验收物 + 交接 + 台账 W83 段 + 绿纸 + 制品清单 | Secret 跑；Build 跳过（含证据件，按 W29 只声明） |

### 3.2 顺序与依赖

1. 脚本三修先落（锚点校验器是后续所有锚点地基）。
2. 证据批：绿纸按「先提交证据批（含 MANIFEST）→ 生成绿纸 → 登记内容 sha256 → 收尾批后再算 blob id」。
3. 收尾批：台账 W83 段（零 `W83-` 行 + W16-03 注记）→ `check-row-annotations 83` rc=0 → 三处数字相等 → 制品清单。

### 3.3 必红/自证判据清单

| 改动 | 判据 | 期望 |
|---|---|---|
| head 覆盖 | `python -c scan_docs` 统计 head 非空 | 13（非 0） |
| head 反向必红 | 临时改一位 head | mismatches=1 + head 不符 |
| INTERNAL 响亮 | `INTERNAL=1 PATHS=docs` + 探针 | 输出含 `GATE_SCOPE_INTERNAL` |
| INTERNAL 空 | `INTERNAL=1`（无 PATHS） | rc=2 + SELF_FAULT |
| 汇总行 | `route2(untracked)=N` | 纯整数可解析 |
| tracked 回放 | 副本树 tracked 探针 | rc=1 + 打文件名 |
| 反斜杠 | `verify-manifests` summary | backslash=31 rc=0 |
| 门禁 selftest | `--selftest` | GREEN SELFTEST_FAILS=0 |
| 回归 | arch-guard / fulltest / check-anchors | PASS / 958 / 26 条 0 误差 |

### 3.4 留给后续波的设计参数（本波不执行）

**core-design 模块级拆分（W84 候选，参数已订正）**：
- 拆出量：`liquid/` 33 文件 **4079 行** + `motion/` 3 文件 242 行 = **36 文件 4321 行**；拆后 core-design **8279/12600（余 4321）**；只拆 liquid = 4079 行、8521/12600。
- 新模块名建议 `:core-design-liquid`（禁 `feature-*`）；`LINE_CAPS` 新模块 **`600|4400`**（非 1400）。
- 6 处必改面：`MODULES`（16→17）、`LINE_CAPS`、`MAIN_PATHS`、`CJK_SCAN_PATHS`、`FORBIDDEN_EDGES`（其余模块各加一条 + 自身一条）、selftest `preflight()`；另加 `settings.gradle.kts` include + `01-architecture.md` 两张表。
- 直接 import 边：`app` **2 文件**（AppNavHost / AppScaffold）、`feature-chat` 1、`core-overlay` 1。
- 代价：新增 Gradle 模块独立验证周期（`assembleDebug` + `fulltest` + `arch-guard-selftest` 全链）。

**core-kernel 二选一（需用户字面）**：449/450；`AgentLogStore` 被 **31 文件**引用；选项① `:core-log` ② 上限 450→500（须显式覆盖）。

---

## 四、风险与历史坑

1. **blob id 漂移**（W79 三次重登）：绿纸含 `head` 行 ⇒ 顺序必须「证据批提交 → 生成绿纸 → 登记内容 sha256 → 收尾批后 → 再算 blob id」。
2. **段级点名 N 个 ID ⇒ 行内 N 个注记**（W78/W79）：新段落笔后立即 `check-row-annotations.sh 83` 求 rc=0。
3. **判据自证空转**（本波 A-2 即实例）：`--selftest` 全绿 ≠ 生产路径被调用；修 `HEAD_RE` 必须同时补走 `scan_docs` 的态。
4. **静默旁路属安全缺陷**（W47 / 本波 A-3）：修法要让「扫描面被收窄」在输出里不可忽略。
5. **行数口径四要素**（W76/W82）：目录集 / 文件匹配 / 求和方式（禁 `xargs wc -l|tail -1`）/ 尾行口径（`awk END{print NR}`）。