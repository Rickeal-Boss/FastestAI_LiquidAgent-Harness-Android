# W93 验收物 — W9-08 内核级 400 自愈 + W92 遗留 2 P1 / 5 P2 随批

> 基线 `main 668d06d`（W92 批E tip）。本件与 `docs/handoff-20261205-wave93.md`、`docs/06-deferred-ledger.md` W93 段构成收尾三处；**数字以三处相等为准，且以当波机器输出为锚**（W93 契约 ⑯）。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未行使）。

## 一、判决总表

| # | 项 | 判定 | 证据 / 限定 |
|---|---|---|---|
| 1 | W9-08 内核级 400 自愈（代码面） | ✅ 通过（JVM 判据） | `GenerationRoundOverflowRecoveryTest` 5/5；`overflow_forced_compress` 可机读账行 |
| 2 | W9-08 真机构造成因 | ⚠️ 未行使 | 真实 400 需「provider 真实窗口 < 请求」；现役免费端点声明与真实窗口同量级，构造输入受 IME 成本限制。不冒充通过（交接 §四.1） |
| 3 | 分享授权位不可覆盖 | ✅ 通过 | `SandboxShareAuth` 常量 + 三个必填参数；改常量为 false ⇒ 授权面用例必红（非恒真式） |
| 4 | 分享字节级闭环（W92 未闭终点） | ✅ 通过 | 源 `output.txt` sha256 == 落盘 `/sdcard/Download/…/output.txt` sha256（9 B） |
| 5 | CI 差集口径收紧 | ✅ 通过 | 散文提及的 run id 判 `UNREGISTERED_RUN`；表内登记行 / 台账 late_anchor 行才算登记；grep rc≥2 显式故障 |
| 6 | `gen-ci-runs` 窗口判据 | ✅ 通过 | 空匹配区分「窗口不足」与「确实无 run」（3 条端到端用例） |
| 7 | arch-guard 抬头内置脱敏 | ✅ 通过 | 原始输出第 2 行恒 `root = <workspace>`；selftest 32/32 重跑 |
| 8 | W92 三处数字订正 | ✅ 通过 | 交接 §五/§六 `34/506/505`、验收物 `16/16`；W93 契约 ⑯ 固化 |
| 9 | W92 ⓓ 措辞收回用户单点 | ✅ 通过（措辞层） | 台账 W5-02 行 + 交接 §九 + 派单卡 §四；状态列零动 |
| 10 | 批E tip run / 批D Build run 补登记 | ✅ 通过 | §七 两行；`--check-runs` 差集归零 |
| 11 | MCP | ⛔ vacuous | 用户指令本波不测；仅理论推演（`usesCleartextTraffic=false` 未解、0 server） |
| 12 | 1M 满窗真压 | ⛔ 不适用 | R4 永久边界，档位闸 + RoundHeadGate 双阻断未解除 |
| 13 | ③ 文件添加到对话框 | ⛔ 未做（顺延） | 行数预算裁决（`feature-chat` 余 38）；W94 |
| 14 | 交付锚双绿 | ✅ 通过 | `fe708cf`：Build `47503921635`（五 job）+ Secret `47503921583` 双 success |

## 二、数字对账（三处一致）

| 指标 | W92 基线 | W93 终态 | 出处 |
|---|---|---|---|
| Kotlin `@Test` | 990 | **995** | `build.yml EXPECTED_TESTS: '995'` + 全树严格行首实扫 995 |
| Python unittest | 61 | **72** | `g6_python_unittest_w93.txt`（Ran 72 / OK） |
| 全仓 main 行 | 40680 | **40695** / 42500 | `g2_arch_guard_w93.txt` G10 |
| core-agent | 6469 | **6470** / 6500（余 30） | 同上 |
| feature-tools | 1344 | **1354** / 2600 | 同上 |
| feature-chat | 3482 | **3482** / 3520（余 38，本波不动） | 同上 |
| 覆盖模块 | 17 + 1 豁免 | **17 + 1 登记豁免** | `g4_fulltest_w93.txt` |
| 台账 | 216 / 53 / 153 / 10 | **216 / 53 / 153 / 10** | awk 实跑 |
| 段数 | 67 | **68** | `grep -c '^### W[0-9]\+ 段'` |
| `W93-` 行 | 0 | **0** | grep |
| G20 / G12 | 154 / 183 | **154 / 183** | `g2_arch_guard_w93.txt` |
| check-anchors | 49/41/41/0/8 | **50/42/42/0/8**（终态） | `check_anchors_w93.txt` |
| verify-all | 16/16 | **20/20** | `--verify-all` |
| verify-manifests | 34/506/505 | **35/515/514** | `verify_manifests_w93_final.txt` |
| 端点门禁 | 1525（批A）/1538（W92 终态） | **tracked 1539 / local 1555**（批A 时点 1538/1546，双标注） | `g0_secret_gate_w93.txt` |
| CI 差集 | unregistered=0 | **批A/B 内 4 条 run 未登记被抓红 → 本批补登记 → 归零** | §七（两项 failure 如实登记，不写「一次双绿」） |
| journal | 124/124 | **125/125 / 0 孤儿** | `journal_tail_w93.txt` |

