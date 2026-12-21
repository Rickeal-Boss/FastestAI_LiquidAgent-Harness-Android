# W115 派单卡 — 成批修补波（五份 W114 回执聚合 + B8 残余收口 + 判据堵口）

> 基线 `09212c5`（W114 收尾批 **真 tip** = 交付锚，Build `48762681051` + Secret `48762680781` 双 success）。
> **一批 = 一套证据链（`evidence/raw/w115/`）+ 一个台账段（W115 段，段 89 → 90）+ 一次外审（`index.md` 五段形态）**。
> 五份 W114 回执按 new.md 去重聚合 → E-POOL 11 键（原始 14 → 合并 11），S1≥2 ⇒ **全幅批**。
> 用户字面：MCP ⛔vacuous（明示不测）；真机老规矩（工作空间编译工具 + 有线 adb + deviceLogTail 脱敏、不截图、不回灌整段 logcat）；推仓老规矩 + 收尾契约验收物新方式。

## 〇、常驻八件表（权威面 = 本表 = 验收物 = 交接 = 台账 W115 段）

| # | 件 | 状态 | 本波 |
|---|---|---|---|
| 1 | 行数硬顶 46000 | 冻结（第 3 次也是最后一次扩容，不结转、触顶只拆不拓） | 43601 → 43614 / 46000（余 2386；本波 src/main 净 +13 —— KDoc/语义注释为主，见 §三） |
| 2 | tip run 递归死结 | 三选项终局待字面；执行口径维持（收尾批红登记即可、tip 义务不变） | W114 收尾批真 tip 双 run `48762681051`/`48762680781` 本波首笔补登；本波 tip 由 W116 首笔补 |
| 3 | 销账三件套 | 待字面（销账权用户） | 零销账，216/53/153/10 不变 |
| 4 | 隐私重写 | 待字面（W104 复扫三选项） | 本波零新增设备标识，w46 三路需复扫 |
| 5 | 分支隔离新语义 | ⚠️（A5 待字面） | 未动 |
| 6 | g6 纸 head↔树 | tree 行 W115 起**退役**（悬空不可解析，外审 EXT-A P2-3/EXT-B P2-4）；head + commit 两行为权威 | 本波纸不带 tree 行，index 两行制（代码树 / 最终证据树） |
| 7 | 方向 2 剩余口径 | 待字面（≥70% 累计核算周期/截止波/未达标补救） | 本波 **3/13 = 23%**（累计 35/119 = 29%），呈字面不代裁（W116 订正：原写「40% 本波」无来源，与 g9 机器纸冲突） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 未动 |

## §E-POOL —— 五份 W114 回执 → 去重聚合 → 水位 → 档位 → 裁决

**来源**（基线文档 = W114 `09212c5`）：EXT-A《W114-深度审查报告》（0 P0 / 0 P1 代码 / 3 P2 + 11 P3，独立 worktree + 5 变异复现）、EXT-B《呈主理人_W114深度审查-解冻成批功能波与W115路线修补建议》（1 P1 / 4 P2 + 3 P3）、EXT-C《W114深度审查_成批功能波_呈主理人》（3 P1 / 5 P2 + P3）、EXT-D《harness-w114-review》（忠实模型实跑，1 低优先发现）、EXT-E《W113-W114两波审查与挂账分析》（两波合审 + 5 建议）。

**解析层**（new.md）：按 `模块 × 失效模式 × 影响面` 去重，保留全部来源署名；同键结论冲突标 CONFLICT，主理席裁决。

**水位计数**（原始 14 键 → 去重后 11 键）：S1（P1）= **4 键**、S2（P2）= **5 键**、S3（P3）= **2 键**；来源 5/5。
**自动切档**：S1 ≥ 2 ⇒ **全幅执行批**——契约㉒ 真 tip 补登 + B8 残余收口 + 判据 M6/M7 堵口 + 口径统一 + 真机 B8 rotate 正控。

