# W75 验收物 — 绿纸哈希锚点 P1 断根 / W24-01 余项四件真实落点判定

## 步 1 · 分歧裁决（对应 `docs/w75-dispatch.md` 7 组）

| # | 分歧 | 裁决 | 依据 | 落地 |
|---|---|---|---|---|
| 1 | 报告① P1 绿纸无哈希锚点 vs 报告③ 无 P0/P1 | **报告①成立；报告③被证伪** | 实跑 `git show HEAD:… \| sha256sum`=`f1f5940a…`/1328B，四文档零命中；报告③漏检「有无声明值可比」 | 步 2 |
| 2 | P2 用户 7 条逐字值不在仓内 | **部分采纳**：不整件入档（隐私），给逐条指路锚 | w74-dispatch.md:3 标仓外 | 派单卡裁 5 |
| 3 | P2 7 行追认不受 check-row 覆盖 | **采纳**：段内点名 + 7 行补 W75 注记 | 脚本 :41-67 段内 ID→行内须含 W75 | 步 7 |
| 4 | P2 数值纸无 rc / AGENTS 准入第 3 条 / 真机纸 head | **采纳口径与补全** | w73 同源脚本 RED⇒rc=1；W73 三处订正句无 git 指路 | 步 3 / 步 6 |
| 5 | P2 fulltest warning 15≠16 | **登记不改** | core-overlay NO-SOURCE 既定；改脚本违反 M3 冻结净 0 | 步 5 |
| 6 | W24-01 余项四件 | **三件结构性判定 + 一件真做** | 件1/2/3 前提消失或已满足；件4 AGSL NaN 真可达 | 步 3 |
| 7 | MCP / 1M / doze | **维持边界** | 用户指令仅理论推演；R4 永久不得写通过；路径 (b) 关账 | 步 6 |

## 步 2 · P1 锚点补登（可复核）

| 项 | W74 状态 | W75 处置 |
|---|---|---|
| 终态绿纸 git blob | 四文档只写「按 git blob 复核」，零处登记值；验收物步 2 称「在交接登记」与实物不符 | 三处登记 `sha256=f1f5940afeaee197d4bf63fc0f413e7173a6f4348cb38e928ba5f2e28a156f4b` / **1328 B** + 对照命令 `git show HEAD:evidence/raw/w74/verify_manifests_w74_final.txt \| sha256sum` |
| 绿纸字节 | 1328 B（git blob / LF 归一） | **不动**；工作树 CRLF = 1346 B `be050347…` 不是锚点值 |
| 订正载体 | 验收物步 2 / handoff §九+§十 / 台账 W74 段 | 均注明原件 git 历史 `cb789653`，走 AGENTS 受控回改四准入 |

## 步 3 · 代码与判据（真实落点）

- **件4 AGSL epsilon**：`Shaders.kt` 加 `safeNormalize` helper（零向量降为 `(0,0)`，非零向量方向逐字节不变），5 处调用点替换；`lensApplyPlan` 只挡 `minDimension<=0`，挡不住 `Size(w,1)` 正控样本 ⇒ 真残余路径。
- **件1/2/3 判定**：均给源码行号（派单卡裁 6），不硬造 glass 回退 / 恒白族 / 位移。
- **shader 设备侧探针**：`Lens.kt` `refractionActiveLogged`（AtomicBoolean 一次性），成功路径日志 `D LiquidGlass: lens refraction active` —— 真机命中 1 次、降级 0。
- **判据**：`scripts/tests/test_shader_safe_normalize.py` 4 条 Python 用例（不计入 `EXPECTED_TESTS`），3 条必红变异（m1 删 epsilon guard / m2 回退裸 normalize / m3 删 compareAndSet），逐条 rc=1、还原 sha 逐字节一致；终态 15/15 rc=0。
- **判别力边界**：AGSL 是字符串常量，JVM 测不了语义；文本形态抓不到「helper 改恒等返回」（由 m1 变异覆盖）与「shader 真机未编译」（由日志探针覆盖），不冒充行为级。

## 步 4 · G10 触顶处置（不调 LINE_CAPS）

- 首次改后 core-design 12609/12600 ⇒ G10 VIOLATION；处置 = **精简本次新增注释**（Shaders.kt helper 注释 5→1 行、Lens.kt 探针 KDoc 8→4 行），不删代码、不删判据、不动 `LINE_CAPS`；终态 **12600/12600 顶格未超**，全仓 39769/42500。

