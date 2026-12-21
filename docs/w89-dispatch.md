# W89 派单卡 — 代码修补波：锚点工具断根 + 运行期 IO + CI 接入

> 基线 `main 8c61834`（W88 tip）。四份外审报告（深度线 / 莫斯线 / README 线 / 呈主理人线 / W87-88 合并线）分歧已裁决（§一）。

## 一、分歧裁决（五份外审逐条）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 四元组不同源修法：深度线「同一份字节三算」 vs 莫斯线方案 1「hash-object -w 落库」 | **采纳深度线 + 莫斯线方案 2 合体：工作树单源读字节 → `git hash-object --stdin` 得 blob → 同一份字节算 sha/bytes；删除 `git show :path` index 回退** | `-w` 会向对象库写悬空对象（污染共享仓库、`git gc` 前永久残留），方案 1 否决；方案 3（全 index 口径）会让 W88 已登记 9 行全部失效，否决。工作树口径=「被登记的字节就是磁盘上的字节」，漂移检测语义最正确（已入仓+已改未 staged 的场景会正确判红）。check-anchors.py 同步修（同型缺陷） |
| 2 | 端点名清零：深度线 A（redact 冻结件） vs B（声明已知边界） | **A（redact）**：`changed_files_report_w87.txt:50,53` 两行改「端点 1 / 端点 2」→ 重生成 MANIFEST_w87 → 复跑 verify-manifests | 外审实锤 2 处在 MANIFEST 内证据件里，与「零回灌」声明矛盾；硬边界不能用「冻结」豁免。级联可控：W87 绿纸只记 rows/verified 不记该件 sha，verify-manifests 是逐件自洽校验、改行后重生成 MANIFEST 行即恢复 rc=0。**范围限定**：只 redact w87 这一件（W32 等 56 个历史件按「历史段不回改」纪律不动——它们是 W32 时点的合法制品且不在近三波 MANIFEST 矛盾面内，属历史段；外审深度线自己也只点名 w87 一件） |
| 3 | `--check-runs` 自证（docs 内文件必 grep 到自己） | **修**：grep 时 `--exclude` 输入文件自身 basename + 只认表格行形态 | 外审复现坐实（假 id 100% 假绿） |
| 4 | POSIX 绝对路径放行 | **修**：`os.path.isabs` 拒 + realpath 必须在 ROOT 下 | 本机复现坐实（POSIX 绝对路径 rc=0 放行 —— 脱敏正则只挡 Windows 盘符/UNC 形态，POSIX 绝对路径与用户目录形态均可溜过 ⇒ 靠 isabs + realpath 双闸根治） |
| 5 | `wave` 参数未使用 | **修**：校验路径前缀 `evidence/raw/w<wave>/` | 外审 P3 坐实 |
| 6 | `head` 只验格式 | **修**：`merge-base --is-ancestor <head> HEAD`（且 head != 未来提交） | 外审 P3 坐实 |
| 7 | CI 接入：深度线「--verify-all 并入 unit-tests step」 | **采纳**：新增 `--verify-all`（扫全台账所有 late_anchor 行），并入现有 `Verify evidence manifests` step，不新增 job | W88 钩子「终态锚搬 CI」触发信号已响（build.yml 本波必改），W87 ⓒ 钩子兑现；M3 净 0（不加 CI job） |
| 8 | G7 扫描面加 core-design-liquid | **采纳**：guard_absent 目标加 `core-design-liquid/src/main`；selftest m_g7 夹具同步放一份到新模块（case 表证据串不变，新增一条 case） | 莫斯线 P1-1 两轮未修；W88 ⓒ 钩子「下次 arch-guard 改动时同批」——本波 arch-guard 必改（G7 扩面即触发条件成立）。G6 补 core-model ↛ core-log 反向禁边随批（加一条 FORBIDDEN_EDGES 行） |
| 9 | roadmap 守卫条数 23/26 vs 28 | **修**：`02-roadmap.md` 四处历史表述改为「历史时点值，现役条数以 arch-guard.sh 实跑 `OK=` 为准（当前 28）」，不删历史行 | 莫斯线 P2-B「第 5 个数字」坐实 |
| 10 | G19 空转台账标注 | **随批**：W89 台账段注记「G19 为有意空转棘轮（core-engine 无日志调用点），非缺陷，修掉一条就把棘轮改小」 | 莫斯线 P2-C |
| 11 | importImage OOM + readUtf8Capped（两轮未修） | **本波修**：`BoundedRead` 加字节维 `bytes()` 重载；`importImage` 读字节改有界；`readUtf8Capped` 删私有实现改 `BoundedRead.utf8()` + chars 上限换算 | 莫斯线连续两轮 P0；W88 ⓓ「行数预算裁决」到点预设 = 未裁决按 A 执行（红区只做测试与文档）——core-data 是安全区（2806/4500 余 1694），修复落 core-data + core-net（安全区），合规 |
| 12 | W87-88 线「文本预检升级收尾批硬门」 | **随批登记不落新脚本**：W88 五连红的根因（形态字面）已由脱敏前置 + 本波 isabs 修复覆盖大半；收尾批预检脚本属新增判据面（M3 净 0），本波不单开，登记为已知边界 | 不为收口再开收口波 |
| 13 | W87-88 线「W9-08 + W5-02 并车清掉」 | **不并**：本波主线是外审 P1/P0 修补（用户点名「问题修完」）；W9-08/W5-02 是功能波候选，等下一波 | 波次聚焦 |
| 14 | A-10 口径（ⓓ 截止 W89） | **到点预设执行**：维持宽口径已交付登记，窄口径钩子不触发（用户未给字面） | W88 ⓓ 到点预设 |
| 15 | 行数预算（ⓓ 截止=下一功能波开波前） | **到点预设执行 A**：功能只落安全区（core-engine/core-data/feature-tools）；红区（core-agent 33 余 / feature-chat 46 / feature-settings 48 / core-design-liquid 74 / core-context 79）只做测试与文档。本波修复全落安全区 ⇒ 合规 | W88 ⓓ 到点预设 |

