# W75 交接 — 绿纸哈希锚点 P1 断根 / W24-01 余项四件真实落点判定

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、深度裁决分歧及方向、先本地 UI/功能 + 真机测试再推仓 CI、不得零改动循环」推进。三份外审中，报告①的 1 条 P1 经本仓实跑复现成立：W74 终态绿纸断自指后四处文档只写「按 git blob 复核」却零处登记声明值，验收物步 2 更称「在交接登记」与实物不符——报告③「无 P0/P1」在此项被证伪（漏检「有无声明值可比」）。本波不动绿纸字节，在验收物/handoff/台账三处登记 git blob `f1f5940a…`/1328B + 对照命令，走受控回改四准入。功能面按 W24-01 触发信号做余项四件的诚实落点判定：件1/2/3 前提消失或结构性满足（给源码依据，不硬造 glass 回退/恒白族/位移），件4 AGSL `normalize` 零向量 NaN 真可达——改 `safeNormalize` helper + 一次性成功路径日志（触发信号③设备侧证据），4 条 Python 用例 + 3 条必红变异。真机两轮回声、journal 两对、抽屉开合、深浅两态四格数值判据全 PASS、shader 日志命中 1 次（像素探针判据不成立已弃用并如实登记）。四闸门全绿、CI 双 run 全绿。

## 二、外审分歧裁决（7 组，逐条给值）

完整表见 `docs/w75-dispatch.md` 与 `docs/analysis/w75-acceptance.md` 步 1。要点：

1. **报告① P1 成立**：`git show HEAD:evidence/raw/w74/verify_manifests_w74_final.txt | sha256sum` = `f1f5940afeaee197d4bf63fc0f413e7173a6f4348cb38e928ba5f2e28a156f4b` / 1328 B，四文档零命中；报告③「无 P0/P1」在此项不成立。
2. **处置**：绿纸字节不动；三处登记 git blob 值 + 对照命令；订正「在交接登记」失实措辞；原件见 git 历史 `cb789653`。工作树 CRLF `be050347…`/1346B 不是锚点值。
3. **P2 逐条**：7 行追认纳入机械门禁（段内点名 + 行内 W75 注记）、AGENTS 准入补适用范围 + W73 三处订正句补 git 指路、数值结果纸带 rc、真机三件纸 head 口径统一、fulltest warning 既定口径登记、CI docs 批 W29 降级。
4. **W24-01 余项四件**：件1 前提消失（W41 已实底）、件2 反证成立（恒白族破坏浅色判据）、件3 结构性满足（已移出玻璃节点）、件4 真做（AGSL epsilon）。**四件判定齐 ≠ 自动销账**。
5. **MCP / 1M / doze**：MCP 仅理论推演 ⛔vacuous；1M 满窗真压 R4 永久不得写成通过；doze 路径 (b) 关账、监测 posture。

## 三、代码 / 工具 / 测试

- `core-design/.../liquid/Shaders.kt`：新增 `safeNormalize` helper（零向量降 `(0,0)`、非零方向逐字节不变），5 处调用点替换（原 3 行 normalize：角点 `(0,0)` 与画布中心 `(0,0)` 均为零向量 NaN 可达，`0*NaN=NaN` 即使 `depthEffect=0` 污染外层）。
- `core-design/.../liquid/effects/Lens.kt`：`refractionActiveLogged`（AtomicBoolean 一次性）成功路径探针——现役只有降级路径打日志，「无降级」无法区分「shader 跑了」与「lens 未调用」；本探针让 AGSL 编译成功成为设备侧可观测事件，空命中 ⇒ RED。
- `scripts/tests/test_shader_safe_normalize.py`：4 条 Python 用例（不计入 `EXPECTED_TESTS`），3 条必红变异（m1 删 epsilon guard / m2 回退裸 normalize / m3 删 compareAndSet），逐条 rc=1、还原 sha 逐字节一致；终态 15/15 rc=0。判别力边界如实：AGSL 字符串 JVM 测不了语义，文本形态不冒充行为级。

## 四、账本与守恒

