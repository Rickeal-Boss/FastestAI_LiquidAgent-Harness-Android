# W98 验收物 — 过渡修复波（大改之前）

> 基线 `main e80514f` → 交付锚 `49dd550`（批I）→ tip `58d9183`（批J 纯 .md 回填）。
> 验收人：主理人（祁研深）｜日期：2026-12-06｜判定四态 ✅/⚠️/⛔/⛔vacuous。

## 步 1 · 判据纠偏（W97 P1-1 定性）

| # | 验收项 | 期望 | 实测 | 判定 |
|---|---|---|---|---|
| 1.1 | `cache=reuse` 措辞清零 | 全树 0 | `grep -c 'cache=reuse'` = 0（仅历史注释留痕） | ✅ |
| 1.2 | `cache=intent` 意图位账行 | PROBE_FORMS 在册 | `DiagnosticLogSink.kt:184` 在册；`w55` rc=0 | ✅ |
| 1.3 | cold reason 两码 | `flag_off` / `usage_unobserved` | `EngineBackedSummarizer` 两分支 + 两具名用例 | ✅ |
| 1.4 | ③④ 永久 `NOT WIRED` 且不设码 | KDoc 明写 + 无对应 reason 码 | `RemoteEndpoint` / `EngineBackedSummarizer` KDoc 逐字；`CacheSkipReason` 仅 2 值 | ✅ |
| 1.5 | `ContextBudget` 接线级回归 | 端点声明 + 未观测 usage 必恒冷 | `endpointDeclaredButUsageUnobservedStaysCold`；必红变异 FAILED | ✅ |
| 1.6 | `ContextBudget` 守 400 | ≤400 | **398**（合并 `observeCompressedPrefix` 腾 8 行） | ✅ |
| 1.7 | `buildInstruction(focus)` 转义+上限 | C0 剔除 + 200 截断 | `:119-131` `MAX_FOCUS_CHARS=200` | ✅ |

## 步 2 · 隐私门（P0）

| # | 验收项 | 期望 | 实测 | 判定 |
|---|---|---|---|---|
| 2.1 | g6 证据件 redact | 本机用户目录形态 0 | `<workspace>`；`MANIFEST_w96` 10 rows rc=0 | ✅ |
| 2.2 | 3b-ext 双分隔符（本地） | 第十一态三探针 + 正控 | 11a HIT / 11b MISS / 11c MISS；loose 正控 HIT；字节数 30/15/27 | ✅ |
| 2.3 | 3b-ext 双分隔符（CI） | 与本地逐字 SAME | `PATH/DBLSEP/UNC/MNT/USR` 五条 **SAME** | ✅ |
| 2.4 | 本地闸门链补三条 | AGENTS §三 | `w55` / `w46` / `verify-manifests` 三条 + 两条硬纪律 | ✅ |
| 2.5 | 3b-ext 全扫 | rc=0 | `OK no sensitive leak in tracked / untracked / ignored sweeps` | ✅ |

## 步 3 · 守卫与判据

| # | 验收项 | 期望 | 实测 | 判定 |
|---|---|---|---|---|
| 3.1 | carrier 常驻校验 | NO_IDS 不再短路 | `OK standing:` + `OK NO_IDS` 两行；W95 冻结段仍 rc=0 | ✅ |
| 3.2 | carrier 必红两支 | rc=2 / rc=1 | carrier 缺失 rc=2；行内击穿 rc=1；还原零 diff | ✅ |
| 3.3 | 第十一态 11b 非空转 | 正控成立 | loose `[\\/]+` 形态必 HIT | ✅ |
| 3.4 | `w55` 认领基线 | 19 = 实算 | 19 认领 / 14 现场渲染 / 11 反向哨兵 rc=0 | ✅ |
| 3.5 | `@Test` 对账 | 1002 = EXPECTED_TESTS | 1002；`build.yml:241` `'1002'` | ✅ |
| 3.6 | fulltest | 1002/0/0/0 | 1002/0/0/0（19 模块 + 1 豁免） | ✅ |
| 3.7 | arch-guard | PASS 27/1/0/0 | PASS ok=27 vacuous=1 violation=0 fault=0；40867/42500 | ✅ |
| 3.8 | arch-guard-selftest | 37/37 | **37/37 PASS（301s）rc=0**；`w46 --selftest` 全量 GREEN rc=0（含第十一态） | ✅ |
| 3.9 | 文档路径漂移 | 2 处订正 | `01-architecture.md` 2972 + `core-agent-loop/src/…` | ✅ |

