#!/usr/bin/env bash
# =============================================================================
# arch-guard-selftest.sh — 架构守卫的「变异自证」（mutation self-proof）
#
# 为什么必须有这个脚本：
#   `arch-guard.sh` exit 0 只证明「它没报错」，不证明「它还会报错」。守卫最危险的
#   失效形态不是崩溃，而是**永远绿**：目录被改名、正则写坏、判据钉错位置，输出都是
#   一片 OK。旧仓 93 个 case 跑了 52 分钟，等于没人跑 —— 所以本脚本的第一设计目标
#   是**快到会被跑**，第二目标才是覆盖。
#
# 判据（每个 case 都要三条同时成立，缺一即 FAIL）：
#   ① 变异真的注入了（注入点不存在 ⇒ 变异未生效，判 FAIL，不判「跳过」）；
#   ② 目标守卫从 OK 变成 VIOLATION/SELF_FAULT（红）；
#   ③ 该守卫的**输出区段里出现本次注入的证据**（文件:行 或 注入的行内容）。
#      ⚠️ ③ 是必须的：只看「ID 变红」无法区分「红的正是这次变异」和「它本来就红」。
#      本仓在 8186db9 时点 G1/G6/G11/G16/G18 在真实树上就是红的（树正在被并行修），
#      没有 ③ 的话这些 case 会变成恒真的装饰。
#      Verified as of 2026-10-30（baeb574 之后）：真实树 24 条全绿，但这不改变 ③ 的
#      必要性 —— 守卫「今天红」只是巧合证据，「注入后必须红」才是判据。
#
# -----------------------------------------------------------------------------
# 与 docs/02-roadmap.md §5.2 纪律 5 的关系
# -----------------------------------------------------------------------------
#   「每条守卫必须有 selftest case，且 selftest 要包含变异自证」——本脚本就是它。
#   本脚本判的是「守卫会不会红」，**不判「树合不合规」**：后者由 arch-guard.sh 本体
#   判（CI 里两条串行跑）。所以真实树当前有存量违规时，本脚本照样应当全绿 —— 那
#   恰好证明守卫的灵敏度独立于树的现状。
#
# -----------------------------------------------------------------------------
# 两种执行模式
# -----------------------------------------------------------------------------
#   --batch（默认）  一次性把全部变异注入同一棵树，跑 **1 次** arch-guard，再逐条
#                    断言「该守卫的区段里有本次注入的证据」。变异之间互不干扰（每
#                    个变异落在不同文件/不同守卫的判据域），证据串按守卫区段隔离，
#                    归因强度与逐条跑等价，但耗时是 1/N。
#                    理由：本仓在 Windows/Git Bash 上一次 arch-guard 实测 50~220s
#                    （进程创建开销），24 条逐条跑 = 20 分钟起步 ⇒ 必然没人跑。
#   --per-case      每条变异一棵独立临时树 + 一次 arch-guard（24 次）。最严格，适合
#                    夜间/本地深度验证。CI 用默认 batch。
#
#   其他参数：
#     --only ID[,ID...]  只跑指定 case（本地调试用，例：--only G15b,G9）
#     --keep             保留临时树（排查证据串不匹配时用，会打印路径）
#     --list             列出全部 case 后退出
#
# -----------------------------------------------------------------------------
# 实现纪律
# -----------------------------------------------------------------------------
#   * set -uo pipefail：本仓已踩过「管道把 grep 的 rc=2 洗成 1」的坑，故**不**用 -e，
#     所有判定显式看返回值；管道一律先落盘再判。
#   * 副本用 tar 管道（排除 build/.gradle/.git/.kotlin），实测 0.6s/份；`cp -a` 在
#     Git Bash 上要 3s/份。
#   * arch-guard.sh 自己会 cd 到脚本上一级，所以副本里 `bash scripts/arch-guard.sh`
#     即可，不依赖调用方 cwd。
#   * 只用 bash + grep + awk + find + sed + tar，runner 上都有。
#
# 退出码：0 = 全部 case PASS；1 = 有 FAIL；2 = 环境/前置不满足（副本建不起来等）
# =============================================================================
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO="$(cd "$SCRIPT_DIR/.." && pwd)"
GUARD="scripts/arch-guard.sh"
APP_MANIFEST="app/src/main/AndroidManifest.xml"
LINT_BASELINE="app/lint-baseline.xml"
# W95：AgentRunner 门面随 loop/ 拆出 :core-agent-loop（G12 上限 200 行与文件同一份资产）。
AGENT_RUNNER="core-agent-loop/src/main/java/com/rickeal/liquidharness/core/agent/AgentRunner.kt"
# W6：挂账单一台账。G20 的判据域 = 「handoff 里的 ID」×「台账」，
# 副本里缺这个文件时 G20 会 SELF_FAULT ⇒ 自证无法归因，故 preflight 必须前置断言它存在。
LEDGER="docs/06-deferred-ledger.md"

MODE="batch"
KEEP=0
ONLY=""
LIST_ONLY=0
while [ $# -gt 0 ]; do
  case "$1" in
    --per-case) MODE="per-case"; shift ;;
    --batch)    MODE="batch"; shift ;;
    --only)     ONLY="${2:-}"; shift 2 ;;
    --only=*)   ONLY="${1#--only=}"; shift ;;
    --keep)     KEEP=1; shift ;;
    --list)     LIST_ONLY=1; shift ;;
    -h|--help)  sed -n '2,60p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "arch-guard-selftest: 未知参数 $1（--per-case / --batch / --only / --keep / --list）" >&2; exit 2 ;;
  esac
done

START_EPOCH="$(date +%s)"
# W74（外审 P2-3）：W73 的裁 6 声称 g2/g3/g4 都有 HEAD/UTC 头，实际 g3 纸内没有。
# 副本树无 .git ⇒ 同样如实标 <non-git-tree>，不伪造。
SELFTEST_GITDIR="$(git -C "$REPO" rev-parse --git-dir 2>/dev/null || true)"
if [ "$SELFTEST_GITDIR" = ".git" ]; then
  SELFTEST_HEAD="$(git -C "$REPO" rev-parse HEAD 2>/dev/null || echo '<unknown>')"
else
  SELFTEST_HEAD="<non-git-tree>"
fi
echo "arch-guard-selftest: head = $SELFTEST_HEAD  at = $(date -u +%Y-%m-%dT%H:%M:%SZ)"

