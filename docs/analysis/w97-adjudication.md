# W97 深度分析与裁决（主理人 · 祁研深）

> 基线 `main 5fffeb7`（W96 批B tip）。本件 = 两份外审报告 + 总裁 me.txt 五条裁决的**回现役源码复核 + 分歧裁决 + W97 方向**。
> 证据优先 / 证伪优先 / 时点差证伪；判定四态 ✅/⚠️/⛔/⛔vacuous。本件在 `docs/analysis/`（不受 G20 段位约束）。
> 真机现状取自 2026-12-06 设备侧日志（deviceLogTail，已脱敏，不回灌整段 logcat / 凭据 / 账号字段）。

---

## 一、真机现状（W97 开工前基线，取自设备侧落盘日志）

设备（Android 13；设备型号与序列号属隐私边界不复述），现役包 `com.rickeal.liquidharness.debug`。用户已手动塞满上下文（`files/harness/workspace/big60k.txt` 60KB + ch40–42 `.md`）并写入文件。

| 观测 | 实算 | 判据 |
|---|---|---|
| 前缀指纹 | `prefix fp=c5dce884 changed=none`（全日志稳定） | ✅ 前缀逐字节稳定 = 缓存前提成立 |
| 累计命中 | `cached=…(cumulative)` 递增（0→73712→…→325200） | ✅ 隐式缓存确实在命中 |
| usage 缺失 | 多条 `cached=n/a-usage` + `WARN provider reported no usage` | ⚠️ 部分请求 provider 不回 usage ⇒ 缓存计量缺口（判定②来源） |
| 自动压缩 | `context compressed: N→M messages chars≈73k–76k char_budget=133007` | ✅ 反复行使，字符维未越 50227 触发线（32K 档） |
| L2 摘要 | `WARN layered compress: mode=L1_FALLBACK reason=empty-output`（00:39:09） | ⚠️ L2 摘要返回空 ⇒ 回落 L1（本波改善靶点） |
| 手动压缩 | `manual_compress=noop reason=nothing to drop` ×6 | ✅ 正确处置（无可丢） |
| W9-08 自愈 | `overflow_forced_compress`/`overflow_shrink_inplace` **0 命中** | ⛔ 未触发 ≠ 通过（R4 永久边界） |

**结论**：前缀缓存机制本身工作正常（`changed=none` + `cached` 递增）；痛点是 **L2 摘要请求恒为冷请求**（`summary-request` 独立 system、`tools=empty`），在 `empty-output` 时白白浪费一次调用且回落 L1。这正是 me.txt 裁2 要改的「L2 摘要请求缓存复用」靶点。

---

## 二、两份外审报告的分歧裁决（回现役源码逐条核实）

### 2.1 《呈主理人 · W96 深度审查》三条 P1

| # | 报告主张 | 回源核实 | 裁决 |
|---|---|---|---|
| P1-1 | carrier 硬化判据在终态走 `NO_IDS` 空分支、一步没跑；交接把 W95 时点值写成当波结论 | `check-row-annotations.sh` 第 61–64 行确有 `if [ -z "$ids" ]; then … exit 0` 前置空分支，白名单/载体/反向断言全在其后 ⇒ **属实** | ✅ 采纳。W97 第 0 车：`--latest` 增「白名单两 ID 常驻校验」与段内 ID 解耦 |
| P1-2 | `g6_python_unittest_w96.txt:3` 回灌本机绝对路径 + 用户名，与硬边界自相矛盾 | 证据件确含本机用户目录绝对路径形态；3b-ext 不认该形态 ⇒ CI 未判红但硬边界矛盾**属实** | ✅ 采纳。W97：g6 生成脱敏 + 契约⑦扩「证据件内容也过 3b-ext 形态自扫」 |
| P1-3 | 批B tip run `47541943995` 未登记，W97 首跑 `--check-runs` 必红 | 只查 BASE_SHA 口径下，W97 首跑 BASE=批B tip ⇒ 差集必抓 ⇒ **属实** | ✅ 采纳。W97 第一件事补表内行 |

