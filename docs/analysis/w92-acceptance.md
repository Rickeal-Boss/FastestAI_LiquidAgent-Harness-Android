# W92 验收物 — 分享授权面闭环 + 测试面板归属 + CI 差集断根

> 基线 `main 719d0ba`（W91 批C tip）。本件与 `docs/handoff-20261205-wave92.md`、`docs/06-deferred-ledger.md` W92 段构成收尾三处；数字以三处相等为准。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未行使）。

## 一、判决总表

| # | 项 | 判定 | 证据 / 限定 |
|---|---|---|---|
| 1 | CI 差集断根 | ✅ 通过 | 补登记 W91 批C tip 前 `--check-runs unregistered=1 rc=1`；补后 `0 rc=0`；`gen-ci-runs` 三路径实测 |
| 2 | 测试面板归属 | ✅ 通过（口径限定） | fulltest 17 有结果 + 1 登记豁免；**差值已归属，覆盖仍缺**，不写成「已解决覆盖问题」 |
| 3 | ⓒ 五条改写 | ✅ 通过 | `w92-dispatch.md` §五 ⓒ 五条统一「显式结论 + 呈用户；销案/删覆盖不自动执行」，截止 W94 不变 |
| 4 | 分享授权面（代码） | ✅ 通过 | `SandboxShareTest` 8/8 绿；`grantRead` / `clipData` 恒 true 由 JVM 用例钉死 |
| 5 | 分享授权面（真机） | ⚠️ 部分 | chooser + ClipData content URI + GRANT_READ + 接收方保存页已取得；**接收方落盘字节未读回** |
| 6 | 多模型端点 | ⚠️ 部分 | 厂商节点 A 逐字、节点 B 非逐字（如实登记模型侧）；4B / 第三方端点不测 |
| 7 | MCP | ⛔ vacuous | 用户指令本波不测；仅理论推演（`usesCleartextTraffic=false` 未解、0 server） |
| 8 | 1M 满窗真压 | ⛔ 不适用 | R4 永久边界，档位闸 + RoundHeadGate 双阻断未解除 |
| 9 | 排除规则 | ✅ 通过 | 端点门禁 local `1525/1354/0 rc=0`、selftest GREEN、`Ran 61 tests OK` |

## 二、数字对账（三处一致）

| 指标 | W91 基线 | W92 终态 | 出处 |
|---|---|---|---|
| Kotlin `@Test` | 978 | **990** | `build.yml:231 EXPECTED_TESTS: '990'` + 全树 grep |
| Python unittest | 59 | **61** | `evidence/raw/w92/g6_python_unittest_w92.txt` |
| 全仓 main 行 | 40653 | **40680** / 42500 | `g2_arch_guard_w92.txt` G10 |
| feature-tools | 1317 | **1344** / 2600 | 同上 |
| feature-chat | 3482 | **3482** / 3520（余 38 不动） | 同上 |
| core-kernel | 242 | **242** / 450（测试源集不计 G10） | 同上 |
| 覆盖模块 | 16（+2 无测试） | **17 + 1 登记豁免** | `g4_fulltest_w92.txt` |
| 台账 | 216 / 53 / 153 / 10 | **216 / 53 / 153 / 10** | awk 实跑 |
| 段数 | 66 | **67** | `grep -c '^### W[0-9]\+ 段'` |
| `W92-` 行 | 0 | **0** | grep |
| G20 / G12 | 154 / 183 | **154 / 183** | `g2_arch_guard_w92.txt` |
| check-anchors | 48/40/40/0/8 | **49/41/41/0/8**（终态） | `check_anchors_w92.txt` |
| verify-all | 15/15 | **16/16**（W93 订正；W92 绿纸后到件已登记） | `--verify-all` |
| 端点门禁 | 1519/1354/0 | **1525（批A 时点）/ 1538（终态）** /1354/0 | `g0_secret_gate_w92.txt` + W93 终态复算 |
| CI 差集 | unregistered=1 | **unregistered=0 rc=0** | 本件 §一.1 |
| journal | 122/122 | **124/124 / 0 孤儿** | `journal_tail_w92.txt` |

## 三、四闸门 + DET 证据