## 三、四闸门 + DET 证据

| 闸 | 结果 | 证据文件 |
|---|---|---|
| g0 门禁默认态 | 3b-ext 三路全 0 + 端点 tracked 1539 / local 1555 / 1354 / 0 rc=0（批A 时点 1538/1546） + 端点 selftest GREEN | `g0_secret_gate_w93.txt` |
| g2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`、40695/42500 | `g2_arch_guard_w93.txt` |
| g2b arch-guard selftest | **32/32 PASS**（283s） | `g2b_arch_guard_selftest_w93.txt` |
| g4 fulltest | **995/0/0/0**，17 有结果 + 1 豁免 | `g4_fulltest_w93.txt` |
| g6 Python unittest | **Ran 72 / OK** | `g6_python_unittest_w93.txt` |
| DET | 两次「真 clean」构建同 sha `f1c23e79…` / 68,593,002 B + 装机包拉回同值 | `det_w93.txt` |
| verify-manifests | 35 份 / 515 行 / ok=514 / selfref=1 / rc=0 | `verify_manifests_w93_final.txt`（3183 B / 37 行） |

## 四、真机判据（四态）

| 判据 | 判定 | 机器证据 |
|---|---|---|
| 装 DET clean 包 + 数据保留 | ✅ | `lastUpdateTime` 本波构建时点；`endpoints.json` / `secrets/` 在 |
| 单模型回声逐字 | ✅ | `w93echo`（1.8k in / 140 out，上下文条 1.9K/27.9K） |
| 分享 chooser + ClipData + GRANT_READ | ✅ | `SEND typ=text/plain flg=0x8080001 clip={text/plain {U(content)}}` |
| 接收方落盘字节 sha256 | ✅ | 源 == 落盘（`5163fa5e…`，9 B） |
| W9-08 真机 400 自愈 | ⚠️ | 未行使（构造成本不可控，见 §一.2） |
| journal 配对 | ✅ | 125 started / 125 settled / 0 孤儿 |
| deviceLogTail 脱敏 | ✅ | 仅判据行；本机路径 / 端点标识 / 截图零回灌 |

## 五、必红样本（判据确实会响）

| 判据 | 必红样本 | 实测 |
|---|---|---|
| 400 自愈 | 删「强制压缩」调用 | 第二次请求不存在 / 字符不变 ⇒ 第 1 条用例必红 |
| 自愈只一次 | 连两次 400 仍重发 | 第三次请求出现 ⇒ 第 4 条必红 |
| 叠加禁令 | 先 `TextDelta` 再 400 | `generateCount` 变 2 ⇒ 第 3 条必红 |
| 不可压 | 单条不可切 USER | 出现 `Retrying` ⇒ 第 2 条必红 |
| 估算远低预算 | 旧公式（只按预算 ×0.6） | 目标 > 估算 ⇒ 不压缩、`generateCount==1` ⇒ 第 5 条必红 |
| 授权位 | `SandboxShareAuth.GRANT_READ = false` | 授权面用例必红 |
| 差集登记 | 散文提及 run id | `UNREGISTERED_RUN` + rc=1（W93 实测抓到批D Build 未进表） |
| `gen-ci-runs` 窗口 | 取回 100 / 全量 364 且无匹配 | rc=1 且文案为「API 窗口不足」 |
| arch-guard 抬头 | 改回 `root = $ROOT` | 原始输出含本机路径 ⇒ 3b-ext 必红 |

## 六、未行使 / 边界（不得写成通过）

- W9-08 真机构造成因未行使；停止三证未行使；MCP ⛔vacuous；1M R4 永久边界；4B / 第三方端点不测。
- W5-02 性质未改判（建议改判、待用户字面）；行级留痕 ≠ 销账（本波零销账）。
- dispatch 的 Secret scan 结论不作验收依据（已知行为差异，文档级降级）。
- ③ 未做（行数预算），W94。
- `W6-08` 台账行 8 字段/9 pipe 为**历史既有形态**（HEAD 即如此），本波未动；记录以免下一波误判为本波引入。
- CI 纯 `.md` 提交无 Build run 是 `paths-ignore` 既定口径，不是构建失败。

## 七、交外部审查团队的制品 + 边界

**制品（含）**：本验收物；`docs/handoff-20261205-wave93.md`；`docs/06-deferred-ledger.md` W93 段；`evidence/raw/w93/` 全部件；`docs/w93-dispatch.md`；`scripts/gen-ci-runs.py` / `scripts/register_late_anchor.py` / `scripts/arch-guard.sh`（抬头段）/ `scripts/tests/test_gen_ci_runs.py` / 差集口径用例；`build.yml` diff；功能面 Kotlin diff（`ContextBudget` / `GenerationRound` / `SandboxShare` + 新测试）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。
