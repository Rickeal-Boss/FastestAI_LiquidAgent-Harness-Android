# W122 验收物 — 功能波首波（W9-03 缓存主线 / W11-03 + 发现 A + W121 外审收口）

> 与派单卡 §〇 / 交接 §五 / 台账 W122 段同数字。**BASE = `e9de14188891dcb57cacb613a651cc907987ebeb`**。
> 判据为四态：`✅ 通过` / `⚠️ 部分` / `⛔ 不适用` / `⛔ vacuous`（未被行使）。「未触发」≠「已验证通过」。

## 一、功能验收（本波主体）

| # | 项 | 用户/台账字面 | 实际 | 判定 |
|---|---|---|---|---|
| 1 | W9-03 会话级压缩不改写已缓存前缀（真机 M9：尾置 SYSTEM 摘要被端点接受） | 台账 W9-03「真机 M9 未验收」 | 导入 60 条（50087 B）→ 32K 档压缩 → 发送 17 字符消息：run_started/run_settled 成对（activeMs=10505、tools=2、cancelled=false），无 400 / 无 run failed；`prompt=8835`（压缩后体积） | ✅ |
| 2 | W9-03 缓存命中实证（partial 语义） | 「头锚段仍命中」须可观测 | 同窗 prefix 账：`cached=4336(cumulative)`；UI 用量条「6.7k in / 155 out (4336 cached, 64.5%)」⇒ 头锚段前缀缓存仍命中 | ✅ |
| 3 | W11-03 `cache_invalidated` 二值过度声明订正 | 台账 W11-03「需改成 partial / head_anchor_preserved + 断点位置归因」 | 三处写点统一 `cache_invalidated=partial head_anchor_preserved=true cut_after=4`；`PROBE_FORMS` 与 `DiagnosticLogSinkTest` 同步；压缩确认框文案同步订正 | ✅ |
| 4 | 发现 A：`enable_thinking` 不再无条件 true | W17/W19 外审潜伏面；W121 转功能波首候选 | 两个 bool 形态按 `effectiveThinkingMode` 下发：`OFF ⇒ false`、`ON/HIDE_ONLY ⇒ true`、能力位 false 保旧字节；`canHardOff` 补两形态（降级信号不再谎报） | ✅（JVM 承重） |
| 5 | 发现 A 真机面 | — | 设备侧端点全 `reasoningStyle=NONE` ⇒ 该分支不可达；不注入配置制造可达性 | ⛔ vacuous（如实） |
| 6 | 真机缺陷：成功压缩后错误条残留 | 本波实摔 | `compressContext` 成功路径清 `errorMessage`；真机两段式复现（128K 失败 → 32K 成功）后错误条消失 | ✅ |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W122 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | **43754/46000（余 2246）**；本波 +51（功能 17 / KDoc 34 / 空行 0）；LINE_CAPS 与 caps 锚未动 |
| 2 | tip run 递归死结 | W121 收尾批双 run `49030460066` / `49030460039` 本波首笔补登（公开 API 实取）；本波 tip 由 W123 首笔补 |
| 3 | 销账三件套 | 零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 未动、不 force-push |
| 5 | A5 分支隔离 | 未动 |
| 6 | g6 纸 head↔树 | ⑩ + 仓外真值源在功能波首次行使；CI 实取两行入 g0 纸 |
| 7 | 方向 2 占比 | 本波 17/51 = 33.3% ⚠️；累计 **78/251 = 31.1%** ⚠️ |
| 8 | UI 大改门禁 | ⛔（A–E 未核销；本波仅文案/错误条，非版式） |

## 三、闸门（机器输出）

| 闸 | 值 |
|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0（29 条，22 模块，caps 锚 294e1578） |
| fulltest | **1120/0/0/0**（= EXPECTED_TESTS '1120'） |
| selftest | **52/52 PASS**（1712s，独占） |
| 编译 / APK | BUILD SUCCESSFUL；APK **71268704** B；sha256 `8ffbbf8f…53b0` |
| w55 | rc=0（22 认领 / 14 样本 / 11 哨兵） |
| w46 + 端点名 | 三路 0（scanned=2044）；端点名 scanned=2026 unregistered=0 |
| verify-manifests | verify rows=815（rc=0） |
| number-reconcile | 8/40/0/0；`--selftest` 十形态 |
| Python 单测 | **203** 条（Ran 203 tests OK） |
| 真机 | 回归六项 ✅ + M9 ✅ + 错误条 ✅；发现 A ⛔vacuous |

## 四、外审收口（11 键）

P1 一件（g0 纸假 run id：锁件不回改 + 勘误入 W122 纸）；P2 两件（attest NOTE 死分支修复 + main 级
单测；仓外真值源 CI 实取留痕补登）；P3 八件（`--emit` 40hex 校验 / step summary 口径 / 绿纸形态 /
注入点边界登记 / `parse_selftest_summary` 边界 / ⑮ 纸面设计排除 / 真机错误条 / 压缩文案）。逐条见
派单卡 §三。

## 五、守恒与如实

- 零新增 G 编号 / CI job / 模块 / 挂账号；台账状态列零动；`MANIFEST_w105–w121` 锁件不回改。
- W121 g0 纸的假 run id 是锁件历史上的**已知 P1**，本波以勘误登记（不改字节），W122 起按描述性
  占位书写 —— 因此对 W121 纸重跑 `--check-runs` 仍 rc=1，属已登记历史事实，不是本波回归。
- 发现 A 设备面 ⛔vacuous；`enable_thinking=false` 的端点级实取留待设备出现该 style。
- ≥70% 累计口径的周期/截止波/补救仍待用户字面；本波不代裁。