| 闸 | 结果 | 证据文件 |
|---|---|---|
| g0 门禁默认态 | 三路 0 + 端点 local 1525/1354/0 + selftest GREEN | `g0_secret_gate_w92.txt` |
| g2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`、40680/42500 | `g2_arch_guard_w92.txt` |
| g2b arch-guard selftest | 本波未改 arch-guard 判据面 ⇒ 未重跑；W91 基线 32/32 | 交接 §六 如实登记 |
| g4 fulltest | **990/0/0/0**，17 有结果 + 1 豁免 | `g4_fulltest_w92.txt` |
| g6 Python unittest | **Ran 61 tests / OK** | `g6_python_unittest_w92.txt` |
| DET | 两次删包重建同 sha + 装机包拉回同值 | `det_w92.txt` |
| verify-manifests | 34 份 / 506 行 / ok=505 / selfref=1 / rc=0 | `verify_manifests_w92_final.txt`（3298 B / 40 行） |

## 四、真机判据（四态）

| 判据 | 判定 | 机器证据 |
|---|---|---|
| 分享 chooser 弹出 | ✅ | `topResumedActivity=android/com.android.internal.app.ChooserActivity` |
| ClipData 授权载体 | ✅ | `clip={text/plain {U(content)}}` + `flg=0x8080001`（含 FLAG_GRANT_READ_URI_PERMISSION） |
| 接收方读回 | ⚠️ | `com.coloros.filemanager/...ShareActivity` 保存页可见；最终落盘字节未读回 |
| 沙箱树 30 项 + 文件分享键 | ✅ | `uiautomator dump` + 设备侧 `run-as ls` |
| 端点 A（厂商 30B/TEXT）逐字 | ✅ | `w92 zulu`（1.8k in / 73 out，缓存 0） |
| 端点 B（厂商高代码档）回声 | ⚠️ | `This is the final answer` —— 模型侧指令遵循，非 app 缺陷 |
| 端点切换诊断 | ✅ | `empty_session char_floor_unmeasured` 弹窗可见 |
| journal 配对 | ✅ | 124 started / 124 settled / 0 孤儿 |
| deviceLogTail 脱敏 | ✅ | pre_send_gate PASS，仅提取判据行，非整段 logcat |

## 五、必红样本（判据确实会响）

| 判据 | 必红样本 | 实测 |
|---|---|---|
| 端点标识 | 新写正文含厂商名（`docs/w92-dispatch.md:3` 真实回灌） | `ENDPOINT_NAME_HIT` + rc=1 → redact 后 rc=0 |
| `--allow-new` 缺声明 | 不传 `--allow-new` 重建 | rc=2（实算新增 0） |
| `--allow-new` 不符 | 声明 1 / 实算 0 | rc=2 且**不写册** |
| `gen-ci-runs` 无匹配 | 排除当前 run 后 0 条 | rc=1（判据未行使不放行） |
| CI 差集 | 未登记 W91 批C tip | `UNREGISTERED_RUN` + rc=1 → 补登记后 rc=0 |
| 分享授权面 | 删 `clipData` 或 `grantRead` | `SandboxShareTest.specAlwaysGrantsReadAndCarriesClipData` 必红 |
| 测试面板 | 表外模块无 XML | warning 且列出模块名（本波元断言由 fulltest 输出验证） |

## 六、未行使 / 边界（不得写成通过）

- 停止三证未行使；MCP ⛔vacuous；1M R4 永久边界；4B / 第三方端点不测；接收方落盘字节未读回；VM 层 IO 语义（`delete` 父层刷新 / `forgetSubtree` / 折叠不重读盘）靠代码审读与 W91 判据，本波未独立重验。
- 行级留痕 ≠ 销账：本波 7 个历史方向行有 W92 注记，状态列零动，销账权在用户。
- CI 纯 `.md` 提交无 Build run 是 `paths-ignore` 既定口径，不是构建失败。

## 七、交外部审查团队的制品 + 边界

**制品（含）**：本验收物；`docs/handoff-20261205-wave92.md`；`docs/06-deferred-ledger.md` W92 段；`evidence/raw/w92/` 全部件；`docs/w92-dispatch.md`；`scripts/gen-ci-runs.py` / `scripts/test-module-exemptions.txt` / `scripts/check_endpoint_names.py` / `scripts/fulltest.sh` / 测试 diff；`build.yml` diff；功能面 Kotlin diff。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。