### 2.2 《W93–W96 四波深度审查》关键观察

| # | 主张 | 裁决 |
|---|---|---|
| 新模块余量 | core-agent-loop 2917/3100（余 ~184）、core-chat-state 1379/1500（余 121） | ✅ 与 `arch-guard` 实算一致；本波 .kt 增量须报预算 |
| 契约⑯ 双自摔 | 制度化条款立约当波最易自摔 | ✅ 采纳为收尾 checklist 机械首项（三处 prose 数字） |
| 可见性放宽 5 处 | W95 拆模块 internal→public 无 G 守卫 | ⚠️ 登记采纳、不加 G（M3 冻结净 0）；下一轮结构专波再议 |
| changed-files 六波未落 | scripts/ 与 .github/ 门禁零引用 | ⓒ 触发式；W97 不落（路线转 ⓓ，见裁3） |
| selfref=1（w73） | 历史存量无害 | ✅ 收尾一行补齐 |

### 2.3 分歧总裁决

两份报告**无实质冲突**（一份是 W96 时点审查、一份是四波纵向），且均**不指控违规或造假**。三条 P1 全在「作用域 / 时点 / 硬边界」层，零功能问题。裁决：**采纳全部三条 P1 进 W97 第 0 车**（与裁3「路线不整包授权」不冲突——第 0 车是收尾对账，非功能路线）。

---

## 三、me.txt 五条裁决 → W97 落地映射

| 裁 | 字面 | 落地 | 本波状态 |
|---|---|---|---|
| 裁1 | 诊断采纳为「动第一行 .kt 前的事实基线」；不改状态列/现役文件 | 作为本波事实基线（§一） | ✅ 已守（本波状态列零动） |
| 裁2 | 四判定可选开关；全过复用/任一失败回落冷请求+ASCII reason；落点限 `ContextBudget.prepare()` L2 摘要请求；会话级恒冷（D1）；不复制 system/tools 快照 | `EngineBackedSummarizer` 四判定门 + `summary cache=reuse/cold reason=<ascii>`；`ContextBudget` 侧 ①②④ | ✅ 已落（默认 fail-closed，判定①=端点字段） |
| 裁3 | 路线不整包授权（§五 0/1/2 车 + 8 必红转 ⓓ）；§九 7 项采纳；SYSTEM→USER 边界声明 W99 再定；手动 B+ 受 `compressContext` 约束；判定①=显式配置/新字段默认 false + 端点管理可开；D12 重启持久化本波落笔；host progress 状态块 W99；「从上一份 summary 接续」两处同改 + 重定义 undo；落笔波号按 §九第7条 | 判定①字段已落（`supportsImplicitPrefixCache=false`）；其余 W99/后续 | ⚠️ 部分（见 §五） |
| 裁4 | 先修清单统一成表（D3/D4/D8/D6 + D4 优先级）；core-context 拆包=第 0 车不可选前置、先拆后改；W16-03 维持 OPEN；LINE_CAPS/TOTAL 42500 不动 | core-context 拆包列为**下一波前置**（本波不动结构，避免未拆先改破坏守卫） | ⓓ 部分（见 §五） |
| 裁5 | 两处载体=台账段+派单卡；零 W数字-数字；不写 row-annotation-exempt；216/53/153/10 零动；71 段；@Test 998；M4 core-agent-loop 实跑 2917/3100；发版 W99 改 UI 后 W100 | 本波收尾按此 | ✅ 待收尾执行 |

**取用纪律（me.txt 末段，已纳入实现）**：
- 「阈值上限留 10% 给摘要调用本身」——D4 量纲欠扣（`SUMMARY_TOKENS_RESERVE=64` vs `EngineBackedSummarizer.kt:104` 的 512）→ W97 记为 D4 候选。
- 「tool_call / result 成对、不拆开」——`LayeredContextCompressor` 复用 L1 切点已保证，本波不动。
- `compression_prompt` 外提为常量/资源，便于六段改造与可选 `/compact [focus]` 注入；段头 ASCII（G16）、必需段检查（`StructuredSummary.kt:227-230`）、Rejected 回落全保留；**只影响摘要请求、不进主请求 wire、不碰前缀缓存** → 已落 `buildInstruction(focus)`。