| 意见ID | 来源方ID | 指向证据 | 严重度 | 期望验证 | 反证条件 | 方向裁决 | 本批处置 |
|---|---|---|---|---|---|---|---|
| E-115-A-01 | EXT-A §六.1 + EXT-B 第0车1 + EXT-C §五P2-5 + EXT-E 第0车（4 源） | 收尾批 `09212c5` 双 run `48762681051`/`48762680781` 全树 0 命中；`--check-runs` 登记前 rc=1 | S1 | 首笔补登后 rc=0 | 首次 push verify 红时失效 | 是（首笔义务） | ✅ 批0：w105/w111 §五 +2 行；g0 正控 rc=0 / 负控 rc=1 |
| E-115-A-02 | EXT-A P2-1 + EXT-C P1-1（2 源） | `forSession` 带 `.also{active=sid}`；IO 线程旧 sid 回调把指针拨回旧会话 | S1 | 带 sid 取用不拨指针；工具页仍读当前会话 | 出现旧 sid 取用后 activeSandboxId 变旧值时失效 | 是（修 overclaim） | ✅ 批1a：去副作用 + 测试语义改 + 真机 rotate 正控 |
| E-115-A-03 | EXT-B P1 + EXT-C P2-3（2 源） | index「唯一入口」按 `commit=` 只取到主批树；真 tip `09212c5` 无绑定行 | S1 | index 固定「代码树 / 最终证据树」两行 | 外审按 index 取不到终态时失效 | 是 | ✅ 收尾契约：index ① 两行制 + 交付锚 = 09212c5 |
| E-115-A-04 | EXT-A P3-1 + EXT-B P2-2 + EXT-C P3 + EXT-E（4 源） | 功能占比 33/106=31% 与 32/106=30% 混写；≥70% 被「累计口径」放行 | S1 | 数字全树统一 30%；70% 口径呈字面 | 仍有裸 31% 或代裁 70% 时失效 | 数字统一是 / 70% 呈字面 | ✅ 批0 数字统一；ⓓ 第 7 件呈字面 |
| E-115-B-01 | EXT-C P1-3（M6 实跑） | 删 VAC-G1b + 抬头 52→51 ⇒ ①-⑥ 全绿 rc=0 | S2 | 控制 ⊆ 纸 + declared == CASES+控制 | 删控制仍绿时失效 | 是 | ✅ 批1b：⑦⑧ 双向断言 + 单测 |
| E-115-B-02 | EXT-B P3-2 + EXT-C P2-2（M7 实跑） | 新波无 g6 纸 → latest 回退旧波纸静默全绿 | S2 | 最大 wN 目录缺 g6 纸 ⇒ FAULT | 缺纸仍绿时失效 | 是 | ✅ 批1b：目录号对齐 + 单测 |
| E-115-B-03 | EXT-D §四 | `clear()` 只清 buffer 不重置 `lastStartedRunId` | S2 | clear 后同 runId 首条必记录 | clear 后首条被吞时失效 | 是（一行 + 一测） | ✅ 批1a：clear 重置 + clearResetsAdjacentDedup |
| E-115-B-04 | EXT-A P2-2 | backlog A1/E2 停 43495/46000（余 2505）≠ 终态 2399 | S2 | 演进句 43495→43601 | 仍写 2505 时失效 | 是 | ✅ 批0：演进句订正 |
| E-115-B-05 | EXT-A P3-10 + EXT-C P2-1（2 源） | D3 无生产消费者、D4 无 run 终点对账，验收物写 ✅ | S2 | 降级「骨架已落，消费者另批」 | 仍写成能力面已行使时失效 | 是 | ✅ 批0：验收物降级注记 |
| E-115-C-01 | EXT-A P2-3 + EXT-B P2-4 | `tree = f4d96b8b` 悬空 API 404；g5/g9 无 tree 行 | S3 | 纸只带 head + commit 两可解析身份 | 仍写悬空 tree 为「绑定」时失效 | 是（tree 退役） | ✅ 本波纸不带 tree；index 两行制 |
| E-115-C-02 | 锁件勘误 ×7（EXT-A P3-2/3/4/5/9/11 + EXT-B P2-3） | index「22 文件」实 9、g8 `07:4xZ`、绿纸 head、E-POOL 计数 14/11/12、③「0 项待字面」矛盾、w113 1857、test_repaired_paper 变弱 | S3 | 勘误登记 + 锁件不重出 | 改锁件字节时失效 | 是（勘误制） | ✅ 勘误登记（W116 订正引用位：实为 index §② + 本卡 §八，非 index §四）；真实纸放行测试补回 |