# =============================================================================
# case 表：id|一句话说明|变异函数|期望证据（空 = 由变异函数动态写入 $EV_DIR/<id>）
#
# 覆盖口径 = arch-guard.sh 实际产出的**全部 28 个 ID**：
#   G1 G1b G2 G3 G4a G4b G5a G5b G6 G7 G8 G9 G10 G11 G12 G13 G14 G15a G15b G15c
#   G16 G17 G18 G19 G20 G21 G22 G23
#   （G1/G4/G5/G15 各拆了 a/b/c 子判据 —— 子判据是独立的断言，必须各自自证，
#     否则拆出来的那一半会变成没人看的分支。故「G 编号」数 ≠ 判据数。）
#   ⚠️ G15c 有**两条 case**（同一 ID，两种变异形态）：① 把 allowBackup 改成 true；
#      ② 删掉 dataExtractionRules 属性（W2 外审 §四.1 加的「排除面」那一半）。
#   ⚠️ G10 也有**两条 case**（同一 ID）：① 400 行的超限文件；② W6-08 的**缺尾换行**
#      301 行文件 —— 后者证明「行数口径是 awk NR 而不是 wc -l」，用旧口径会数成 300 不判红。
#      W117 曾另加**独立控制树**（不占本表计数，cap4 先例）：给 LiquidBottomTabs.kt
#      追加行 ⇒ G10 例外 cap（1012）超限必红。W2U-2 拆分落地（W127 A 线）后例外已摘除，
#      该控件改写为「拆分后 LiquidBottomTabs.kt 超 600 必红（无例外放行）」——判据从
#      「cap 超限」换为「无例外直红」，见 run_g10_exc_control。
#   ⚠️ **G21（空转棘轮）不在本表**：它的变异是「把某个守卫的扫描目标清空」，而 batch
#      树里 G1b 的变异是「注入违规」，两者作用在同一目录会互相抹掉。它的自证在文件
#      末尾的「VACUOUS 机制自证」段（独立一棵树 + 一次 guard 跑），判据是
#      「G1b 转 VACUOUS」+「G21 因空转超基线判红」两条。
# =============================================================================
CASES=(
  "G1|网络栈收口：core-model 里 import okhttp3（只许在 core-net）|m_g1|__SelftestG1.kt:3:import okhttp3.OkHttpClient"
  "G1b|传输层不认识供应商：core-net 引用 core.engine|m_g1b|__SelftestG1b.kt:3:import com.rickeal.liquidharness.core.engine.LlmEngine"
  "G2|禁进程执行：core-model 里 Runtime.getRuntime()|m_g2|__SelftestG2.kt:3:val selftestProc = Runtime.getRuntime()"
  "G3|禁动态代码加载：core-model 里 DexClassLoader|m_g3|__SelftestG3.kt:3:val selftestLoader = DexClassLoader("
  "G4a|禁依赖黑名单(.kts)：core-model 加 retrofit 依赖|m_g4a|retrofit2:retrofit"
  "G4b|禁依赖黑名单(toml)：版本目录加 retrofit 条目|m_g4b|retrofit = \"2.11.0\""
  "G5a|禁 jitpack：settings 里加 jitpack 仓库|m_g5a|jitpack.io"
  # W201：G5b 判据改行首形态（注释免疫）后，失败消息携带新正则前缀，证据串同步。
  # W205（报告2 P3-3）：注释化（而非删行）也必须红 —— 行首锚对 `// ` 前缀行不命中。
  # ⚠️ comment 变异必须排在对应 drop 变异**之前**：batch 同树，drop 先跑会把行删掉，
  # comment 就找不到注入点；comment 先跑，drop 的 ERE 仍匹配已注释的行并删掉，两 case
  # 共享同一红证据串。逐条模式（--only）下一 case 一棵树，注释化形态独立成立。
  "G5b|仓库收口声明：repositoriesMode 行注释化（行首锚不中必红）|m_g5b_comment|缺少必需声明：^[[:space:]]*repositoriesMode"
  "G5b|仓库收口声明：删掉 repositoriesMode.FAIL_ON_PROJECT_REPOS|m_g5b|缺少必需声明：^[[:space:]]*repositoriesMode"
  "G6|模块边界：core-model 依赖 :core-net（禁止边）|m_g6|core-model/build.gradle.kts -> :core-net"
  # W94（ⓒ 到期收口）：W89 补入的三条新禁边此前无 selftest 回归 case —— 若有人误删
  # FORBIDDEN_EDGES 里的 core-log / core-kernel / core-context 反向边，旧 selftest 不会变红。
  # 三条各造一条变异，预期证据串取守卫 details 的「$f -> :$dep」形态（各模块/依赖互异，batch 不撞）。
  "G6|模块边界：core-model 依赖 :core-log（W89 补禁边）|m_g6_model_log|core-model/build.gradle.kts -> :core-log"
  "G6|模块边界：core-kernel 依赖 :core-log（W89 补禁边）|m_g6_kernel_log|core-kernel/build.gradle.kts -> :core-log"
  "G6|模块边界：core-log 依赖 :core-kernel（W89 补禁边）|m_g6_log_kernel|core-log/build.gradle.kts -> :core-kernel"
  # W96（报告①P2-4 / ③P2-3）：W95 新增的两条回环禁边此前只在一次性 mutation_w95.txt，
  #   未入回归表 —— 若有人误删 FORBIDDEN_EDGES 里的 core-agent↛core-agent-loop /
  #   core-data↛core-chat-state 两行，旧 selftest 照样全绿。各造一条变异入表，
  #   证据串取守卫 details 的「$f -> :$dep」形态（与 mutation_w95.txt 实测一致）。
  "G6|模块边界：core-agent 依赖 :core-agent-loop（W95 回环禁边）|m_g6_agent_loop|core-agent/build.gradle.kts -> :core-agent-loop"
  "G6|模块边界：core-data 依赖 :core-chat-state（W95 回环禁边）|m_g6_data_chat_state|core-data/build.gradle.kts -> :core-chat-state"
  # W205（报告1 P3-2）：core-agent-run ↛ core-context 禁边（随本波摘除
  # testImplementation :core-context 落地）；module|dep 对与既有六条 G6 变异互异（batch 同树不撞）。
  "G6|模块边界：core-agent-run 依赖 :core-context（W205 禁边）|m_g6_agent_run_context|core-agent-run/build.gradle.kts -> :core-context"
  "G7|设计系统零业务：core-design 引用 core.model|m_g7|__SelftestG7.kt:3:import com.rickeal.liquidharness.core.model.GenerationRequest"
  # W89（外审 P1-1）：G7 扩面第二态 —— 违规注入 :core-design-liquid 必红。
  "G7|设计系统零业务：core-design-liquid 引用 core.agent|m_g7_liquid|__SelftestG7Liquid.kt:3:import com.rickeal.liquidharness.core.agent.AgentRunner"
  "G8|契约层纯 Kotlin：core-model 里 import android.content|m_g8|__SelftestG8.kt:3:import android.content.Context"
  # ⚠️ G9 的证据串里含**模块总数 + 1**。W5 加 :core-kernel 时这里写死的 `13` 立刻过期，
  #    以「判红了但证据串不匹配」的形式失败（守卫没错，是夹具的数字漂了）。
  #    现在改成由 m_g9 现算（`ev G9 "settings include = $n"`），静态串只留前缀兜底 ——
  #    凡是「随代码规模变化」的数字，一律现算，不写死。原注释保留在这里当事故记录：
  #    那**不是**守卫失效，是自证夹具没跟上模块数。改完务必真跑一次本脚本。
  "G9|模块数一致：settings 多一个 include(:ghost-module)|m_g9|settings include ="
  # W107：G9 的第 8 项扫描面「LINE_CAPS 覆盖」自证 —— 删掉新模块的行数预算行必红。
  # ⚠️ 本 case 走**独立树**（run_linecap_control），不进 batch：该变异让 G9 走 details
  #    早返回分支（detail 非空 ⇒ 不打印计数行），与上一条「settings include = N」的
  #    证据串互斥（同一 G9 输出区段只能留一条）。与 G15c / G10 cap 系列同型处理。
  "G9|模块数一致：LINE_CAPS 缺 core-chat-history 行（行数闸门失明）|m_g9_linecap|LINE_CAPS 缺 core-chat-history 行"
  # W108：第 9 项扫描面「LINE_CAPS 值 ↔ 架构预算表对账」—— 单边抬高 cap 必红。
  # ⚠️ 独立树（run_linecap_value_control）：G9 details 早返回 ⇒ 与前两条 G9 的证据串互斥。
  "G9|模块数一致：预算表单边抬高 core-chat-history cap（600→6000）必红|m_g9_linecap_value|LINE_CAPS 值与架构预算表不一致：core-chat-history"
  # W109：第 10 项扫描面「caps 审阅基线锚」—— 双载体静默同改必红（第三锚）。
  # 历史缺口（外审 D3 独立复现）：LINE_CAPS 与预算表同时 600→6000，W108 第 9 面
  # 全绿（两表一致 ≠ 值经审阅）⇒ 本 case 钉「三载体同改」的第三锚。
  # ⚠️ 独立树（run_caps_d3_control）：G9 details 早返回 ⇒ 与前三条 G9 证据串互斥。
  "G9|模块数一致：LINE_CAPS 与预算表双载体同改 6000 但基线不动必红|m_g9_caps_d3|LINE_CAPS 哈希与 caps 审阅基线不一致"
  # W109：第 10 面 fail-closed —— 删 caps 审阅基线 ⇒ SELF_FAULT（不是 VACUOUS 绿）。
  "G9|模块数一致：caps 审阅基线缺失 ⇒ SELF_FAULT（fail-closed）|m_g9_caps_missing|caps 审阅基线"
  "G10|行数闸门：core-model 放一个 400 行文件（上限 300）|m_g10|__SelftestG10.kt = 400 行 > 单文件上限 300"
  # G10b（W6-08）：**缺尾换行的末行必须计入行数**。
  #   变异造 301 行内容、且**末行不带结尾换行**。旧实现（`wc -l` 数换行符）会数成 300
  #   ⇒「300 > 300」不成立 ⇒ 守卫不红 ⇒ 本 case FAIL。⇒ 本 case 的语义就是
  #   「证明行数口径是 `awk 'END{print NR}'`（`count_lines`）而不是 `wc -l`」。
  # ⚠️ ID 列必须写 **G10**（不是 G10b）：assert_case / guard_state 按 `[ID]` 找输出区段，
  #    G10b 只是同一条守卫里的第二个变异形态（G15c 双形态的先例）。
  #    因此两条 case 的证据串都在本表静态登记，m_g10 也不再调 `ev`（否则 EV_DIR/G10
  #    会被后注入的形态覆盖，两条 case 互相污染 —— 见 m_g10 上方注释）。
  "G10|行数闸门：缺尾换行的末行必须计入（301 行内容；旧 wc -l 数成 300）|m_g10b|__SelftestG10b.kt = 301 行 > 单文件上限 300"
  # W102：冻结值对账 —— 主值 49999 不动、只把裁决件终态句改回旧值 43500。
  # 证据串取新判据 detail 的前半（与主值无关），避免将来上限再变时该串过期。
  "G10|冻结值对账：护栏条文写回 43500 必红（主值仍是 49999）|m_g10_cap|冻结值对账：「冻结在 43500」≠ 主值"
  # W102：护栏 2 是**另一种句式**（「实测若 < N」）。W101 的真实缺陷同时落在这两行里，
  # 只覆盖「冻结在」会漏掉一半 —— 本 case 把它变成回归项。
  "G10|冻结值对账：不结转护栏写回 43500 必红（第二种句式）|m_g10_cap2|冻结值对账：「实测若 < 43500」≠ 主值"
  # W103（外审 P3-1）：第三种句式「合计上限 ≈ N」落点 = 架构主表（docs/01-architecture.md，
  # 全仓唯一处）。前两条 case 只钉「冻结在」「实测若 <」—— 有人改坏第三句式正则时它们不会红。
  "G10|冻结值对账：架构主表写回 43 500 必红（第三种句式）|m_g10_cap3|冻结值对账：「合计上限 ≈ 43 500」≠ 主值"
  # W104（P2①）：第四种形态 —— 终态句式**整行删除**（文件仍在）。与 cap3 同落点，
  # batch 同树会互相抹掉证据，故本 case 走独立树（见 run_cap4_control），此处登记计数与证据串。
  "G10|冻结值对账：架构主表终态句式整行删除必红（载体缺失，文件仍在）|m_g10_cap4|冻结值对账：载体「docs/01-architecture.md」缺失终态句式"
  "G11|方法体积：core-model 放一个 130 行方法（上限 120）|m_g11|__SelftestG11.kt:3  selftestBig() = 130 行"
  # W99 续波 P0（G11 形态盲区）：旧正则只认裸 fun，带修饰符的方法整类漏扫 ⇒ 三条必红变异。
  # 第四条是裸 fun 正控：证明形态扩面没有改坏原路径。证据串静态登记（多 G11 case 共用区段，
  # 不调 ev，理由见 m_g11 上方）。
  "G11|形态盲区：private fun 180 行必红（旧裸 fun 正则漏扫）|m_g11_private|__SelftestG11Private.kt:3  selftestPrivateBig() = 180 行"
  "G11|形态盲区：suspend private fun 180 行必红|m_g11_suspend|__SelftestG11Suspend.kt:3  selftestSuspendBig() = 180 行"
  "G11|形态盲区：override fun 180 行必红|m_g11_override|__SelftestG11Override.kt:3  selftestOverrideBig() = 180 行"
  "G11|形态盲区正控：裸 fun 180 行仍必红（原路径未回退）|m_g11_bare|__SelftestG11Bare.kt:3  selftestBareBig() = 180 行"
  # W101：G11 例外键唯一性 —— 给已豁免方法追加同名重载，cap 表不得再放行
  # （审查线实测的洞：`ChatInputBar(extra: Int)` 130 行曾骗过「文件+方法名」键）。
  "G11|例外键唯一：已豁免方法追加同名重载必红|m_g11_overload|ChatInputBar.kt  ChatInputBar() = 例外键不唯一（同名声明 2 处"
  "G12|AgentRunner 门面：把 AgentRunner.kt 撑到 210 行（上限 200）|m_g12|"
  "G13|测试方法形态：@Test 方法带返回类型 Int|m_g13|JUnit4 必须 void"
  "G14|lint baseline 只缩：baseline 里再加一条 issue|m_g14|"
  # W201：G15a/G15b 判据改行首形态（注释免疫）后，失败消息携带新正则原文，
  # 证据串同步（assert_case 用 grep -qF 字面匹配，必须是守卫输出里的连续子串）。
  "G15a|INTERNET 权限：从 manifest 删掉该权限|m_g15a|缺少必需声明：^[[:space:]]*<uses-permission[^>]*android\\.permission\\.INTERNET"
  # W205（报告2 P3-3）：注释化形态 —— `<!-- ` 前缀使行首锚不中 ⇒ 守卫必须仍红（该形态
  # 本身非法 XML，selftest 只判红绿不编译，仅判据用）。与 G5b_comment 同理必须排在
  # m_g15b（删行）之前，理由见 G5b_comment 条目上方的 batch 同树注。
  "G15b|禁明文流量：usesCleartextTraffic 行注释化（行首锚不中必红）|m_g15b_comment|缺少必需声明：^[[:space:]]*android:usesCleartextTraffic=\"false\""
  "G15b|禁明文流量：从 manifest 删掉 usesCleartextTraffic=false|m_g15b|缺少必需声明：^[[:space:]]*android:usesCleartextTraffic=\"false\""
  "G15c|禁备份：把 manifest 的 allowBackup=false 改成 true|m_g15c|缺少必需声明：android:allowBackup=\"false\"  （文件：app/src/main/AndroidManifest.xml）"
  "G15c|禁备份排除面：从 manifest 删掉 dataExtractionRules 属性|m_g15c_rules|缺少必需声明：android:dataExtractionRules=\"@xml/data_extraction_rules\""
  # W210（外审 B-P3-4）：G15c 受保护清单第三锚 —— 清单 + XML 双载体同删必红。
  "G15c|禁备份排除面：清单与 XML 双载体同删 harness/usage.json.corrupt 必红（第三锚）|m_g15c_anchor|G15c 受保护清单哈希与审阅基线不一致"
  "G16|中文硬编码棘轮：core-model 里写死一句中文文案|m_g16|__SelftestG16.kt:3:val selftestCjk = \"自证中文字面量\""
  "G17|禁密钥字段：@Serializable 类里加 val apiKey|m_g17|__SelftestG17.kt:7  @Serializable 类内出现密钥字段: apiKey"
  "G18|引擎调用点收口：core-model 里调 engine.generate(|m_g18|__SelftestG18.kt:3:fun selftestDrive(engine: Any) { engine.generate(1) }"
  "G19|日志不得拼接凭据：core-engine 里 log(\"Authorization=\" + secret)|m_g19|__SelftestG19.kt:4  日志拼接凭据"
  "G20|挂账不丢失：从台账副本删掉 W3-05 那一行|m_g20|"
  "G22|切换守卫被调用：删掉 SettingsViewModel 里全部 evaluateSwitch 调用行|m_g22|0 处「val x = evaluateSwitch("
  "G23|自动压缩被调用：删掉 ChatViewModel 里 .autoCompactOnSettled( 调用行|m_g23|调用 = 0 处（要求恰好 1）"
  # W218（外审 P1-2）：G24 五锚此前 0 变异自证 —— 误删任一锚（如删 readWhenSettled
  # 体内的 awaitSettled() 调用行）旧 selftest 照样全绿。选 ② 锚 = 守卫自注的靶心
  # （W118 外审 P1-1 实证「删生产 awaitSettled 后 JVM 用例仍 BUILD SUCCESSFUL」）；
  # 只删独立调用行，不动定义本体与其余四锚（batch 同树归因保持单一）。
  "G24|冷启门闩被删：删 readWhenSettled 体内 awaitSettled() 独立调用行（五锚之②）|m_g24|readWhenSettled 缺非注释 awaitSettled()（门闩被删/被注释）"
)