- 测试 **929** 不变（Python 15 条不计入）；全仓 **39769**/42500；`core-design` **12600/12600**（G10 触顶后仅精简本次新增注释，不删代码、不调 `LINE_CAPS`）；G12/G20、`LINE_CAPS`/`TOTAL_LINE_CAP`/`VACUOUS_BASELINE`/模块数 16 未动。
- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED** 不变，段数 49→**50**，零 W75 行。
- 8 行行内注记：7 行追认（W3-05/W6-08/W9-05/W9-09/W11-04/W16-04/W24-03，仅「W74 追认在案、状态不变」）+ W24-01（余项四件判定与真机证据在案、维持 OPEN）。行级留痕 ≠ 销账。
- W24-01 不销账、W16-03 维持 OPEN、W9-01 F6 归属不变；两版裁决不定版；1M/MCP 永久边界。

## 五、改动面

- 新增：`docs/w75-dispatch.md`、`docs/analysis/w75-acceptance.md`、`docs/handoff-20261201-wave75.md`、`scripts/tests/test_shader_safe_normalize.py`、`evidence/raw/w75/`（MANIFEST + 四闸门 + 3 张脱敏图 + 探针 / journal / 日志尾 / 数值判据 / 脱敏复核 / 变异 / Python 用例）。
- 修改：`Shaders.kt`、`Lens.kt`、`AGENTS.md`（准入适用范围 + W73 三处 git 指路）、`docs/analysis/w74-acceptance.md`（步 2 锚点订正）、`docs/handoff-20261201-wave74.md`（§九/§十锚点）、`docs/06-deferred-ledger.md`（W75 段 + 8 行注记）、W73 两份文档（订正句补 git 指路）。
- 代码终态与证据批分离：唯一代码提交 = 含 `Shaders.kt`/`Lens.kt` 的提交；证据与文档为后续提交。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0，rc=0（`g0_secret_gate.txt`） |
| 1 出包 DET | DET-1 热缓存双编同 hash = **终态交付包 `6b497163a5676fb5c989626dc60d7f892740532052d51976f750bbd2010d336c`**（以 `g1_assemble_deterministic.txt` 为准）；`fb735e82…` 为真机取证时点的中间态包（注释精简前），非终态交付包；冷缓存首编 `3b64ca70…` 差异在 zip 元数据（逐 entry 内容 diff=0，非代码非确定性）；DET-2 装机包 = 交付包（**限取证时点**；终态包装机复验由 W76 补齐，见 `evidence/raw/w76/device_probe_w76.txt` §1）（`g1_assemble_deterministic.txt`） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；39769/42500、core-design 12600/12600（`g2_arch_guard_w75.txt`） |
| 3 selftest | **31/31 PASS**，312s（`g3_selftest_w75.txt`） |
| 4 fulltest | **929 / 0 / 0 / 0**；15 模块有结果（core-overlay 无测试源集），warning 既定口径（`g4_fulltest_w75.txt`） |

真机（Android 13，有线 adb，唤醒三步法）：装机字节一致 → 两轮唯一回声 `W75PONG`/`W75TAIL` → journal 30→34 行两对 started/settled（f6339456…/a3047eff…，frozenMs=0）→ 抽屉开/关 → 深色思考面板 P50=36/C=105 ⇒ PASS、浅色底栏 P50=233/C=92 ⇒ PASS（深浅四格全 PASS rc=0）→ shader 路径日志命中 1 次 `D LiquidGlass: lens refraction active: AGSL shader compiled and applied on API 33`、降级 0 → 三张脱敏图带外 `outside_diff=0`。**像素探针 bubble/control 均 RED ⇒ 判据无判别力（描边也产生亮线），已弃用、不作通过判据**。MCP / 1M 满窗 / doze 强杀 ⛔vacuous。端点标识一律脱敏。

## 七、CI（公开 API 四字段）