**CONFLICT 裁决**（1 处）：B8 修法 —— EXT-A 主张「直接删 `.also{active=sid}`、指针唯一写口 = activateSession」，EXT-C 主张「属行为变更须专用字面（加代次令牌 / 走不拨指针解析口）」。主理席裁决：**两源方向一致（都去掉带 sid 取用的拨指针副作用），且「严格 per-session」本就是 W114 B8 已验收的声明面——修 overclaim 使实现符合声明，不是新增行为变更**；采用 EXT-A 最小修法 + 改测试语义 + 真机 rotate 正控。EXT-C 的「专用字面」顾虑以本表 CONFLICT 留痕，不代用户裁。

## 三、代码与判据落点（Δ 表：A 区只报增量，全局标量由整合席单点写）

| 轨 | Δ | 影响面 |
|---|---|---|
| 轨1（批0 契约） | docs +5 行（w105 +2 / w111 +2 / g0 纸）；`g0_ci_runs_w115.txt` 新 | w105 §五登记行、E-POOL 水位 |
| 轨2（批1a 代码） | `ActiveSessionRegistry.kt` +7/-2（KDoc +5、forSession -1）；`ActiveSessionRegistryTest.kt` +12/-6；`AgentRunJournal.kt` +10/-2；`AgentRunJournalTest.kt` +17 | src/main 净 **+13**（43601→**43614/46000** 余 2386；+17/-4，其中功能行按 g9 清点）；@Test **+1**（1111→**1112**） |
| 轨3（批1b 判据） | `verify-manifests.py` +33（⑦⑧ 断言 + 目录对齐）；`test_verify_manifests.py` +3 用例（20→**23**）；`arch-guard.sh` +1 注释；`build.yml` EXPECTED_TESTS 1111→1112 | scripts 不计 G10；Python 单测 23 |
| 轨4（批0 文档） | 30% 统一 ×8 处、backlog 演进句 2、D3/D4 降级、契约㉒ 固化、user-literal-digest 新 | 四处数字相等；MANIFEST 件数 |

**功能占比**：本波 src/main 净 +13（+17/-4）以 B8/D5 机制面语义 KDoc + clear 状态卫生为主，严格功能代码口径按 g9 清点（见证据纸）。≥70% 累计口径**呈字面不代裁**（八件表 #7）。

## 四、判据（机器输出，证据件入 `evidence/raw/w115/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578） | `g1_archguard_w115.txt` |
| fulltest | tests=1112 failures=0 errors=0 skipped=0（= EXPECTED_TESTS '1112' 同笔） | `g3_fulltest_w115.txt` |
| selftest | 52/52 PASS（独占） | `g6_selftest_w115.txt` |
| 编译 | BUILD SUCCESSFUL；APK 见 g4 | `g4_build_w115.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1908；W116 订正，原写 1910 无证据支撑） | `g2` / `g7` |
| 真机 | B8 rotate 正控 + B7 复测 + plan/分支回归 + journal + tmp 0 + deviceLogTail 脱敏 | `g5_device_w115.txt` |
| CI 四字段 | W114 收尾批双 run 补登 + 正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w115.txt` |
| selftest-paper | W115 纸零 FAULT（⑦⑧ 双向断言 + 目录对齐在链） | `g8_selftest_paper_w115.txt` |
| 功能占比 | g9 清点（本波净 **+13**：功能 +3 / 注释 KDoc +10；W116 订正，原写「净 +5」为未扣删行的新增数） | `g9_funcshare_w115.txt` |
| verify-manifests | 57 manifests / 721 rows / ok=720 / bad=0 / faults=0 / rc=0 | `verify_manifests_w115_final.txt` |