## 步 5 · 四闸门 + DET

| 闸 | 结果 | 证据 |
|---|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0，rc=0 | `g0_secret_gate.txt` |
| 1 DET | DET-1 热缓存双编同 hash = **终态交付包 `6b497163a5676fb5c989626dc60d7f892740532052d51976f750bbd2010d336c`**；`fb735e82…` 是真机取证时点中间态包（注释精简前），非终态交付包；冷缓存首编 `3b64ca70…` 差异在 zip entry 元数据（逐 entry 内容 diff=0，非代码非确定性）；DET-2 装机包=交付包**限取证时点**（终态复验见 W76 `device_probe_w76.txt` §1） | `g1_assemble_deterministic.txt` |
| 2 arch-guard | PASS 27/1/0/0；39769/42500、core-design 12600/12600、G12/G20 未动 | `g2_arch_guard_w75.txt` |
| 3 selftest | 31/31 PASS（312s） | `g3_selftest_w75.txt` |
| 4 fulltest | 929/0/0/0；15 模块有结果，core-overlay NO-SOURCE 既定 warning | `g4_fulltest_w75.txt` |

## 步 6 · 真机（Android 13，有线 adb）

| 格 | 形态 | 判定 | 证据 |
|---|---|---|---|
| D1 | 装机字节一致 | ✅ | `device_probe_w75.txt` §1 |
| D2 | 回声 W75PONG / W75TAIL | ✅ | UI dump 逐字 + usage 1.8k/50 |
| D3 | journal 两对 started/settled | ✅ | `journal_pair_w75.txt`：f6339456…/a3047eff…，frozenMs=0 |
| D4 | 抽屉开/关 | ✅ | 遮罩坐标 x1000,y1200；开命中/关 0 命中 |
| D5 | 深浅两态四格数值判据 | ✅ 未复现 | 深色思考 P50=36/C=105、浅色底栏 233/92、深浅各四格全 PASS rc=0 |
| D6 | shader 路径设备侧证据 | ✅ | 成功路径日志命中 1 次 + 降级 0；像素探针 bubble/control 均 RED ⇒ 判据无判别力已弃用 |
| D7 | MCP / 1M / doze | ⛔vacuous | 用户指令与 R4 / 路径 (b) 边界 |
| D8 | 脱敏机械复核 | ✅ | 三张 masked 图带外 `outside_diff=0`，带内底色 222130/222480 |

**HEAD 自检口径**：g2/g3/g4 输出头带 head/UTC；真机三件纸（`device_probe`/`journal_pair`/`deviceLogTail`）为运行时脱敏摘要，无 head 锚，时点以 journal `at` 与 logcat 时间戳对齐——不写成「三件纸也有 head 自检」。

## 步 7 · 机械复核（收尾契约步骤④）

- `python scripts/verify-manifests.py`：W75 清单不列自身 verify 输出；终态绿纸按 git blob 复核（`f1f5940a…` 是 **W74** 绿纸锚点；W75 绿纸另登记）。
- `bash scripts/check-row-annotations.sh 75` rc=0（段内 8 个 ID 行内均含 W75 注记：7 行追认 + W24-01）；状态列 awk 216/52/154/10 不变。
- **本波绿纸锚点当场登记**：`evidence/raw/w75/verify_manifests_w75_final.txt` git blob `sha256=13608bcb427f2a72fa4dc5fef35b1f8d3755c41091d9a19df8f7c6692ce1e046` / 1401 B，对照命令 `git show HEAD:evidence/raw/w75/verify_manifests_w75_final.txt | sha256sum`；不重演 W74「按 git blob 复核却无声明值」P1。

## 步 8 · 收尾计数

- 交付判据 = **Secret scan `46576633311` success / Build `46576633226` success，`head_sha=5ece6d45d4eb`**（公开 API 四字段实取、6 check 全 success），不宣称某个提交是 tip；代码终态 `316f4ac` 首轮 Build 因 trufflehog HTTP 618 基础设施失败（gitleaks no leaks found），最终 tip 双绿作锚。
- 台账 216 行 / 52 CLOSED / 154 OPEN / 10 CARRIED 不变；段数 49→50；零 W75 行；8 行行内注记。
- 测试 929 不变（Python 15 条不计入）；全仓 39769/42500；`LINE_CAPS`/`TOTAL_LINE_CAP`/`VACUOUS_BASELINE`/模块数 16 未动。