## 二、改动清单（文件域白名单）

### 批1（代码）：Python 脚本硬化
- `scripts/register_late_anchor.py`：quad_tuple 单源读字节；isabs+realpath 拒登；wave 前缀校验；head merge-base；--check-runs 排除自身 + 新增 --verify-all
- `scripts/check-anchors.py`：check_one 回退链删 `git show :path`（工作树单源）
- `scripts/tests/test_register_late_anchor.py`：+6 用例（四元组同源必红 / POSIX abs 拒登 / .. 逃逸拒登 / check-runs 排除自身 / wave 前缀 / verify-all）

### 批2（代码）：Kotlin 运行期 IO
- `core-net/.../BoundedRead.kt`：+bytes() 字节维重载
- `core-data/.../AttachmentImporter.kt`：importImage 有界读 + readUtf8Capped 删私有实现
- `core-net/src/test/.../BoundedReadTest.kt`：+字节维用例
- `core-data/src/test/.../AttachmentImporterTest.kt`（如存在则补，不存在新建测试文件）：有界读行为用例

### 批3（守卫）：arch-guard + selftest + CI
- `scripts/arch-guard.sh`：G7 目标加 core-design-liquid/src/main；FORBIDDEN_EDGES 补 core-model ↛ core-log；头注释守卫总数 28→28 不变（G7 是扩面不是新增）
- `scripts/arch-guard-selftest.sh`：G7 新增 case（liquid 模块内注入违规必红）
- `.github/workflows/build.yml`：unit-tests job 的 Verify step 加 `--verify-all`；EXPECTED_TESTS 对账常量随 @Test 增删同步改
- `docs/02-roadmap.md`：守卫条数四处历史表述订正

### 批4（证据面）
- `evidence/raw/w87/changed_files_report_w87.txt`：50/53 两行 redact + MANIFEST_w87 重生成
- `evidence/raw/w89/`：全部证据件 + MANIFEST + 绿纸
- `docs/06-deferred-ledger.md` W89 段；`docs/handoff-*.md` W89；`docs/analysis/w89-acceptance.md`

## 三、判据（必红清单）
1. 四元组同源：stage v1 → 工作树改 v2 → quad_tuple 三项必须同版本（v2）；旧实现判红样本先行
2. POSIX abs：`/etc/hostname` 拒登 rc=1；`../escape` 拒登
3. check-runs 排除自身：docs 内文件含未登记 id 必须红
4. wave 前缀：wave=89 路径 w88/ 拒登
5. verify-all：篡改台账任一 late_anchor sha 一位 → Build CI 红；还原 → 绿
6. G7 扩面：liquid 模块内注入业务 import 必红（selftest 新 case）
7. BoundedRead.bytes()：超限截断 + 未超限全量
8. importImage：大文件拒绝（fail-closed 路径可达）

## 四、四栏制边界（W89）
- ⓐ 永久边界：1M R4 / MCP vacuous / 4B 不测（用户指令维持）
- ⓓ 到点预设执行：A-10 宽口径维持；行数预算按 A（安全区）
- MCP 理论推演维持（不测）