if [ "$LIST_ONLY" -eq 1 ]; then
  printf '%s\n' "${CASES[@]}" | awk -F'|' '{printf "%-5s %s\n", $1, $2}'
  exit 0
fi

# =============================================================================
# 临时目录与清理
# =============================================================================
# 临时目录位置：默认系统临时目录。可用 SELFTEST_TMPDIR 指到别的盘
# （Windows/Git Bash 上系统临时目录在 C:，每次新建文件都要过 Defender，实测比同盘
#  慢一个数量级；CI 上无差别，不用设）。
WORK="$(mktemp -d "${SELFTEST_TMPDIR:-${TMPDIR:-/tmp}}/arch-guard-selftest.XXXXXX" 2>/dev/null \
        || mktemp -d 2>/dev/null)"
[ -d "$WORK" ] || { echo "::error::无法创建临时目录" >&2; exit 2; }
EV_DIR="$WORK/ev"
mkdir -p "$EV_DIR"

cleanup() {
  if [ "$KEEP" -eq 1 ]; then
    echo "[selftest] --keep：临时树保留在 $WORK"
  else
    rm -rf "$WORK" 2>/dev/null
  fi
}
trap cleanup EXIT

# =============================================================================
# 基础设施
# =============================================================================
PASS=0
FAIL=0
FAIL_LINES=()
NORMALIZED=()

pass_case() { PASS=$((PASS + 1)); printf 'PASS  %-5s %s\n' "$1" "$2"; }
fail_case() {
  FAIL=$((FAIL + 1))
  printf 'FAIL  %-5s %s\n' "$1" "$2"
  printf '            ⇒ %s\n' "$3"
  FAIL_LINES+=("$1")
}

# 复制源码树（排除生成目录）。tar 管道比 cp -a 快 5 倍（Git Bash 实测）。
copy_tree() { # $1 = 目标目录
  local dest="$1"
  ( cd "$REPO" && tar -cf - \
      --exclude=./.git --exclude=./.gradle --exclude=./.kotlin \
      --exclude=./build --exclude='./*/build' . 2>/dev/null ) \
    | ( cd "$dest" && tar -xf - ) 2>/dev/null
  [ -f "$dest/settings.gradle.kts" ] && [ -f "$dest/$GUARD" ]
}

# 跑一次守卫，把输出落到 $2，回显退出码
run_guard() { # $1 = 树 $2 = 输出文件
  ( cd "$1" && bash "$GUARD" ) > "$2" 2>&1
  echo $?
}

# 取某条守卫的**输出区段**（从 `[ID] ...` 头行到下一个守卫头行之前）。
# 只在这个区段里找证据 ⇒ 证据不可能来自别的守卫的报错。
guard_section() { # $1 = id $2 = 输出文件
  awk -v id="[$1]" '
    index($0, id) == 1 { f=1; next }
    /^\[[A-Za-z0-9]+\]/ { if (f) exit }
    f' "$2"
}

guard_state() { # $1 = id $2 = 输出文件 → OK / VACUOUS / RED / MISSING
  # VACUOUS（W6 新增）是第四态：不判红，但也不是 OK。assert_case 要求 RED，
  # 所以这里必须把它区分出来 —— 否则「注入后仍是 VACUOUS」会被误读成「通过了」。
  awk -v id="[$1]" '
    index($0, id) == 1 {
      if ($0 ~ /VIOLATION|SELF_FAULT/) print "RED"
      else if ($0 ~ /VACUOUS/) print "VACUOUS"
      else print "OK"
      exit
    }' "$2"
}

# ---------------------------------------------------------------------------
# 变异原语
# ---------------------------------------------------------------------------
mk_file() { # $1 = 树根 $2 = 相对路径，内容走 stdin
  local abs="$1/$2"
  mkdir -p "$(dirname "$abs")" || return 1
  cat > "$abs" || return 1
}

append_line() { # $1 = 树 $2 = 相对路径 $3 = 行
  printf '%s\n' "$3" >> "$1/$2"
}

# 删掉匹配行；返回 1 = 一行都没删（= 注入点不存在，多为「基线本来就红」）
# 不落中间文件：Windows 上某些环境的安全钩子会拦 rm（"embedded drive prefix"），
# 中间文件留在树里会被守卫扫到，宁可用变量中转。
drop_line() { # $1 = 树 $2 = 相对路径 $3 = ERE
  local abs="$1/$2" n content
  [ -f "$abs" ] || return 1
  n="$(grep -cE "$3" "$abs" 2>/dev/null | tr -d ' ')"
  [ -n "$n" ] || n=0
  [ "$n" -gt 0 ] || return 1
  content="$(grep -vE "$3" "$abs" 2>/dev/null)" || return 1
  printf '%s\n' "$content" > "$abs" || return 1
  return 0
}

ev() { printf '%s' "$2" > "$EV_DIR/$1"; }

# =============================================================================
# 变异实现（每个函数：$1 = 树根；返回非 0 = 变异没注入成功）
# =============================================================================
m_g1() {
  mk_file "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG1.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

import okhttp3.OkHttpClient

internal class SelftestG1(val client: OkHttpClient)
EOF
}

m_g1b() {
  mk_file "$1" "core-net/src/main/java/com/rickeal/liquidharness/core/net/__SelftestG1b.kt" <<'EOF'
package com.rickeal.liquidharness.core.net

import com.rickeal.liquidharness.core.engine.LlmEngine

internal class SelftestG1b(val engine: LlmEngine?)
EOF
}

m_g2() {
  mk_file "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG2.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

val selftestProc = Runtime.getRuntime()
EOF
}

m_g3() {
  mk_file "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG3.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

val selftestLoader = DexClassLoader("/tmp/x.apk", null, null, null)
EOF
}

m_g4a() {
  append_line "$1" "core-model/build.gradle.kts" \
    'implementation("com.squareup.retrofit2:retrofit:2.11.0")'
}

m_g4b() {
  append_line "$1" "gradle/libs.versions.toml" 'retrofit = "2.11.0"'
}

m_g5a() {
  append_line "$1" "settings.gradle.kts" 'maven { url = uri("https://jitpack.io") }'
}

m_g5b() {
  drop_line "$1" "settings.gradle.kts" 'repositoriesMode\.set\(RepositoriesMode\.FAIL_ON_PROJECT_REPOS\)'
}

# W205（报告2 P3-3）：G5b 的**注释化**形态 —— 行首锚 `^[[:space:]]*repositoriesMode`
# 对 `// ` 前缀行不命中 ⇒ 守卫必须仍红。与 m_g5b（删行）同证据串；batch 同树时本函数
# 必须先于 m_g5b 注入（CASES 顺序已保证，见该表注）。
m_g5b_comment() {
  local abs="$1/settings.gradle.kts" content
  [ -f "$abs" ] || return 1
  grep -qE '^[[:space:]]*repositoriesMode\.set\(RepositoriesMode\.FAIL_ON_PROJECT_REPOS\)[[:space:]]*$' "$abs" 2>/dev/null || return 1
  content="$(sed 's|^\([[:space:]]*\)\(repositoriesMode\.set(RepositoriesMode\.FAIL_ON_PROJECT_REPOS)\)|\1// \2|' "$abs")" || return 1
  printf '%s\n' "$content" > "$abs" || return 1
  # 变异必须真的生效（行首已成注释 ⇒ 守卫行首锚必不中）
  grep -qE '^[[:space:]]*// repositoriesMode\.set\(RepositoriesMode\.FAIL_ON_PROJECT_REPOS\)' "$abs" 2>/dev/null || return 1
  return 0
}

m_g6() {
  append_line "$1" "core-model/build.gradle.kts" 'implementation(project(":core-net"))'
}

# W94（ⓒ 到期收口）：W89 三条新禁边的变异。各落在不同模块的 build.gradle.kts，
# 与 m_g6 的 core-model→:core-net 互不覆盖（batch 同树，四个 module|dep 对互异）。
m_g6_model_log() {
  append_line "$1" "core-model/build.gradle.kts" 'implementation(project(":core-log"))'
}

m_g6_kernel_log() {
  append_line "$1" "core-kernel/build.gradle.kts" 'implementation(project(":core-log"))'
}

m_g6_log_kernel() {
  append_line "$1" "core-log/build.gradle.kts" 'implementation(project(":core-kernel"))'
}

# W96（报告①P2-4 / ③P2-3）：W95 两条回环禁边的变异。注入点均在现役树真实存在
#   （core-agent/build.gradle.kts、core-data/build.gradle.kts），且与既有四条 G6 变异
#   的 module|dep 对互异（batch 同树不撞）。形态与 evidence/raw/w95/mutation_w95.txt
#   的 M-W95-1a/1b 一致：guard 输出 details 命中「$f -> :$dep ⇒ 禁止边」即判红。
m_g6_agent_loop() {
  append_line "$1" "core-agent/build.gradle.kts" 'implementation(project(":core-agent-loop"))'
}

m_g6_data_chat_state() {
  append_line "$1" "core-data/build.gradle.kts" 'implementation(project(":core-chat-state"))'
}

# W205（报告1 P3-2）：core-agent-run ↛ core-context 禁边的变异。注入点在本模块
# build.gradle.kts（dependencies 块外追加即可 —— 守卫只按行内 project(":x") 形态扫描，
# 不编译），与既有六条 G6 变异的 module|dep 对互异（batch 同树不撞）。
m_g6_agent_run_context() {
  append_line "$1" "core-agent-run/build.gradle.kts" 'implementation(project(":core-context"))'
}

m_g7() {
  mk_file "$1" "core-design/src/main/java/com/rickeal/liquidharness/core/design/__SelftestG7.kt" <<'EOF'
package com.rickeal.liquidharness.core.design

import com.rickeal.liquidharness.core.model.GenerationRequest

internal fun selftestG7(request: GenerationRequest?) = request?.toString()
EOF
}

# W89（外审 P1-1）：G7 扩面后的第二条 case —— 违规注入到 :core-design-liquid
# （W87 拆出的新模块）。旧夹具只注入 core-design，扩面后若新模块路径写错
# （或 guard_absent 只扫第一个路径），本 case 会失败 ⇒ 证明扩面真实生效。
m_g7_liquid() {
  mk_file "$1" "core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/__SelftestG7Liquid.kt" <<'EOF'
package com.rickeal.liquidharness.core.design.liquid

import com.rickeal.liquidharness.core.agent.AgentRunner

internal fun selftestG7Liquid(runner: AgentRunner?) = runner?.toString()
EOF
}