交付判据 = **Secret scan `46576633311` success / Build `46576633226` success（`head_sha=5ece6d45d4eb`，公开 API 四字段实取，6 个 check 全 success）**。代码终态 `316f4ac` 首轮 Build `46575614510` 因 trufflehog 安装 HTTP 618（基础设施）失败，gitleaks 明确 `no leaks found`、同提交独立 Secret scan `46575614516` success；交付锚 `5ece6d4` 双绿（此后另有 docs 回填提交，交付锚 ≠ tip）。其余证据/文档批按 W29 只声明存在、不逐号累计。`220ef21` 同批另有一条同型基础设施 Build 失败 `46575700933`（W29 只声明存在；W76 补登记）。

## 八、明确未做 / 边界

- 未做：MCP 端到端、1M 满窗真压、doze 强杀、前台服务路径 (b)、`finishReason` 接诊断卡。
- 不写成通过：MCP ⛔vacuous（仅理论推演）、1M R4 永久不得写通过、doze 路径 (b) 关账；「未触发」≠「已验证」。
- 不销账：W24-01 / W16-03 / W9-01 及 7 行追认均只做行内注记；销账权仍在用户。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识 / 设备型号序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat。

## 九、收尾契约（一次性终止）

交付判据 = **Secret `46576633311` / Build `46576633226`，双 success，`head_sha=5ece6d45d4eb`**。三处同值（本节 / 验收物步 8 / W75 段）。**收尾步骤**：① `bash scripts/check-row-annotations.sh 75` rc=0（8 ID 全覆盖）；② 状态列 awk 实跑 216/52/154/10；③ 九类脱敏 tracked + untracked 复扫与 3b-ext 三路 0；④ `python scripts/verify-manifests.py` 终态 **17 份清单 / 267 行 / 266 可校验 / 1 自指（W73 历史件）/ 0 BAD / 0 FAULT / rc=0**，新清单不列自身输出；**本波绿纸锚点当场登记**（避免 W74 P1 重演）：`evidence/raw/w75/verify_manifests_w75_final.txt` git blob `sha256=13608bcb427f2a72fa4dc5fef35b1f8d3755c41091d9a19df8f7c6692ce1e046` / **1401 B**，对照命令 `git show HEAD:evidence/raw/w75/verify_manifests_w75_final.txt | sha256sum`；绿纸本体首次落盘在证据批 `220ef21`（首版 blob `ef68e8d1…`）、`5ece6d4` 改字节后为现值 `13608bcb…`；**绿纸 head 行现值 = `4e4d8eeb`（W75 第 4 笔 docs 提交），不是代码提交**——W75 代码提交是 `316f4ac6`，`cb789653` 是 W74 的 docs 批。原句「head 行指代码提交 `cb789653`」双重失实在 W76 段订正。W74 绿纸锚点 `f1f5940a…`/1328B 按同命令对照。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：

1. 本交接
2. `docs/analysis/w75-acceptance.md`
3. `docs/w75-dispatch.md`
4. `docs/06-deferred-ledger.md` 的 W75 段 + 8 行注记
5. `evidence/raw/w75/` 全部件（MANIFEST + 四闸门 + DET + 3 张脱敏图 + 探针 / journal / 日志尾 / 数值判据 / 脱敏复核 / 3 条变异 / Python 用例）
6. W74 三处锚点订正（验收物步 2 / handoff §九+§十 / 台账 W74 段）；W73 三处 git 指路补记；上一波制品在册，不重复附

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat / 「建议下一链做什么」类前瞻指令。

**边界声明**：

- W24-01 余项四件的判定是「结构性满足 / 前提消失 / 真做」三类，不是「四件都改了代码」；真机深浅两态未复现缺陷 ≠ 销账，销账权在用户。
- AGSL 判据是源码形态 + 真机日志探针的组合，不冒充 AGSL 行为级；像素探针无判别力已弃用并如实登记。
- core-design 12600/12600 是顶格未超（G10 PASS），W16-03 的 R1 缩域触发信号（顶格）不成立——等于上限不是超过上限；未调任何阈值。
- DET-1 冷缓存首编与热缓存双编的 hash 差异在 zip entry 元数据、逐 entry 内容 diff=0，非代码非确定性；按 W74 同态口径（热缓存双编）判绿。
- 真机三件纸为运行时脱敏摘要无 head 锚，时点以 journal `at` 与 logcat 时间戳对齐；不写成「三件纸也有 head 自检」。

