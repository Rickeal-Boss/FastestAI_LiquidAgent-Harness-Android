# W120 证据索引 — 判据伪造成本抬升波

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（段 94 → 95）+ 一次外审。本波所有「零 FAULT」结论均为**声明绑定 +
> 条件成立时必红（git 可用时）**，不指执行来源验证（⑩ attestation 仍为 ⓒ，第四次呈请）。

base = 04c51d2ca03037f384f91ab56a2fa7384600a950
code_tree = 75d143551913f524c379354d7ee9eeedc2893b05
final_evidence_tree = pending
prev_final_evidence_tree = 04c51d2ca03037f384f91ab56a2fa7384600a950

## ① 基线

- BASE（上一批最终证据树）= `04c51d2ca03037f384f91ab56a2fa7384600a950`（W119 收尾批真 tip）。
- 契约㉒ 补登：W119 收尾批双 run `48969215141`（Build，五 job 全 success）/ `48969215195`（Secret scan）已由本波首笔补入
  `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push，`created` 2026-12-12T11:33:13Z）。
- 代码树 = 本波主批 commit（收尾批回填）；最终证据树 = 本波收尾批提交（提交不能包含自身 sha ⇒ `pending`），
  由下一批 index 的 `prev_final_evidence_tree` 承接。三术语：BASE / 代码树 / 最终证据树。

## ② 增量

- **判据面（Python，零行位）**：⑯-d **收尾批内容稳定锚**（本波每张证据纸 code_tree 版本 vs 工作树：
  除 `commit`/`at` 身份行外必须逐行按序保留，允许追加、不允许改写/删除/重排；终态绿纸不在面内 ——
  堵「at 与纸内工具 ts 同改即双绿」，W119 g7 现场形态）；⑬ 增**函数体实质锚**（`run_g10_exc_control`
  函数体必须含 `run_guard` + `m_g10_exc`，no-op 化必红）；⑮ 精确串 → **语义族正则**
  （「零 FAULT」「全链 0 FAULT」「全链零FAULT」同判 —— 判据描述用，非宣称；声明绑定见派单卡 §二 ⑮ 行）；指纹**命中数锚**（每 target 声明 `expect_hits`
  ≥1 且进指纹，收窄 pattern 漏改声明必红 + `--selftest` 第 10 形态）。
- **守卫面**：G24 三锚 → **五锚**（补 ①′ 工具页门面走 readWhenSettled / ③′ AppNavHost 工具页绑 WhenReady；
  ② 排除注释行）—— 外审 M3/M4 实证的「工具页两接线点改坏旧三锚全绿」收口；守卫条数 29 不变。
- **零 Kotlin**：src/main diff = 0 ⇒ `@Test` 1117 不变、APK 与 W119 逐字节一致（预期形态）、真机按回归六项行使。
- **口径收口**：台账 W119 段 verify 单测数 78 → 76；CI job 名与 arch-guard 抬头注释 28 → 29；
  `--expect-wave` / `--wave` 名混淆注记；离线 SKIP 标注补回（g11 纸 + 派单卡 §十一）。

## ③ 已裁决常量与判据谱系

- `CURRENT_WAVE = 120`；`EXPECTED_TESTS = 1117`（零 Kotlin 不变）；`RECONCILE_CHECKS = 8`；
  `RECONCILE_TARGETS = 40`；`RECONCILE_SPEC_SHA` = w120 numbers.json 的指纹（pattern + expect_hits 入指纹版，
  按纸可复算）。
- **判据谱系第九层（W120）· 伪造成本抬升层**：锚号跨层稳定、升级不换号；层号只标「本波新增 / 加固」的锚集。
  **⑯-d** 收尾批内容稳定锚（新增）；**⑬** 静默控制锚（加固：+ 函数体实质锚）；**⑮** 措辞强度锚
  （加固：语义族）；**指纹命中数锚**（加固：expect_hits 进指纹 + 第 10 形态）；**G24**（加固：五锚）。
  W119 及以前称第八层；W120 起一律称第九层。
- **第九层定性边界（如实）**：本层不闭合「仓内可写文本同源自签」的根 —— 完全自洽收窄 / 同改的残余
  逐条登记（E-120-01 ⚠️ / E-120-02 完全自洽形态 ⚠️），不写成「已闭合」。
- **⑩ 执行来源认证**：维持 ⓒ（**第四次呈请**，W117 首提 / W118 CONFLICT 维持 / W119 并入 E-119-01 /
  本波 A-S1 三构造 + E-P1 双 P1 再实证；+26min/次 CI 流程变更待用户字面）。
- **两阶段推送**：用户前轮已字面追认。
- **CONFLICT 裁决 2 处**：C「可接收不返工」vs A/E 的 S1/P1 —— 不冲突均采（C 认可兑现、A/E 指残余攻击面）；
  D「判据基建转功能主线」vs A/B/E 判据收口 —— 张力呈字面（E-120-14），不代裁。

## ④ 证据与制品

| 件 | 内容 | 关键值 |
|---|---|---|
| `g0_ci_runs_w120.txt` | 契约㉒ 补登 + 差集正/负控 | 正控 rc=0（unregistered=0）/ 负控 rc=1（unregistered=1） |
| `g1_archguard_w120.txt` | arch-guard（G24 五锚） | PASS ok=28 vacuous=1 violation=0 fault=0；全仓 43703/46000（余 2297） |
| `g2_w55_w120.txt` | w55 写点形态 | rc=0（23/14/11） |
| `g3_fulltest_w120.txt` | fulltest | 1117/0/0/0（skipped=0） |
| `g4_build_w120.txt` | 编译 + APK 身份 | BUILD SUCCESSFUL（up-to-date）；APK **70487560** B；sha256 `d8115928…43fa9` |
| `g5_device_w120.txt` | 真机回归六项 | 六项 ✅；journal 229/229；装机 sha256 逐字节 |
| `g6_selftest_w120.txt` | 守卫自测全套（独占） | selftest 52/52 PASS |
| `g7_secretgate_w120.txt` | 3b-ext 密钥/路径闸 | 三路 0（scanned=2003） |
| `g8_selftest_paper_w120.txt` | selftest-paper 判据（⑨–⑫ + 第九层 + ⑯-d 对 W119 正控） | rc=0（离线 git NOTE）；W119 终态 ⑯-d 抓 2 处 |
| `g9_funcshare_w120.txt` | 功能占比 | 本波 0/0（不适用）；累计 61/200 = 30.5% |
| `g10_number_reconcile_w120.txt` | 数字对账 + 十形态自证 | 8 检查 / 40 targets / 0 mismatch；`--selftest` 10/10 |
| `g11_python_tests_w120.txt` | Python 判据单测 | Python 单测 **163** 条（Ran 163 tests OK，skipped=0） |
| `numbers.json` | 8 指标 spec（target 增 expect_hits） | checks=8 / targets=40 |
| `MANIFEST_w120.txt` | 证据清单（14 件，自指不计） | 由 gen-manifest 生成 |
| `verify_manifests_w120_final.txt` | 终态绿纸 | verify rows=788（manifests 62） |

## ⑤ 外审意见回执

| 外审发现 | 本波处置 | 状态 |
|---|---|---|
| A-S1-1/2/3 + E-P1-1/P1-2 同源自签三构造（假链全绿 / prev+base 同改 / 旧纸+内嵌头同步改） | ⑩ attestation 维持 ⓒ（第四次呈请）；⑯-d + 命中数锚 + G24 五锚抬升伪造成本 | ⚠️ 主锚待字面 |
| E-P1-1 at 与纸内 ts 同改（g7 现场实证） | ⑯-d 内容稳定锚 + 勘误登记（派单卡 §九 #1） | ✅ 锚上线 |
| E-P1-2 指纹 deliberate bump（C2 实测） | expect_hits 命中数锚 + 第 10 形态 | ✅（完全自洽收窄 = ⓒ 残余 ⚠️） |
| B-M3/M4 G24 工具页盲区 | 五锚（①′/③′） | ✅ |
| A-S2-2 / E-P2-2 G24 注释形态 | ② 排除注释行 + JVM 用例双面 | ✅ |
| A-S2-1 ⑬ 函数体 no-op | 函数体实质锚 | ✅ |
| A-S2-4 ⑮ 三变体放行 | 语义族正则 | ✅ |
| A-S2-3 / E-P2-1 ⑩″ 上界语义 | 定义格补 mtime+900s 语义（派单卡 §二） | ✅ 文档化 |
| C-P2 台账 78 vs 76 | 回填 76 | ✅ |
| C-P3-1 CI job 名 28 | 29 guards + 抬头注释同步 | ✅ |
| C-P3-2 --expect-wave 名混淆 | docstring 注记 | ✅ |
| C-P3-3 制品清单指向失效 | 交接删指向（外审唯一入口 = index） | ✅ |
| E-P2-3 离线 SKIP 标注丢失 | g11 纸 + §十一 双注记 | ✅ |
| D 战略：判据基建转功能主线 / W9-03 / 发现 A / ≥70% | 呈字面不代裁（交接 §七） | ⚠️ 待字面 |