m_g8() {
  mk_file "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG8.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

import android.content.Context

internal fun selftestG8(context: Context?) = context?.packageName
EOF
}

m_g9() {
  append_line "$1" "settings.gradle.kts" 'include(":ghost-module")' || return 1
  # 证据串里的模块数**现算**：写死会在每次新增模块时漂掉（W5 加 :core-kernel 时正是如此）。
  local n
  n="$(grep -cE '^include\(' "$1/settings.gradle.kts" 2>/dev/null | tr -d ' ')"
  [ -n "$n" ] && [ "$n" -gt 0 ] || return 1
  ev G9 "settings include = $n"
  return 0
}

# W107：G9 第 8 项扫描面「LINE_CAPS 覆盖」的变异 —— 从副本树的 scripts/arch-guard.sh
# 里删掉 `"core-chat-history|400|600"` 那一行。
# 为什么这条必须有：G10 只遍历 LINE_CAPS，**表里没行就不扫**；而 G9（W107 之前）只比对
# MODULES / 目录 / MAIN_PATHS / FORBIDDEN_EDGES / CJK，完全没看 LINE_CAPS ⇒ 删掉这一行
# 全仓没有任何守卫会红（G10 只是少算 424 行，43463 → 43039 更「合规」）。本 case 钉住它。
# 三重自检：① 注入点先 grep 存在（不存在 ⇒ return 1，避免「没注入却判红」）；
#           ② drop_line 真删；③ 删后断言该行确实消失。
# ⚠️ 只在独立树里跑（run_linecap_control）：与 m_g9 的 ghost-include 证据串互斥。
m_g9_linecap() {
  local t="$1" g="$1/$GUARD"
  local pattern='^[[:space:]]*"core-chat-history[|]400[|]600"'
  [ -f "$g" ] || return 1
  grep -qE "$pattern" "$g" || return 1
  drop_line "$t" "$GUARD" "$pattern" || return 1
  grep -qE "$pattern" "$g" && return 1
  return 0
}

# W108：G9 第 9 项扫描面「LINE_CAPS 值 ↔ 架构预算表对账」的变异 —— 在副本树里把
# docs/01-architecture.md §二 预算表的 core-chat-history 模块上限 600 单边改成 6000
# （LINE_CAPS 仍 400|600）。历史缺口：W107 第 8 面只断「模块在 LINE_CAPS 有行」，
# 单边抬高 cap 全绿；本 case 钉住「两份同源表必须同值」。
# 三重自检：① 目标行先 grep 存在；② sed 注入 6000 后断言出现、原值 600 行消失；
#           ③ LINE_CAPS 脚本侧未动（证明是单边变异，不是两表同改的合法政策变更）。
# ⚠️ 只在独立树跑（run_linecap_value_control）：G9 details 早返回，与前两条互斥。
m_g9_linecap_value() {
  local t="$1" doc="$1/docs/01-architecture.md" g="$1/$GUARD"
  local needle='| `:core-chat-history` |'
  [ -f "$doc" ] || return 1
  grep -qF -- "$needle" "$doc" || return 1
  # 只在该模块行内把最后的 `| 600 |` 换成 `| 6000 |`（限定该行，避免误伤别处数字）
  sed -i '/^| `:core-chat-history` |/ s/| 600 |/| 6000 |/' "$doc" || return 1
  grep -qE '^\| `:core-chat-history` \|.*\| 6000 \|' "$doc" || return 1
  grep -qE '^[[:space:]]*"core-chat-history[|]400[|]600"' "$g" || return 1
  return 0
}

# W109：G9 第 10 项扫描面「caps 审阅基线锚」的变异（一）—— **双载体静默同改**：
# 副本树里把 LINE_CAPS 与预算表的 core-chat-history 上限**同时** 600 → 6000，但
# scripts/caps-baseline.sha256 不动。历史缺口（外审 D3 独立复现）：W108 第 9 面只对
# 两份同源表，两表一起改 = 全绿（G10 判实占 ≤ cap，抬 cap 反而更宽松）⇒「cap 值是否
# 审阅过」此前无机器判据。本 case 钉住第三锚：双载体同改基线不动 ⇒ 必红。
# 三重自检：① 两侧目标值先 grep 存在；② 两处 sed 注入后断言 6000 出现；
#           ③ 基线文件仍是原 caps_sha256 形态（证明锚未更新，不是合法三载体同改）。
# ⚠️ 只在独立树跑（run_caps_d3_control）：G9 details 早返回，与前三条 G9 互斥。
m_g9_caps_d3() {
  local t="$1" doc="$1/docs/01-architecture.md" g="$1/$GUARD" base="$1/scripts/caps-baseline.sha256"
  [ -f "$doc" ] && [ -f "$g" ] && [ -f "$base" ] || return 1
  grep -qE '^[[:space:]]*"core-chat-history[|]400[|]600"' "$g" || return 1
  grep -qE '^\| `:core-chat-history` \|.*\| 600 \|' "$doc" || return 1
  sed -i 's/"core-chat-history|400|600"/"core-chat-history|400|6000"/' "$g" || return 1
  sed -i '/^| `:core-chat-history` |/ s/| 600 |/| 6000 |/' "$doc" || return 1
  grep -qE '^[[:space:]]*"core-chat-history[|]400[|]6000"' "$g" || return 1
  grep -qE '^\| `:core-chat-history` \|.*\| 6000 \|' "$doc" || return 1
  # 锚仍是 64hex 形态且未被动过（m_g9_caps_d3 不更新锚 —— 这是本变异的定义）
  grep -qE '^caps_sha256=[0-9a-f]{64}$' "$base" || return 1
  return 0
}

# W109：G9 第 10 面的变异（二）—— **审阅锚缺失**：删掉副本树的
# scripts/caps-baseline.sha256 ⇒ G9 必须 SELF_FAULT（fail-closed，不是 VACUOUS 绿）。
# 历史缺口：G9 的 FAULT 分支（预算表解析 0 行）W108 才接入；本 case 钉住第三锚的
# fail-closed 路径 —— 锚文件被误删 / 没入提交 ⇒ 判故障不放行。
m_g9_caps_missing() {
  local t="$1" base="$1/scripts/caps-baseline.sha256"
  [ -f "$base" ] || return 1
  # ⚠️ 用 mv 移出树外而不是 rm：本机沙箱的 rm shim 对 Windows 盘符形态路径（mktemp
  # 落在系统临时目录、路径呈盘符形态时）会 SAFE_DELETE 拒绝（selftest 实跑命中过）；
  # mv 无此限制且语义同「副本树里基线文件消失」。CI（ubuntu）上 rm/mv 行为一致。
  mv -f "$base" "$t/../caps-baseline-moved-out" 2>/dev/null || return 1
  [ -f "$base" ] && return 1
  return 0
}

# ⚠️ m_g10 **不写 `ev`**（W6-08）：G10 有两条 case（G10 400 行 / G10b 缺尾换行 301 行），
#    两者共用同一个守卫输出区段 ⇒ 共用 `EV_DIR/G10`。后注入的那条会把前一条的证据串
#    覆盖掉，导致「守卫其实红了、归因也正确」却判 FAIL（假红）。故两条 case 的证据串
#    都静态登记在 CASES 表，动态 ev 一律不用 —— 与 G15c 双形态同一处理。
m_g10() {
  local f="core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG10.kt"
  local abs="$1/$f" i
  mkdir -p "$(dirname "$abs")" || return 1
  {
    printf 'package com.rickeal.liquidharness.core.model\n'
    i=1
    while [ "$i" -le 399 ]; do
      printf 'internal val selftestPad%03d = %d\n' "$i" "$i"
      i=$((i + 1))
    done
  } > "$abs" || return 1
  [ "$(wc -l < "$abs" | tr -d ' ')" = "400" ] || return 1
  return 0
}

# G10b（W6-08）：**缺尾换行**形态。造 301 行内容，末行用 `printf '%s'`（无 `\n`）写出。
# 为什么这条必须有：`wc -l` 数的是换行符个数，缺尾换行 ⇒ 数成 300 ⇒「300 > 300」不成立
# ⇒ 守卫不红。本仓真实事故就是这个形态（`loop/CalibrationPolicy.kt` 30 vs 31，全仓
# 「文档 39655 / 实测 39656 稳定差 1」）。
# 变异三重自检（变异的第 ① 条判据）：
#   ① `awk NR` = 301（内容行数正确）；
#   ② `wc -l` = 300（**夹具确实缺尾换行**，否则这条 case 证明不了任何东西）；
#   ③ 末字节非空（`tail -c 1` 经命令替换后换行会被剥掉 ⇒ 为空即说明末行有结尾换行）。
# 第 ② 条刻意用 `wc -l`：它在这里不是行数口径，而是「缺尾换行」这个变异的**探针**。
m_g10b() {
  local f="core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG10b.kt"
  local abs="$1/$f" i
  mkdir -p "$(dirname "$abs")" || return 1
  {
    printf 'package com.rickeal.liquidharness.core.model\n'
    i=1
    while [ "$i" -le 299 ]; do
      printf 'internal val selftestPadB%03d = %d\n' "$i" "$i"
      i=$((i + 1))
    done
    printf 'internal val selftestPadB300 = 300'   # ← 末行，**故意不带**结尾换行
  } > "$abs" || return 1
  [ "$(awk 'END{print NR}' "$abs" | tr -d ' ')" = "301" ] || return 1
  [ "$(wc -l < "$abs" | tr -d ' ')" = "300" ] || return 1
  [ -n "$(tail -c 1 "$abs")" ] || return 1
  return 0
}

# W102：冻结值对账（护栏条文 / 架构主表 / TOTAL_LINE_CAP 三者同值）。
# 变异 = 把裁决件的终态句「冻结在 49999」改回旧值 43500；主值 49999 不动 ⇒
# 只有新增的对账判据能抓（旧守卫全绿）—— 这正是 W101 实际发生的形态：
# 主值改了、说主值的条文没跟，下一波照文档执行会一开工就判红。
# 【W114】主值 43500→46000；【W130-G】46000→49999：变异目标串与断言同步改 49999，写回旧值 43500。
m_g10_cap() {
  local f="docs/notes/w101-line-budget-ruling.md"
  local abs="$1/$f"
  [ -f "$abs" ] || return 1
  sed -i '0,/冻结在 49999/s//冻结在 43500/' "$abs" || return 1
  # 变异三重自检：① 目标句已改成 43500；② 主值常量未动（仍是 49999）；
  # ③ 文件里确实只剩一处被改（旧句已消失）。
  grep -qF '冻结在 43500' "$abs" || return 1
  grep -qE '^TOTAL_LINE_CAP=49999$' "$1/scripts/arch-guard.sh" || return 1
  [ "$(grep -cF '冻结在 49999' "$abs")" -eq 1 ] || return 1
  return 0
}

# W102 第二种句式：护栏 2「实测若 < N」。W101 的真实缺陷同时落在护栏 1（冻结在）与
# 护栏 2（实测若 <），只覆盖前者会漏一半；本变异把后者也钉成回归项。
m_g10_cap2() {
  local f="docs/notes/w101-line-budget-ruling.md"
  local abs="$1/$f"
  [ -f "$abs" ] || return 1
  sed -i '0,/实测若 < 49999/s//实测若 < 43500/' "$abs" || return 1
  grep -qF '实测若 < 43500' "$abs" || return 1
  [ "$(grep -cF '实测若 < 49999' "$abs")" -eq 0 ] || return 1
  return 0
}

