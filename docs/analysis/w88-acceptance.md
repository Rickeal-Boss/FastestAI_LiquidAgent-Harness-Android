# W88 验收物 — 收口波：契约⑬脚本断根 / W87 终态值同步 / DET 机器锚 / 端点代称

> 基线 `main 3e1ec9a`（W87 tip）。本波无 `.kt` 改动；新增 `scripts/register_late_anchor.py` + W87 三份交付件终态值订正 + 证据面补齐。现役仓 `harness-v2`。
> 本件为外部审查团队的验收对照物；锚点一律指路到交接 §八 / 台账 W88 段（单一真值源，不复制三元组）。

## 一、交付清单（逐项三态：已交付 / 部分 / 未做）

| # | 项 | 状态 | 证据 |
|---|---|---|---|
| 1 | 契约⑬断根脚本（三模式） | 已交付 | `scripts/register_late_anchor.py`；登记 / `--verify` / `--check-runs`；脱敏前置拒登；LF blob 口径 |
| 2 | 脚本 unittest + 必红变异 | 已交付 | `g6_python_unittest_w88.txt` 25/25；`mutation_rla_red_w88.txt` M1 两条红 / M2 一条红，还原 cmp 一致 |
| 3 | 后到件三波一批登记 | 已交付 | 台账 W88 段 9 行 `late_anchor:`（W85/W86/W87 后到件 + W88 四件）；`--verify 88` 9/9 OK rc=0（W91 终态订正：原写「7 行 / 7/7」） |
| 4 | W87 终态值同步 | 已交付 | `w87-acceptance.md` §一 #11 / §二 终态值；`handoff-wave87` §五/§六 终态 + §七 红链补记 |
| 5 | 端点代称化 | 已交付 | W87 新增文本 4 处型号名改「端点 1 / 端点 2」 |
| 6 | P3 杂项 | 已交付 | 01-architecture 12000→12600 + 拓扑补边；AGENTS 补 core-kernel 行；build 头注释 4326/余 74；build.yml 28 guards；430 三处订正 |
| 7 | 四闸门 | 已交付 | g0 三路 0；g2 PASS 27/1/0/0；g2b 31/31（402s）；g4 961/0/0/0 |
| 8 | DET 机器锚 | 已交付 | `det_w88.txt`：删包重建两次同 sha `dc0071ca…` + 装机包拉回同值（W87 缺口补位） |
| 9 | 真机回归 | 已交付 | `device_probe_w88.txt`：端点 1 两轮回声逐字；journal 220 行/110 对/0 孤儿；停止三证未行使（如实） |
| 10 | 台账 W88 段 + 四栏 handoff | 已交付 | `docs/06-deferred-ledger.md` W88 段；`docs/handoff-20261204-wave88.md` §九 |
| 11 | 证据 MANIFEST + 绿纸 | 已交付 | `MANIFEST_w88.txt` 11 数据行（W91 终态订正：原写 10 行）；绿纸锚点见台账 W88 段（单一真值源） |
| 12 | A-10 口径裁决 | 未做（呈用户） | 两端用例已在仓（宽口径已交付）；窄口径未落；口径分裂待用户裁决，不代裁 |
| 13 | CI 双绿 | 已交付 | 交付锚 Build `47304070237` / Secret `47304070404` @ `07fbb7f`（逐 run 明细见交接 §七，**6 红**全修复；W91 终态订正：原写「4 红」，W88 交接 §七 表实为 6 条 failure run） |

## 二、关键数字对照（本机实跑，锚点指路台账 W88 段）

| 量 | 值 | 命令 |
|---|---|---|
| 全仓 main | 40257/42500 | `bash scripts/arch-guard.sh` |
| @Test | 961（零增删） | `grep -rE '^\s*@Test\b'` |
| fulltest | 961/0/0/0 | `bash scripts/fulltest.sh` |
| selftest | 31/31 | `bash scripts/arch-guard-selftest.sh` |
| DET | `dc0071ca…`/68,558,522 B ×2 + 装机包同值 | `det_w88.txt` |
| journal | 220 行/110 对/0 孤儿 | `journal_tail_w88.txt` |
| verify-manifests | **绿纸＝批A 时点 30/462/461**；**终态实跑（W88 tip `8c61834` 树）30/463/462** | 绿纸（台账 W88 段锚点）；终态值 W91 复跑 `verify-manifests.py` |
| check-anchors | **42/34/34/0/8**（终态实跑，W91 在 W88 tip 树复跑同值） | `evidence/raw/w88/check_anchors_w88.txt`（已登记锚点；W91 订正：原写 `41/32/32/0/9` 且误引不存在的 `check_anchors_w88_final.txt`「待生成」） |
| 台账 | 216/53/153/10、段 63 | awk 实跑 |

## 三、本波性质记账（非功能增量）

- 生产 `.kt` 零改动；新增 Python 脚本 1 件 + 测试 1 件（不计入 Kotlin 961 / Python unittest 16→25）。
- W87 三份交付件终态值订正（文字/登记层）；端点代称化 4 处；P3 杂项 6 处。
- `TOTAL_LINE_CAP 42500` 不动；阈值 / 模块数 / CI job 零变化；状态列零动。

## 四、边界（如实登记）

- 停止三证未行使（2.2-2.3s 结算，无停止窗口，非 app 缺陷）。
- MCP ⛔vacuous（U4 本波不测）；1M R4 永久边界；4B 未测（恢复条件=用户显式要求）。
- A-10 口径分裂待用户裁决（宽口径已交付 / 窄口径未落）。
- 截图/整段 logcat/凭据/端点标识零回灌；本件不含会话历史与前瞻指令。
- W87 冻结件字节未动（订正只落在 w87-acceptance / handoff-wave87 / 台账 W87 段三处文字面）。