## 五、真机行使（详见 g5）

① B8 主场景 rotate 正控（新对话 → 新 sid → 工具页/文件页读口）；② B7 skill_create 换端点复测一次（仍 tools=0 则如实登记 ⚠️）；③ plan/分支回归；④ journal 成对 0 孤儿 + tmp 0；⑤ deviceLogTail 2 行脱敏回灌。不截图、不回灌整段 logcat / 凭据 / 未打码账号字段。

## 六、push 结构与契约㉒

主批单笔 push（代码 + 证据 + 文档，`head = 09212c5`）→ 收尾批（证据纸补 `commit = <主批 sha>` 独立行 + `MANIFEST_w115` 重生成 + 主批 tip 双 run 同波补录 w105 §五——W114 已实证的标准动作）。收尾批含 evidence ⇒ Build 触发 ⇒ 主批 tip run 同波登记。本波（收尾批）自身 tip run 由 W116 首笔补登记。**交付锚 = 主批 sha**（index ① 两行制：代码树 = 主批 commit，最终证据树 = 收尾批 commit，均收尾批回填）。

## 七、未完成（如实）

- MCP ⛔vacuous；B7 模型侧 ⚠️ 端点方差；B10 真机毫秒窗口 ⚠️；注入面排他性 ⚠️；PlanStateHolder 并发窗 ⚠️；分支单向门 ⚠️；冷启窗口 ⚠️。
- D3 消费者 / D4 终点对账 ⚠️ 骨架已落另批；功能占比 ≥70% 累计口径 ⚓ 呈字面。
- 70% 口径 / A5 / CPM / 会话列表 UI / 隐私重写 / 锁件回改追认 / tip 三选项终局 / 销账三件套 / UI 大改具名波号 ⛔/⚠️ 待字面。

## 八、勘误登记（锁件不重出）

① W114 g8 纸 `at = 2026-12-11T07:4xZ` 非法 ISO（锁件不改，本波新纸用真实时间）；② W114 绿纸抬头 `head = 25b0ba0b`（基线）与工具输出 `head = f2b7b1a`（交付树）——本波承诺「绿纸抬头注明『head = BASE，工具输出 = 交付树』」**未落地**（W116 订正：W115 实际只把绿纸 `head` 改成 `bcd4745`，未加注记；W116 起绿纸抬头强制带 `head = <BASE>` + `tree = <交付树>` 注记行）；③ W114 index ②「22 文件 src/main」实为 9（本波 index 写实）；④ W114 E-POOL 原始 14 → 合并 11（本波 index 写实）；⑤ W114 index ③「新增待字面 0 项」与 AWAITING ① 矛盾（本波写实「1 项：70% 口径」）；⑥ W113 dispatch:44 1857 → 1871（本波已订正）；⑦ W114 test_repaired_paper_passes 合成纸变弱（本波补真实纸放行用例）。

## 九、边界与守恒

- 模块 22、零新增 G 编号 / CI job / Gradle 模块 / 挂账号；台账状态列零动（216/53/153/10）；段 89 → 90；零销账。
- `LINE_CAPS` 22 条与 caps 锚 294e1578 一字未动；单文件 cap 不调。
- MANIFEST_w105–w114 锁件一字未动；本波证据入 `evidence/raw/w115/`。
- 隐私：不截图；deviceLogTail 过脱敏门；整段 logcat 未回灌；端点 / 型号 / serial / 凭据 / 本机路径不复述。
- 交接正文零复合挂账编号（G20：中文段位）。