# W103：第三种句式「合计上限 ≈ N」的变异正控。落点 = 架构主表（与 m_g10_cap/cap2 的裁决件
# 落点互不重叠，batch 模式下三处变异可共存于同一棵树）。
m_g10_cap3() {
  local f="docs/01-architecture.md"
  local abs="$1/$f"
  [ -f "$abs" ] || return 1
  sed -i '0,/合计上限 ≈ 49 999/s//合计上限 ≈ 43 500/' "$abs" || return 1
  grep -qF '合计上限 ≈ 43 500' "$abs" || return 1
  [ "$(grep -cF '合计上限 ≈ 49 999' "$abs")" -eq 0 ] || return 1
  return 0
}

# W104（P2①）：第四形态 —— 精确删除含「合计上限 ≈ N」的整行（文件保留）。
# W103 的「三载体合计至少一条」对账在整行被删后仍 PASS（另两载体在），本变异钉住
# W104 新判据「每载体各至少一条」。落点与 m_g10_cap3 同行，故走独立树（batch 会互抹）。
m_g10_cap4() {
  local f="docs/01-architecture.md"
  local abs="$1/$f"
  [ -f "$abs" ] || return 1
  sed -i '/合计上限 ≈ 49 999/d' "$abs" || return 1
  # 前置自检：① 目标句式已消失；② 文件仍在（不是删文件）；③ 主值常量未动
  grep -qF '合计上限 ≈ 49 999' "$abs" && return 1
  [ -f "$abs" ] || return 1
  grep -qE '^TOTAL_LINE_CAP=49999$' "$1/scripts/arch-guard.sh" || return 1
  return 0
}

m_g11() {
  local f="core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG11.kt"
  local abs="$1/$f" i
  mkdir -p "$(dirname "$abs")" || return 1
  {
    printf 'package com.rickeal.liquidharness.core.model\n\n'
    printf 'fun selftestBig(): Int {\n'
    printf '    var acc = 0\n'
    i=1
    while [ "$i" -le 126 ]; do
      printf '    acc += %d\n' "$i"
      i=$((i + 1))
    done
    printf '    return acc\n'
    printf '}\n'
  } > "$abs" || return 1
  # 期望：fun 在第 3 行，收尾 `}` 在第 132 行 ⇒ 132 - 3 + 1 = 130 行
  [ "$(wc -l < "$abs" | tr -d ' ')" = "132" ] || return 1
  # 不调 ev：G11 现有 5 条 case 共用守卫区段，动态证据会互相覆盖（G10 双形态先例），
  # 各 case 的证据串一律在 case 表静态登记。
}

# W99 续波 P0（G11 形态盲区）：四条必红变异共用生成器，仅 fun 声明形态不同。
# 每条 180 行块体（L3..L182，上限 120）—— 旧裸 fun 正则漏掉带修饰符的三条。
m_g11_form() { # $1=树 $2=相对路径 $3=fun 声明行
  local abs="$1/$2" i
  mkdir -p "$(dirname "$abs")" || return 1
  {
    printf 'package com.rickeal.liquidharness.core.model\n\n'
    printf '%s\n' "$3"
    printf '    var acc = 0\n'
    i=1
    while [ "$i" -le 176 ]; do printf '    acc += %d\n' "$i"; i=$((i + 1)); done
    printf '    return acc\n'
    printf '}\n'
  } > "$abs" || return 1
  [ "$(wc -l < "$abs" | tr -d ' ')" = "182" ] || return 1
}
# W101：同名重载 —— 追加第二个 ChatInputBar 声明（不参与编译，只给守卫看形态）。
m_g11_overload() {
  local f="feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt"
  local abs="$1/$f"
  [ -f "$abs" ] || return 1
  printf '\nprivate fun ChatInputBar(extra: Int) {\n    if (extra > 0) return\n}\n' >> "$abs" || return 1
  return 0
}

m_g11_private() { m_g11_form "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG11Private.kt" "private fun selftestPrivateBig(): Int {"; }
m_g11_suspend() { m_g11_form "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG11Suspend.kt" "suspend private fun selftestSuspendBig(): Int {"; }
m_g11_override() { m_g11_form "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG11Override.kt" "override fun selftestOverrideBig(): Int {"; }
m_g11_bare() { m_g11_form "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG11Bare.kt" "fun selftestBareBig(): Int {"; }

# W99 续波 P0（表达式体正控）：同一文件内造一对「等长孪生」——
#   L3..L152 = 150 行表达式体（无行尾 `{`）⇒ 不得出现在 G11 违规清单；
#   L154..L333 = 180 行块体孪生 ⇒ 必红，证明守卫在这棵树/这个文件上确实活着。
# 两者配对是正控的非空转证明：只断言「表达式体不报」无法区分「判据正确」与「守卫空转」。
m_g11_exprbody() {
  local abs="$1/core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG11Expr.kt" i
  mkdir -p "$(dirname "$abs")" || return 1
  {
    printf 'package com.rickeal.liquidharness.core.model\n\n'
    printf 'fun selftestExprBody(): String =\n'
    i=1
    while [ "$i" -le 149 ]; do
      if [ "$i" -lt 149 ]; then printf '    "selftest-expr-%03d" +\n' "$i"
      else printf '    "selftest-expr-%03d"\n' "$i"; fi
      i=$((i + 1))
    done
    printf '\n'
    printf 'fun selftestBlockTwin(): Int {\n'
    printf '    var acc = 0\n'
    i=1
    while [ "$i" -le 176 ]; do printf '    acc += %d\n' "$i"; i=$((i + 1)); done
    printf '    return acc\n'
    printf '}\n'
  } > "$abs" || return 1
  [ "$(wc -l < "$abs" | tr -d ' ')" = "333" ] || return 1
}

m_g12() {
  local abs="$1/$AGENT_RUNNER" n pad i
  [ -f "$abs" ] || return 1
  n="$(wc -l < "$abs" | tr -d ' ')"
  pad=$((210 - n))
  [ "$pad" -gt 0 ] || return 1          # 已超 210 ⇒ 基线本来就红，无法归因
  i=1
  while [ "$i" -le "$pad" ]; do
    printf '// selftest pad %d\n' "$i" >> "$abs"
    i=$((i + 1))
  done
  ev G12 "AgentRunner.kt = 210 行 > 上限 200"
}

m_g13() {
  mk_file "$1" "core-model/src/test/java/com/rickeal/liquidharness/core/model/__SelftestG13Test.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

import org.junit.Test

class SelftestG13Test {
    @Test
    fun selftestReturnsInt(): Int {
        return 1
    }
}
EOF
}

m_g14() {
  local abs="$1/$LINT_BASELINE" n content
  [ -f "$abs" ] || return 1
  n="$(grep -c '<issue' "$abs" 2>/dev/null | tr -d ' ')"
  [ -n "$n" ] || n=0
  content="$(awk '{ if (!done && $0 ~ /<\/issues>/) { print "    <issue id=\"SelftestInjected\" severity=\"Error\" />"; done=1 } print }' "$abs")" || return 1
  printf '%s\n' "$content" > "$abs" || return 1
  ev G14 "有 $((n + 1)) 条 > 冻结值 1"
}

m_g15a() {
  drop_line "$1" "$APP_MANIFEST" 'android\.permission\.INTERNET'
}

m_g15b() {
  drop_line "$1" "$APP_MANIFEST" 'android:usesCleartextTraffic="false"'
}

# W205（报告2 P3-3）：G15b 的**注释化**形态 —— `<!-- ` 前缀使行首锚不中 ⇒ 守卫必须仍红。
# 该形态本身非法 XML（未闭合），selftest 只判守卫红绿不编译，仅判据用。batch 同树时
# 本函数必须先于 m_g15b 注入（CASES 顺序已保证，见该表注）。
m_g15b_comment() {
  local abs="$1/$APP_MANIFEST" content
  [ -f "$abs" ] || return 1
  grep -qE '^[[:space:]]*android:usesCleartextTraffic="false">' "$abs" 2>/dev/null || return 1
  content="$(sed 's|^\([[:space:]]*\)\(android:usesCleartextTraffic="false">\)|\1<!-- \2|' "$abs")" || return 1
  printf '%s\n' "$content" > "$abs" || return 1
  # 变异必须真的生效（行首已成注释 ⇒ 守卫行首锚必不中）
  grep -qE '^[[:space:]]*<!-- android:usesCleartextTraffic="false">' "$abs" 2>/dev/null || return 1
  return 0
}

# G15c 的变异必须是**改值**而不是删行：allowBackup 的默认值就是 true，
# 「删掉这一行」与「写成 true」对系统是同一个后果，但对 grep 型守卫是两种形态。
# 这里选「改 true」—— 它同时覆盖了「守卫是否钉的是 false 这个值」，
# 而「删行」已被 G15a/G15b 两个 case 证过同类形态。
m_g15c() {
  local abs="$1/$APP_MANIFEST" content
  [ -f "$abs" ] || return 1
  grep -q 'android:allowBackup="false"' "$abs" 2>/dev/null || return 1
  content="$(sed 's/android:allowBackup="false"/android:allowBackup="true"/' "$abs")" || return 1
  printf '%s\n' "$content" > "$abs" || return 1
  # 变异必须真的生效（三条判据的第 ① 条），否则红/绿都无从归因
  grep -q 'android:allowBackup="true"' "$abs" 2>/dev/null || return 1
  return 0
}

# G15c 的第二形态（W2 外审 §四.1）：**删掉 dataExtractionRules 属性**。
# 与 m_g15c 分开的理由：两种变异改的是不同判据段（开关 vs 排除面接线），
# 用同一个函数做不了「只删属性、保留 allowBackup=false」的隔离。
# 删行而不是改值：该属性的正确形态只有一种（指向本仓的规则文件），
# 改值（指向别的 xml）与删除对守卫是同一后果 —— 都算「声明落空」，
# 而删行是更常见的真实形态（有人重写 <application> 时漏掉）。
m_g15c_rules() {
  drop_line "$1" "$APP_MANIFEST" 'android:dataExtractionRules="@xml/data_extraction_rules"'
}

# W210（外审 B-P3-4）：G15c 受保护清单第三锚的变异 —— 清单 + XML 双载体同删
# `harness/usage.json.corrupt`（旧形态下双删仍全绿）⇒ 清单哈希对不上基线，必红。
m_g15c_anchor() {
  local t="$1" g="$1/$GUARD" x="$1/app/src/main/res/xml/data_extraction_rules.xml"
  [ -f "$g" ] && [ -f "$x" ] || return 1
  grep -qF "'harness/usage.json.corrupt'" "$g" || return 1
  grep -qF 'path="harness/usage.json.corrupt"' "$x" || return 1
  sed -i "/'harness\/usage\.json\.corrupt'/d" "$g" || return 1
  sed -i '/path="harness\/usage\.json\.corrupt"/d' "$x" || return 1
  ! grep -qF "'harness/usage.json.corrupt'" "$g" || return 1
  ! grep -qF 'path="harness/usage.json.corrupt"' "$x" || return 1
  return 0
}

m_g16() {
  mk_file "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG16.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

val selftestCjk = "自证中文字面量"
EOF
}

m_g17() {
  mk_file "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG17.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

import kotlinx.serialization.Serializable

@Serializable
data class SelftestG17(val ok: Int) {
    val apiKey: String = ""
}
EOF
}

m_g18() {
  mk_file "$1" "core-model/src/main/java/com/rickeal/liquidharness/core/model/__SelftestG18.kt" <<'EOF'
package com.rickeal.liquidharness.core.model

fun selftestDrive(engine: Any) { engine.generate(1) }
EOF
}