## 步 4 · 真机（Android 13 有线 adb）

| # | 验收项 | 期望 | 实测 | 判定 |
|---|---|---|---|---|
| 4.1 | 安装 | Success | `pm install-commit` Success（69,303,728 B） | ✅ |
| 4.2 | tools=0 run | settled 无崩溃 | `activeMs=3494 tools=0 cancelled=false` | ✅ |
| 4.3 | tools=2 run | settled 无崩溃 | `activeMs=6512 tools=2 cancelled=false` | ✅ |
| 4.4 | 前缀账 | `changed=none` / `HISTORY→none` | 逐行可见；`cached=…(cumulative)` 递增 | ✅ |
| 4.5 | 自动压缩 | `below_trigger` 正确 | `auto_compact=noop reason=below_trigger` | ✅ |
| 4.6 | L2 `summary cache=` | 真机触发 | **0 条**（1M 档 + 工具截断，峰值 ~3k token） | ⛔vacuous |
| 4.7 | 内核级 400 自愈 | device 账行 | 0 条（未触发 ≠ 通过） | ⛔vacuous |
| 4.8 | MCP | 端到端 | 用户明示本波不测 | ⛔vacuous |
| 4.9 | DET | 双跑比 sha + 装机拉回 | 三次 sha 逐字节相同 `53613b85…` / 68,610,218 B | ✅ |
| 4.10 | 脱敏回灌 | 0 泄漏 | 仅固定形态账行；截图/整段 logcat/凭据/端点标识零回灌 | ✅ |

## 步 5 · 证据链

| # | 验收项 | 期望 | 实测 | 判定 |
|---|---|---|---|---|
| 5.1 | verify-manifests | rc=0 | **40 / 562 / 561 OK / selfref=1 / bad=0 / rc=0** | ✅ |
| 5.2 | check-anchors --verify-all | 45/45 | scanned=56 checked=45 ok=45 mismatches=0 empty=11 | ✅ |
| 5.3 | register_late_anchor --verify-all | 33/33 | all rows=33 ok=33 bad=0 rc=0 | ✅ |
| 5.4 | W97 终态绿纸四件 | 补齐 | `verify_manifests_w97_final` / `check_anchors_w97` / `ci_runs_w97` / MANIFEST 7 rows | ✅ |
| 5.5 | 四闸门纸身份句 | head + dirty | g1 `head = 10a5588…` `dirty = no` | ✅ |
| 5.6 | 台账 | 216/53/153/10 段 73 | awk 实跑一致；零 W98 复合编号行 | ✅ |

## 步 6 · CI（公开 API 四字段）

| run id | workflow | status / conclusion / event | head | 归属 |
|---|---|---|---|---|
| `47631170933` | Secret scan | completed / success / push | `e80514f` | W97 批F tip（本波补表） |
| `47650314944` | Build | completed / success / push | `49dd550` | **W98 交付锚（批I）** |
| `47650314934` | Secret scan | completed / success / push | `49dd550` | **W98 交付锚（批I）** |

五 job 全 success：Assemble Debug (JDK 21) / Unit tests / Arch guard (28 guards + mutation selftest) / Secret scan (gitleaks + trufflehog) / Lint (baseline gate)。

## 结论

**四态汇总**：✅ 26 项 / ⚠️ 0 项 / ⛔vacuous 3 项（L2 真机、400 自愈、MCP）/ 零 ⛔ 功能失败。

**未决项**：大改波路线项见派单卡 §四（本波零未决）。

**边界**：零销账（销账权在用户）；上限零动；默认 fail-closed 零行为变更；MCP ⛔vacuous；1M R4 永久边界。