# W89 验收物 — 代码修补波：锚点工具断根 / 运行期 IO 有界读 / G7 扩面 / CI 接入 --verify-all

> 基线 `main 8c61834`（W88 tip）。本波为代码波（4 个 `.kt` + 3 个 Python 脚本 + 守卫/CI/文档）。现役仓 `harness-v2`。
> 本件为外部审查团队的验收对照物；锚点一律指路到交接 §八 / 台账 W89 段（单一真值源，不复制三元组）。

## 一、交付清单（逐项三态：已交付 / 部分 / 未做）

| # | 项 | 状态 | 证据 |
|---|---|---|---|
| 1 | 四元组同源（外审 P1） | 已交付 | `register_late_anchor.py` quad_tuple 工作树单源；M1 旧口径必红 |
| 2 | check-anchors 同型修复 | 已交付 | 删 `git show :path` index 回退；42/34/34/0/8 rc=0 |
| 3 | POSIX 绝对路径 / 逃逸拒登 | 已交付 | isabs + realpath commonpath；rc=1 |
| 4 | wave 前缀校验 | 已交付 | 错波路径 rc=1 |
| 5 | head 祖先校验 | 已交付 | fake head rc=1（M5） |
| 6 | check-runs 排除自身 | 已交付 | docs 内假 id rc=1（M3） |
| 7 | --verify-all + CI 接入 | 已交付 | 全台账 10/10；build.yml Verify step 第三行 |
| 8 | importImage 有界读（OOM） | 已交付 | `BoundedRead.bytes(32MB)` fail-closed |
| 9 | importText 分块解码 | 已交付 | 删私有实现改 `BoundedRead.utf8()` |
| 10 | G7 扩面 core-design-liquid | 已交付 | selftest G7-liquid 必红（32/32） |
| 11 | G6 补 core-model 三条禁边 | 已交付 | 18 模块零命中 |
| 12 | 端点名清零（A 方案） | 已交付 | w87 报告两行改代称 + MANIFEST_w87 重生成 |
| 13 | roadmap 条数口径 | 已交付 | 四处标注历史时点值 |
| 14 | G19 空转登记 | 已交付 | 台账 W89 段「已知非缺陷」 |
| 15 | 四闸门 | 已交付 | g0 三路 0；g2 PASS 27/1/0/0；g2b 32/32；g4 966/0/0/0 |
| 16 | DET 机器锚 | 已交付 | `det_w89.txt`：删包重建两次同 sha + 装机包拉回同值 |
| 17 | 真机回归 | 已交付 | `device_probe_w89.txt`：端点 1 工具链 + 端点 2 严格逐字；journal 114/114 |
| 18 | 台账 W89 段 + 四栏 handoff | 已交付 | `docs/06-deferred-ledger.md` W89 段；`docs/handoff-20261204-wave89.md` §九 |
| 19 | 证据 MANIFEST + 绿纸 | 已交付 | `MANIFEST_w89.txt` 11 行；绿纸锚点见台账 W89 段 |
| 20 | A-10 口径裁决 | 按到点预设执行 | 维持宽口径已交付登记（用户未给字面） |
| 21 | 行数预算裁决 | 按到点预设执行 A | 功能只落安全区（用户未给字面） |
| 22 | CI 双绿 | 已交付 | 交付锚 `e3b8299` Build `47339083676` success / Secret `47339083716` success（零判红，逐 run 明细见交接 §七） |

## 二、关键数字对照（本机实跑，锚点指路台账 W89 段）

| 量 | 值 | 命令 |
|---|---|---|
| 全仓 main | 40295/42500 | `bash scripts/arch-guard.sh` |
| @Test | 966 | `grep -rE '^\s*@Test\b'` |
| fulltest | 966/0/0/0 | `bash scripts/fulltest.sh` |
| selftest | 32/32 | `bash scripts/arch-guard-selftest.sh` |
| DET | d319eaf1…/68558522 B ×2 + 装机包同值 | `det_w89.txt` |
| journal | 114 started/114 settled/0 未结算 | `journal_tail_w89.txt` |
| verify-manifests | 31/474/473/0/1 rc=0 | 绿纸 |
| check-anchors | 42/34/34/0/8 | `check_anchors_w89.txt` |
| Python unittest | 33/33 | `g6_python_unittest_w89.txt` |
| 台账 | 216/53/153/10、段 64 | awk 实跑 |

## 三、本波性质记账（代码波）

- 生产 `.kt` 4 文件（core-net `BoundedRead.kt`、core-data `AttachmentImporter.kt` + 2 个测试文件）；新增 Python 用例 8 条（25→33）。
- 新增 Kotlin @Test 5 个（961→966），`build.yml` `EXPECTED_TESTS` 同提交对账。
- `TOTAL_LINE_CAP 42500` 不动；阈值 / 模块数 / CI job / G 编号零变化；状态列零动。
- W87 证据件 redact 两行端点名（A 方案），`MANIFEST_w87` 重生成（12 行不变）。

## 四、边界（如实登记）

- 停止三证未行使（2.2-64.5s 结算，无停止窗口，非 app 缺陷）。
- 端点 1/端点 2 首轮未逐字回引（模型反问澄清）；端点 2 强制题面逐字成立；逐字回引属模型侧行为。
- MCP ⛔vacuous（U4 本波不测）；1M R4 永久边界；4B 未测（恢复条件=用户显式要求）。
- A-10 与行数预算按 W88 ⓓ 到点预设执行（用户未给字面），用户给字面则覆盖。
- 截图/整段 logcat/凭据/端点标识零回灌；本件不含会话历史与前瞻指令。
- 首编（69,251,940 B / 71cb8490…）为增量残留，不作锚。
- W87 冻结件仅 redact 两行端点名，其余字节未动；W32 等历史证据件按「历史段不回改」维持。