# G19 的变异形态选**字符串拼接**（`"Authorization=" + secret`），不选模板串：
# 模板串（`"k=$secret"`）已在 arch-guard.sh 的判据里由「保留含 $ 的字面量」覆盖，
# 两种形态的解析路径不同（模板靠保留、拼接靠剥字面量后残留标识符），
# 用拼接形态注入能同时证明「剥字面量那一步没把代码一起剥掉」。
# 注：`log(` 在这里**不解析、不编译** —— 守卫只 grep/awk 文本，selftest 副本不参与构建。
m_g19() {
  mk_file "$1" "core-engine/src/main/java/com/rickeal/liquidharness/core/engine/__SelftestG19.kt" <<'EOF'
package com.rickeal.liquidharness.core.engine

internal fun selftestG19(secret: String) {
    log("Authorization=" + secret)
}
EOF
}

# G20 的变异形态：**从台账副本里删掉一行**（外审建议的原话就是「故意从台账删一条 ⇒
# 守卫必须转红」）。选 W3-05 而不是随便一条，是因为它是最贵的静默丢失项：
# 若守卫对「W3-05 从台账消失」都不敏感，它对本波真正要防的事就不敏感。
# 删完必须回读校验（变异三判据的第 ① 条），否则「删了但没删掉」会被误判成守卫失明。
m_g20() {
  local abs="$1/$LEDGER"
  [ -f "$abs" ] || return 1
  drop_line "$1" "$LEDGER" '^\|[[:space:]]*W3-05[[:space:]]*\|' || return 1
  grep -qE '^\|[[:space:]]*W3-05[[:space:]]*\|' "$abs" 2>/dev/null && return 1
  ev G20 "台账缺 ID（handoff 里有、台账里没有）：W3-05"
}

# ⚠️ m_g22/m_g23 必须定义在执行循环**之前**（bash 顺序执行；W7 实摔：插到文件尾部
# 的 VACUOUS 段前 ⇒ batch 段 :625 调用时 command not found，逐条段报「变异未能注入」）。
m_g22() {
  # 删掉 SettingsViewModel 里全部「= evaluateSwitch(」赋值调用 ⇒ G22 必红。
  local abs="$1/feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsViewModel.kt"
  [ -f "$abs" ] || return 1
  grep -q '= evaluateSwitch(' "$abs" || return 1
  sed -i '/= evaluateSwitch(/d' "$abs"
  if grep -q '= evaluateSwitch(' "$abs"; then return 1; fi   # 没删干净 ⇒ 无法归因
  ev G22 "feature-settings/src/main 内 0 处「val x = evaluateSwitch(」赋值调用"
}

m_g23() {
  # 删掉 ChatViewModel 里 .autoCompactOnSettled( 调用行 ⇒ G23 必红（调用 0 ≠ 1；
  # 守卫已剥注释，KDoc 里的提及不计入，删调用后 calls=0）。
  # W95：ChatViewModel 迁入 :core-chat-state（G23 扫描面随资产迁移）。
  local abs="$1/core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt"
  [ -f "$abs" ] || return 1
  grep -q '\.autoCompactOnSettled(' "$abs" || return 1
  sed -i '/\.autoCompactOnSettled(/d' "$abs"
  if grep -q '\.autoCompactOnSettled(' "$abs"; then return 1; fi
  ev G23 ".autoCompactOnSettled( 调用 = 0 处（要求恰好 1）"
}

# W218（外审 P1-2）：G24 五锚（readWhenSettled 唯一实现 / awaitSettled 非注释 /
# 双门面 / AppNavHost 双接线）此前 0 变异自证。本 case 选 ② 锚 = 守卫自注的靶心：
# 删 ActiveSessionRegistry.readWhenSettled 体内的 awaitSettled() 独立调用行 ⇒
# G24 必红，证据串取守卫 detail 的独有措辞。只删独立调用行
# （^[[:space:]]*awaitSettled()$），不动 awaitSettled 定义本体与其余四锚。
# grep 用 ERE（\(\) 转义字面括号），sed 默认 BRE（() 即字面量）——与 m_g22/m_g23 同型。
m_g24() {
  local abs="$1/core-data/src/main/java/com/rickeal/liquidharness/core/data/ActiveSessionRegistry.kt"
  [ -f "$abs" ] || return 1
  grep -qE '^[[:space:]]*awaitSettled\(\)[[:space:]]*$' "$abs" || return 1
  sed -i '/^[[:space:]]*awaitSettled()[[:space:]]*$/d' "$abs"
  if grep -qE '^[[:space:]]*awaitSettled\(\)[[:space:]]*$' "$abs"; then return 1; fi
  ev G24 "readWhenSettled 缺非注释 awaitSettled()（门闩被删/被注释）"
}

# =============================================================================
# fixture 归一化
# =============================================================================
# G15b 是「必须存在」型断言，它的变异只能是**删掉**该属性 ⇒ 只有基线本来有该属性
# 时才能归因。本仓真实 manifest 现已含 usesCleartextTraffic（W95 时点曾缺，后来补齐），
# 本函数保留为幂等兜底：属性在 ⇒ 直接 return 0；万一未来被删，副本里补上仍可归因。
#   · 只改临时副本，真实树一行不动；
#   · 补完立刻校验（补不上就 FAIL，不静默跳过）；
#   · 补过的 case 在末尾 summary 里显式列出（fixture-normalized）。
normalize_fixture() { # $1 = 树
  local m="$1/$APP_MANIFEST" content
  [ -f "$m" ] || return 1
  if grep -q 'android:usesCleartextTraffic="false"' "$m" 2>/dev/null; then
    return 0
  fi
  content="$(awk '
    !done && /<application([[:space:]>]|$)/ {
      sub(/<application/, "<application\n        android:usesCleartextTraffic=\"false\"")
      done=1
    }
    { print }' "$m")" || return 1
  printf '%s\n' "$content" > "$m" || return 1
  grep -q 'android:usesCleartextTraffic="false"' "$m" 2>/dev/null || return 1
  case " ${NORMALIZED[*]:-} " in
    *" G15b "*) : ;;
    *) NORMALIZED+=("G15b") ;;
  esac
  return 0
}

# =============================================================================
# 前置断言：副本结构不完整时，守卫会 SELF_FAULT/空转，自证全部失去意义
# =============================================================================
preflight() { # $1 = 树
  local t="$1" m miss=()
  # W7：补齐 W6 漏掉的 core-kernel，并加入新模块 core-context（与 MODULES 14 个对齐）。
  # W70：加入 :core-overlay（15 → 16 个模块，与 arch-guard.sh 的 MODULES 对齐）。
  # W87 结构专波：加入 :core-log（C2）与 :core-design-liquid（C1）⇒ 16 → 18 个模块。
  # W95 结构专波：加入 :core-agent-loop 与 :core-chat-state ⇒ 18 → 20 个模块。
  # W101 结构拆分：加入 :feature-skills ⇒ 20 → 21 个模块。
  # W107 结构专波：加入 :core-chat-history ⇒ 21 → 22 个模块。
  # W203 拆分总案第一批：加入 :core-agent-run（自 :core-agent-loop 拆出）⇒ 22 → 23 个模块。
  # W203 拆分总案第二批：加入 :core-settings-extras（自 :feature-settings 拆出）⇒ 23 → 24 个模块。
  # W203 拆分总案第三批：加入 :core-diagnostics（自 :feature-chat 拆出）⇒ 24 → 25 个模块。
  # W203 拆分总案第四批：加入 :core-design-interactive（自 :core-design-liquid 拆出）⇒ 25 → 26 个模块。
  # W216：加入 :app-ui（自 :app 拆出壳 UI 层）⇒ 26 → 27 个模块。
  # 这份清单是「副本结构完整性」的前置断言，漏项不会判红但会让该模块的 case 无人看守。
  for m in core-model core-net core-engine core-kernel core-log core-context core-agent \
           core-agent-loop core-agent-run core-chat core-skills core-mcp core-data core-chat-history core-chat-state \
           core-design-liquid core-design core-design-interactive core-overlay core-settings-extras core-diagnostics \
           feature-chat feature-settings feature-tools feature-skills app-ui app; do
    [ -f "$t/$m/build.gradle.kts" ] || miss+=("$m/build.gradle.kts")
  done
  for m in settings.gradle.kts gradle/libs.versions.toml "$APP_MANIFEST" "$LINT_BASELINE" "$AGENT_RUNNER" "$LEDGER"; do
    [ -f "$t/$m" ] || miss+=("$m")
  done
  [ "$(find "$t" -path '*/src/test/*' -name '*.kt' 2>/dev/null | wc -l | tr -d ' ')" -gt 0 ] \
    || miss+=("src/test 下没有 .kt")
  if [ "${#miss[@]}" -gt 0 ]; then
    echo "::error::副本结构不完整，缺：${miss[*]}"
    return 1
  fi
  return 0
}

# =============================================================================
# 单条断言
# =============================================================================
assert_case() { # $1=id $2=desc $3=静态证据 $4=输出文件
  local id="$1" desc="$2" evid="$3" out="$4"
  local state sec dyn
  dyn="$(cat "$EV_DIR/$id" 2>/dev/null || true)"
  [ -n "$dyn" ] && evid="$dyn"

  state="$(guard_state "$id" "$out")"
  if [ "$state" != "RED" ]; then
    fail_case "$id" "$desc" "注入后该守卫仍未判红（state=${state:-MISSING}）—— 守卫对这类违规不敏感"
    return
  fi
  if [ -z "$evid" ]; then
    fail_case "$id" "$desc" "没有登记期望证据串（case 表或变异函数漏写）"
    return
  fi
  sec="$(guard_section "$id" "$out")"
  if printf '%s\n' "$sec" | grep -qF -- "$evid"; then
    pass_case "$id" "$desc"
  else
    fail_case "$id" "$desc" "判红了，但输出区段里没有本次注入的证据『$evid』—— 红的原因不是这次变异"
    # 把守卫自己的输出贴出来（截断 12 行）：证据串不匹配时，缺的是「守卫没看」
    # 还是「守卫看的形态与注入形态不一致」，只能靠这段原文判断。
    printf '%s\n' "$sec" | head -n 12 | sed 's/^/              | /'
  fi
}

# =============================================================================
# 主流程
# =============================================================================
echo "================ arch-guard-selftest（${#CASES[@]} 个变异自证 case） ================"
echo "repo = <workspace>"
echo "mode = $MODE   work = <temp>/arch-guard-selftest.XXXXXX（--keep 打印实际路径）"
echo "-------------------------------------------------------------------"

case_selected() { # $1 = id
  [ -z "$ONLY" ] && return 0
  case ",$ONLY," in
    *",$1,"*) return 0 ;;
    *) return 1 ;;
  esac
}