---

## 四、本波已落代码（默认 fail-closed，零行为变更）

| 文件 | 改动 | 默认态 |
|---|---|---|
| `core-model/RemoteEndpoint.kt` | 新增 `supportsImplicitPrefixCache: Boolean = false`（判定①显式配置，fail-closed） | false ⇒ 恒冷 |
| `core-agent-loop/EngineBackedSummarizer.kt` | 新增 `supportsImplicitPrefixCache` 构造参；`summary cache=reuse/cold reason=<ascii>` 账；`buildInstruction(focus)` 外提提示词（`/compact [focus]` 钩子） | false ⇒ `cold reason=flag_off` |
| `core-agent-loop/ContextBudget.kt` | `summarizerFactory` 增 `reusePrefix` 参；`activeCompressor` 计算 ①②④（端点字段 && usageEverObserved） | false ⇒ 冷 |
| 测试（3 文件） | `EngineBackedSummarizerTest` 扩断言（reuse/cold 双分支）、`ContextBudgetTest` 修 lambda 签名 | **@Test 998 守恒** |

**安全性**：默认 `false` ⇒ 四判定①不过 ⇒ 恒走现役冷请求 ⇒ **行为与 W96 逐字节一致**；仅多一行 `summary cache=cold reason=flag_off` 账。用户 enable 后才激活复用路径。

---

## 五、未落 / 待字面（如实登记，不代裁）

1. **四判定 ②③④ 精确枚举**：me.txt 只点名①（provider 隐式前缀缓存→端点字段）；②③④ 的精确判据在诊断报告 §2「命中率」/§五，本对话不可见 ⇒ 本波仅落①，②③④ 以「usage 已观测 / 被丢段非空 / 非 force」近似，**精确枚举待诊断原文**。
2. **「复用前缀」wire 语义**：因裁2「不复制 system/tools 快照」⇒ 复用/冷请求在 wire 上同构（隐式缓存 provider 侧自动），差异仅账 + 意图位；真实命中收益 provider 相关。若诊断 §2 定义不同 wire 形态，需按原文调整。
3. **core-context 拆包（裁4 前置）**：拆包 = 6 处必改面（MODULES/LINE_CAPS/MAIN_PATHS/CJK/FORBIDDEN_EDGES/selftest + settings + G9），属独立结构波；本波**不动结构**（避免未拆先改破坏守卫链），列为下一波第 0 车不可选前置。
4. **端点管理 UI 开关（裁3「端点管理处可开」）**：本波只落字段 + 消费点（非死字段）；UI 开关落 feature-settings（触 3500 上限，须先核预算）⇒ 随 D12/后续。
5. **D12 重启持久化 / host progress 状态块 / 「从上一份 summary 接续」+ undo 重定义 / SYSTEM→USER 边界（W99）**：均按 me.txt 落 W99 或后续，本波不启。
6. **发版**：W99 改 UI 后 W100 发版；本波不触发 `release.yml`。

---

## 六、W97 执行顺序（本波剩余）

1. ✅ 真机日志读取（§一）
2. ✅ 深度分析裁决（本件）
3. ✅ 缓存复用默认-off 机制 + 配置字段 + 提示词外提（§四）
4. ⏳ 本地闸门链：arch-guard → fulltest 998 → selftest 37/37
5. ⏳ W97 真机 adb 调试：复用 big60k.txt 塞上下文，验证 `summary cache=cold`（默认）与压缩行为
6. ⏳ 第 0 车收尾：补 `47541943995` 表内行、`--latest` 常驻校验、g6 脱敏、check-anchors 终态重跑、P2 五项
7. ⏳ 推仓 + CI 四字段 + 收尾契约 + 外审制品清单

> **一句话**：W96 三条 P1 全采纳进第 0 车；裁2 缓存复用机制已落但默认 fail-closed（零行为变更）；core-context 拆包与 UI/接线按裁3/裁4 留待后续波，本波不越界改结构。