if [ "$MODE" = "batch" ]; then
  T="$WORK/tree"
  mkdir -p "$T" || { echo "::error::无法创建 $T" >&2; exit 2; }
  if ! copy_tree "$T"; then
    echo "::error::源码树复制失败（tar 管道）—— 自证无法进行" >&2
    exit 2
  fi
  if ! preflight "$T"; then exit 2; fi
  if ! normalize_fixture "$T"; then
    echo "::error::fixture 归一化失败（$APP_MANIFEST 里补不上 usesCleartextTraffic）" >&2
    exit 2
  fi

  echo "[selftest] 注入变异（batch：全部落在同一棵树，各变异落在不同判据域）"
  MUT_OK=()   # 与 CASES 同序：ok / mut / skip
  i=0
  for entry in "${CASES[@]}"; do
    id="${entry%%|*}"; rest="${entry#*|}"
    desc="${rest%%|*}"; rest="${rest#*|}"
    fn="${rest%%|*}"
    # W104：m_g10_cap4 与 cap3 同文件同行，batch 同树互相抹证据 ⇒ 走独立树，此处不注入。
    # W107：m_g9_linecap 与 m_g9 共用 G9 区段且 evidence 互斥（details 早返回）⇒ 同款独立树。
    # W108：m_g9_linecap_value 与前两条 G9 case 同区段互斥（details 早返回）⇒ 第三条独立树。
    # W109：m_g9_caps_d3 / m_g9_caps_missing 同区段互斥（第四、五条独立树）。
    # 注意 CASES 首字段是守卫 ID（G10/G9），变异函数名在第三字段 fn。
    if [ "$fn" = "m_g10_cap4" ] || [ "$fn" = "m_g9_linecap" ] || [ "$fn" = "m_g9_linecap_value" ] \
       || [ "$fn" = "m_g9_caps_d3" ] || [ "$fn" = "m_g9_caps_missing" ]; then
      MUT_OK+=("skip"); i=$((i + 1)); continue
    fi
    if case_selected "$id"; then
      if "$fn" "$T"; then
        MUT_OK+=("ok")
      else
        MUT_OK+=("mut")
        fail_case "$id" "$desc" "变异未能注入（注入点不存在 ⇒ 基线本来就红，无法归因）"
      fi
    else
      MUT_OK+=("skip")
    fi
    i=$((i + 1))
  done

  OUT="$WORK/guard.out"
  rc="$(run_guard "$T" "$OUT")"
  echo "[selftest] arch-guard 退出码 = $rc（预期非 0：注入了 20+ 处违规）"
  if [ ! -s "$OUT" ]; then
    echo "::error::arch-guard 没有产生任何输出" >&2
    exit 2
  fi

  i=0
  for entry in "${CASES[@]}"; do
    id="${entry%%|*}"; rest="${entry#*|}"
    desc="${rest%%|*}"; rest="${rest#*|}"
    fn="${rest%%|*}"; evid="${rest#*|}"
    if case_selected "$id" && [ "${MUT_OK[$i]:-}" = "ok" ]; then
      assert_case "$id" "$desc" "$evid" "$OUT"
    fi
    i=$((i + 1))
  done
else
  # ---- 逐条模式：一条变异一棵树，一次 arch-guard ----
  i=0
  for entry in "${CASES[@]}"; do
    id="${entry%%|*}"; rest="${entry#*|}"
    desc="${rest%%|*}"; rest="${rest#*|}"
    fn="${rest%%|*}"; evid="${rest#*|}"
    case_selected "$id" || { i=$((i + 1)); continue; }
    T="$WORK/tree-$id"
    mkdir -p "$T" || { fail_case "$id" "$desc" "无法创建临时树"; i=$((i + 1)); continue; }
    if ! copy_tree "$T" || ! preflight "$T" || ! normalize_fixture "$T"; then
      fail_case "$id" "$desc" "临时树准备失败（复制/前置/归一化）"
      i=$((i + 1)); continue
    fi
    if ! "$fn" "$T"; then
      fail_case "$id" "$desc" "变异未能注入（注入点不存在 ⇒ 基线本来就红，无法归因）"
      i=$((i + 1)); continue
    fi
    OUT="$WORK/guard-$id.out"
    run_guard "$T" "$OUT" > /dev/null
    assert_case "$id" "$desc" "$evid" "$OUT"
    [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
    i=$((i + 1))
  done
fi

# =============================================================================
# VACUOUS 机制自证（W6 新增）—— 「目标集为空 ⇒ 输出 VACUOUS 而不是 OK」
# =============================================================================
# 为什么单独一棵树 + 单独一次 guard 跑（而不是塞进 CASES）：
#   ① 它要的变异是「**清空**一个扫描目标」，而 batch 树里 G1b 的变异是「注入违规」，
#      两者作用在同一目录（core-net/src/main）上会互相抹掉；
#   ② 它断言的是「**不判红**但必须出现 VACUOUS」，与 CASES 的「必须判红」语义相反，
#      混进同一个 assert 会把两种判据搅在一起。
# 代价 = 多一次 arch-guard 全量跑（本机实测 ~90s）。换来的是「空转可见」这条新纪律
# 自己也有变异自证 —— 否则它又会变成一条「只在文档里成立」的规则（本仓最忌的形态）。
run_vacuous_proof() {
  local T="$WORK/tree-vacuous" OUT="$WORK/guard-vacuous.out"
  mkdir -p "$T" || { fail_case "VAC-G1b" "VACUOUS 机制自证" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T"; then
    fail_case "VAC-G1b" "VACUOUS 机制自证" "临时树准备失败（复制/前置断言）"
    return
  fi
  # 变异：清空 core-net/src/main 的**全部 .kt** ⇒ G1b 的扫描目标集 = 0
  find "$T/core-net/src/main" -type f -name '*.kt' -delete 2>/dev/null
  local left
  left="$(find "$T/core-net/src/main" -type f -name '*.kt' 2>/dev/null | wc -l | tr -d ' ')"
  if [ "$left" != "0" ]; then
    fail_case "VAC-G1b" "VACUOUS 机制自证" "变异未生效：core-net/src/main 仍有 $left 个 .kt"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null

  local st
  st="$(guard_state "G1b" "$OUT")"
  if [ "$st" = "VACUOUS" ]; then
    pass_case "VAC-G1b" "清空扫描目标 ⇒ G1b 报 VACUOUS（不是 OK）"
  else
    fail_case "VAC-G1b" "清空扫描目标 ⇒ G1b 报 VACUOUS（不是 OK）" "实际 state=${st:-MISSING}"
    guard_section "G1b" "$OUT" | head -n 6 | sed 's/^/              | /'
  fi

  # G21 的棘轮：空转从 1 条变 2 条（G19 + G1b）⇒ 必须判红。
  # 证据串只用「> 基线」这个**结构**片段，不写死具体数字（纪律 3：随规模变化的数字现算）。
  st="$(guard_state "G21" "$OUT")"
  if [ "$st" = "RED" ] && guard_section "G21" "$OUT" | grep -qF "> 基线"; then
    pass_case "VAC-G21" "空转条数超基线 ⇒ G21 棘轮判红"
  else
    fail_case "VAC-G21" "空转条数超基线 ⇒ G21 棘轮判红" \
      "实际 state=${st:-MISSING}（期望 RED 且证据含「> 基线」）"
    guard_section "G21" "$OUT" | head -n 6 | sed 's/^/              | /'
  fi
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ]; then
  echo "[selftest] VACUOUS 机制自证（独立一棵树：清空一个扫描目标）"
  run_vacuous_proof
fi

# =============================================================================
# G11 表达式体正控（W99 续波 P0）：独立一棵树 + 独立一次 guard 跑。
# 与 CASES 的「必须判红」语义相反，这里要断言「表达式体不出现在违规清单」，
# 故与 VACUOUS 同型单列，不混进 assert_case（见 run_vacuous_proof 上方同理说明）。
# 非空转证明靠同文件 180 行块体孪生必红：守卫在这棵树/这个文件上确实活着。
# =============================================================================
run_g11_exprbody_control() {
  local T="$WORK/tree-g11-expr" OUT="$WORK/guard-g11-expr.out"
  mkdir -p "$T" || { fail_case "G11" "表达式体正控：块体孪生必红" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T" || ! normalize_fixture "$T"; then
    fail_case "G11" "表达式体正控：块体孪生必红" "临时树准备失败（复制/前置/归一化）"
    return
  fi
  if ! m_g11_exprbody "$T"; then
    fail_case "G11" "表达式体正控：夹具注入失败" "m_g11_exprbody 返回非 0（150/180 行数断言不符）"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null
  local sec; sec="$(guard_section G11 "$OUT")"
  # ① 正控（必红）：同文件块体孪生 180 行 —— 证明守卫没空转、正则认得这个文件。
  if printf '%s\n' "$sec" | grep -qF 'selftestBlockTwin() = 180 行'; then
    pass_case "G11" "表达式体正控①：同文件块体孪生 180 行必红（守卫未空转）"
  else
    fail_case "G11" "表达式体正控①：同文件块体孪生 180 行必红" "G11 区段未见孪生证据（守卫失敏/判据回退）"
    printf '%s\n' "$sec" | head -n 8 | sed 's/^/              | /'
  fi
  # ② 正控（不误报）：150 行表达式体不得出现在 G11 违规清单（守住 pending=0 修正）。
  if printf '%s\n' "$sec" | grep -qF 'selftestExprBody()'; then
    fail_case "G11" "表达式体正控②：150 行表达式体不误报" "表达式体被判红（待配对状态错配回退）"
    printf '%s\n' "$sec" | grep -F 'selftestExprBody' | head -n 4 | sed 's/^/              | /'
  else
    pass_case "G11" "表达式体正控②：150 行表达式体不误报"
  fi
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ] || case_selected "G11"; then
  echo "[selftest] G11 表达式体正控（独立一棵树：块体孪生必红 + 表达式体不误报）"
  run_g11_exprbody_control
fi

# =============================================================================
# W104（P2①）：G10 载体缺失正控（独立一棵树：删除架构主表终态句式整行）。
# 与 cap3 同落点，不能进 batch 树（互相抹证据），故单列；逻辑上属于 CASES 第 44 条。
# 断言 id 用守卫 ID「G10」（与 CASES 首字段同口径），证据串取新判据 detail 的形态。
# =============================================================================
# （W117 的 m_g10_exc 变异函数已随 W127 A 线改写，见下方 run_g10_exc_control 前的定义。）

run_cap4_control() {
  local T="$WORK/tree-cap4" OUT="$WORK/guard-cap4.out"
  local desc="冻结值对账：架构主表终态句式整行删除必红（载体缺失，文件仍在）"
  mkdir -p "$T" || { fail_case "G10" "$desc" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T"; then
    fail_case "G10" "$desc" "临时树准备失败"
    return
  fi
  if ! m_g10_cap4 "$T"; then
    fail_case "G10" "$desc" "变异未能注入（目标行不存在 ⇒ 无法归因）"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null
  assert_case "G10" "$desc" \
    '冻结值对账：载体「docs/01-architecture.md」缺失终态句式' "$OUT"
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ] || case_selected "G10"; then
  echo "[selftest] G10 载体缺失正控（独立一棵树：删除架构主表终态句式整行）"
  run_cap4_control
fi

# =============================================================================
# W117（外审 EXT-F 发现1）→ W127 A 线改写：G10 例外已随 W2U-2 拆分摘除，本控件改为
# 「拆分后 LiquidBottomTabs.kt 追加行 ⇒ 超 600 直红（无例外放行）」。与 cap4 同型单列：
# batch 树里 G10 归因必须保持干净，故独立一棵树。
# 判据变更说明：原控件锚「cap 1012 超限」（例外正则 + cap 双机制）；拆分后例外不存在，
# 任何 >600 文件直接判红 —— 这正是摘除例外想要的最强形态（无豁免通道）。
# =============================================================================
m_g10_exc() {
  local f="core-design/src/main/java/com/rickeal/liquidharness/core/design/LiquidBottomTabs.kt"
  local abs="$1/$f" n
  [ -f "$abs" ] || return 1
  n="$(awk 'END{print NR}' "$abs")"
  # 拆分后基线守卫：壳文件必须 <600（>600 说明拆分回退，本控件归因失效先红）。
  [ "$n" -lt 600 ] || return 1
  # 追加 400 行 ASCII 注释（顶层级、不进任何方法体）⇒ 文件总量跨过 600。
  for _ in $(seq 1 400); do
    printf '// selftest pad line for g10 post-split control\n' >> "$abs" || return 1
  done
  return 0
}

run_g10_exc_control() {
  local T="$WORK/tree-g10-exc" OUT="$WORK/guard-g10-exc.out"
  local desc="G10 例外摘除后：LiquidBottomTabs.kt 超 600 直红（W2U-2 拆分后无豁免通道）"
  mkdir -p "$T" || { fail_case "G10" "$desc" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T"; then
    fail_case "G10" "$desc" "临时树准备失败"
    return
  fi
  if ! m_g10_exc "$T"; then
    fail_case "G10" "$desc" "变异未能注入（文件缺失或拆分后基线 ≥600）"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null
  # ⚠️ 本控制**不走 assert_case / pass_case**（W117 计数口径）：CASES 51 与循环外控制 4
  # 是 ⑨ 独立锚（EXPECTED_SELFTEST_TOTAL=55；W205：+3 = G6 core-agent-run 禁边 /
  # G5b 注释化 / G15b 注释化）的冻结参照系，任何新增计数控件都会把
  # 输出总数顶到 56 ⇒ 纸面「= 55」与历史纸 ⑧⑨ 全部判红。故成功只打印 OK 行（可见、
  # 不计数），**失败仍走 fail_case（计数、必红）** —— 判据行使不受影响，只是簿记不进 55。
  local state sec
  state="$(guard_state "G10" "$OUT")"
  sec="$(guard_section "G10" "$OUT")"
  if [ "$state" = "RED" ] && printf '%s\n' "$sec" | grep -qE 'LiquidBottomTabs\.kt = [0-9]+ 行 > 单文件上限 600'; then
    printf '  OK    G10   %s（独立控制，成功不占 PASS 口径，见上行注）\n' "$desc"
  else
    fail_case "G10" "$desc" "超 600 未判红或证据串缺失（state=${state:-MISSING}）"
    printf '%s\n' "$sec" | head -n 12 | sed 's/^/              | /'
  fi
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ] || case_selected "G10"; then
  echo "[selftest] G10 例外摘除后直红（独立一棵树：LiquidBottomTabs 拆分后超 600 无豁免）"
  run_g10_exc_control
fi

# =============================================================================
# W107：G9「LINE_CAPS 覆盖」失明正控（独立一棵树）。
# 变异 = 从副本树的 arch-guard.sh 删掉 :core-chat-history 的 `"core-chat-history|400|600"`。
# 判据 = G9 必须 RED 且 details 含「LINE_CAPS 缺 core-chat-history 行」。
# 为什么不走 batch 树：m_g9 靠「settings include = N」判红，而本变异让 G9 进入 details
# 早返回分支（detail 非空 ⇒ 不打印计数行）⇒ 两条 G9 case 在同一棵树里互斥（G15c 同型）。
# ⚠️ 不调 assert_case：$EV_DIR/G9 已被 m_g9 写入动态证据，会覆盖本条的静态证据串。
# =============================================================================
run_linecap_control() {
  local T="$WORK/tree-linecap" OUT="$WORK/guard-linecap.out"
  local desc="模块数一致：LINE_CAPS 缺 core-chat-history 行（行数闸门失明）"
  mkdir -p "$T" || { fail_case "G9" "$desc" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T"; then
    fail_case "G9" "$desc" "临时树准备失败"
    return
  fi
  if ! m_g9_linecap "$T"; then
    fail_case "G9" "$desc" "变异未能注入（目标行不存在 ⇒ 无法归因）"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null
  local st
  st="$(guard_state "G9" "$OUT")"
  if [ "$st" != "RED" ]; then
    fail_case "G9" "$desc" "注入后该守卫仍未判红（state=${st:-MISSING}）—— 行数闸门对该模块失明"
    guard_section "G9" "$OUT" | head -n 8 | sed 's/^/              | /'
    [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
    return
  fi
  if guard_section "G9" "$OUT" | grep -qF -- "LINE_CAPS 缺 core-chat-history 行"; then
    pass_case "G9" "$desc"
  else
    fail_case "G9" "$desc" "判红了，但 G9 区段没有『LINE_CAPS 缺 core-chat-history 行』—— 红的原因不是这次变异"
    guard_section "G9" "$OUT" | head -n 12 | sed 's/^/              | /'
  fi
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ] || case_selected "G9"; then
  echo "[selftest] G9 LINE_CAPS 覆盖正控（独立一棵树：删掉 core-chat-history 行数预算行）"
  run_linecap_control
fi

# =============================================================================
# W108：G9「LINE_CAPS 值 ↔ 预算表对账」正控（独立一棵树）。
# 变异 = 在副本树的架构预算表把 core-chat-history 模块上限 600 单边改成 6000
# （LINE_CAPS 仍 400|600）⇒ G9 必须 RED 且区段含「LINE_CAPS 值与架构预算表不一致」。
# 为什么不走 batch：m_g9 / m_g9_linecap 同样让 G9 进 details 早返回 ⇒ 三条证据串互斥。
# ⚠️ 不调 assert_case：$EV_DIR/G9 已被 m_g9 写入动态证据，会覆盖本条静态证据串。
# =============================================================================
run_linecap_value_control() {
  local T="$WORK/tree-linecap-value" OUT="$WORK/guard-linecap-value.out"
  local desc="模块数一致：预算表单边抬高 core-chat-history cap（600→6000）必红"
  mkdir -p "$T" || { fail_case "G9" "$desc" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T"; then
    fail_case "G9" "$desc" "临时树准备失败"
    return
  fi
  if ! m_g9_linecap_value "$T"; then
    fail_case "G9" "$desc" "变异未能注入（目标行不存在 ⇒ 无法归因）"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null
  local st
  st="$(guard_state "G9" "$OUT")"
  if [ "$st" != "RED" ]; then
    fail_case "G9" "$desc" "注入后该守卫仍未判红（state=${st:-MISSING}）—— 单边抬高 cap 无人判红"
    guard_section "G9" "$OUT" | head -n 8 | sed 's/^/              | /'
    [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
    return
  fi
  if guard_section "G9" "$OUT" | grep -qF -- "LINE_CAPS 值与架构预算表不一致：core-chat-history"; then
    pass_case "G9" "$desc"
  else
    fail_case "G9" "$desc" "判红了，但 G9 区段没有『LINE_CAPS 值与架构预算表不一致』—— 红的原因不是这次变异"
    guard_section "G9" "$OUT" | head -n 12 | sed 's/^/              | /'
  fi
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ] || case_selected "G9"; then
  echo "[selftest] G9 值对账正控（独立一棵树：预算表单边抬高 core-chat-history cap）"
  run_linecap_value_control
fi

# =============================================================================
# W109：G9「caps 审阅基线锚」正控一（独立一棵树）：双载体静默同改。
# 变异 = 副本树里 LINE_CAPS 与预算表**同时**把 core-chat-history 上限 600 改成 6000，
#       scripts/caps-baseline.sha256 不动（第三锚未更新）。
# 判据 = G9 必须 RED 且区段含「LINE_CAPS 哈希与 caps 审阅基线不一致」。
# 为什么不走 batch：G9 details 早返回 ⇒ 与 m_g9 / m_g9_linecap / m_g9_linecap_value
# 三条 G9 case 的证据串互斥（G15c / G10 cap 系列同型处理）。
# ⚠️ 不调 assert_case：$EV_DIR/G9 已被 m_g9 写入动态证据，会覆盖本条静态证据串。
# =============================================================================
run_caps_d3_control() {
  local T="$WORK/tree-caps-d3" OUT="$WORK/guard-caps-d3.out"
  local desc="模块数一致：LINE_CAPS 与预算表双载体同改 6000 但基线不动必红"
  mkdir -p "$T" || { fail_case "G9" "$desc" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T"; then
    fail_case "G9" "$desc" "临时树准备失败"
    return
  fi
  if ! m_g9_caps_d3 "$T"; then
    fail_case "G9" "$desc" "变异未能注入（目标行/基线不存在 ⇒ 无法归因）"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null
  local st
  st="$(guard_state "G9" "$OUT")"
  if [ "$st" != "RED" ]; then
    fail_case "G9" "$desc" "注入后该守卫仍未判红（state=${st:-MISSING}）—— 双载体静默同改无人判红"
    guard_section "G9" "$OUT" | head -n 8 | sed 's/^/              | /'
    [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
    return
  fi
  if guard_section "G9" "$OUT" | grep -qF -- "LINE_CAPS 哈希与 caps 审阅基线不一致"; then
    pass_case "G9" "$desc"
  else
    fail_case "G9" "$desc" "判红了，但 G9 区段没有『LINE_CAPS 哈希与 caps 审阅基线不一致』—— 红的原因不是这次变异"
    guard_section "G9" "$OUT" | head -n 12 | sed 's/^/              | /'
  fi
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ] || case_selected "G9"; then
  echo "[selftest] G9 caps 审阅基线锚正控一（独立一棵树：LINE_CAPS 与预算表双载体同改、基线不动）"
  run_caps_d3_control
fi

# =============================================================================
# W109：G9「caps 审阅基线锚」正控二（独立一棵树）：审阅锚缺失 fail-closed。
# 变异 = 删掉副本树的 scripts/caps-baseline.sha256。
# 判据 = G9 必须 SELF_FAULT（state=RED 且区段含「caps 审阅基线…缺失或非…」）——
# 锚文件被误删 / 没入提交 ⇒ 判故障放行拒绝，而不是 VACUOUS 假绿。
# ⚠️ 不调 assert_case：同上，$EV_DIR/G9 动态证据会覆盖静态串。
# =============================================================================
run_caps_missing_control() {
  local T="$WORK/tree-caps-missing" OUT="$WORK/guard-caps-missing.out"
  local desc="模块数一致：caps 审阅基线缺失 ⇒ SELF_FAULT（fail-closed）"
  mkdir -p "$T" || { fail_case "G9" "$desc" "无法创建临时树"; return; }
  if ! copy_tree "$T" || ! preflight "$T"; then
    fail_case "G9" "$desc" "临时树准备失败"
    return
  fi
  if ! m_g9_caps_missing "$T"; then
    fail_case "G9" "$desc" "变异未能注入（基线文件不存在 ⇒ 无法归因）"
    return
  fi
  run_guard "$T" "$OUT" > /dev/null
  local st
  st="$(guard_state "G9" "$OUT")"
  if [ "$st" != "RED" ]; then
    fail_case "G9" "$desc" "注入后该守卫仍未判红（state=${st:-MISSING}）—— 锚缺失被当成 VACUOUS/绿放行"
    guard_section "G9" "$OUT" | head -n 8 | sed 's/^/              | /'
    [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
    return
  fi
  if guard_section "G9" "$OUT" | grep -qF -- "缺失或非 caps_sha256="; then
    pass_case "G9" "$desc"
  else
    fail_case "G9" "$desc" "判红了，但 G9 区段没有『caps 审阅基线…缺失或非 caps_sha256=…』—— 红的原因不是缺锚"
    guard_section "G9" "$OUT" | head -n 12 | sed 's/^/              | /'
  fi
  [ "$KEEP" -eq 1 ] || rm -rf "$T" 2>/dev/null
}

if [ -z "$ONLY" ] || case_selected "G9"; then
  echo "[selftest] G9 caps 审阅基线锚正控二（独立一棵树：删掉 caps-baseline.sha256 ⇒ SELF_FAULT）"
  run_caps_missing_control
fi

# =============================================================================
# 汇总
# =============================================================================
TOTAL=$((PASS + FAIL))
echo "-------------------------------------------------------------------"
if [ "${#NORMALIZED[@]}" -gt 0 ]; then
  echo "[selftest] fixture-normalized：${NORMALIZED[*]}（真实树缺该声明，副本里补上后才可归因；arch-guard 对真实树仍判红）"
fi
ELAPSED=$(( $(date +%s) - START_EPOCH ))
if [ "$FAIL" -eq 0 ]; then
  echo "selftest: $PASS/$TOTAL PASS  （${ELAPSED}s）"
  exit 0
fi
echo "selftest: $PASS/$TOTAL PASS  （${ELAPSED}s）  FAIL: ${FAIL_LINES[*]}"
exit 1
