#!/usr/bin/env python3
"""MANIFEST 证据清单机械复核（W73 新增；W74 修格式盲区与自指）。

为什么需要（根因链）：
  - W58 P0：MANIFEST 声明哈希按 Windows CRLF 工作树算，入仓 LF 归一后不符；
  - W72：镜像复发 —— 声明哈希按 LF 归一算，但 *.png binary 本不该归一，入仓 blob 不符；
  - W73：工具把 w70 清单的 4 空格对齐行静默漏成 3/15，且把自身输出列入清单造成
    自指红态；两条都是「判据覆盖面」缺陷，不是证据内容缺陷。
  三类根因相同：**「生成口径 / 解析覆盖面」只有文档、没有机械复核**。本工具把口径钉成代码。

口径（与 .gitattributes 一致，二者必须同步改）：
  - 文本类（*.txt 等声明 text eol=lf 的件）：读工作树字节后 **LF 归一**（仅 CRLF→LF）再算
    sha256/字节数 —— 与 `git show HEAD:<path>` 的 blob 等价（W58 根因的机械防线）；
  - 二进制类（*.png / *.jar / *.apk 等声明 binary 的件）：**原始字节直接算，禁止任何归一**
    （W72 根因的机械防线）；
  - 文本件另做 NUL 检查：含 NUL 的文本证据不可 grep = 可复核性缺陷（W72 g3_selftest 57 NUL 前科）。

支持三种 MANIFEST 行格式：
  新格式（w70 起）：`<sha256>  <bytes>  <path>`，列间允许任意空白（W73 曾因恰好两空格漏扫）；
  旧格式（w59–w67）：`<序号> | <文件名> | <sha256> | ...`（无字节列 ⇒ 只校验哈希；
    文件名相对本清单目录）；兼容带前导 `|` 的表格行。
  标题里的「N 件全列 / N 件全覆盖 / N 制品」是件数声明，必须等于实际解析行数。

自指：`verify_manifests_w<本波>.txt` 是工具自己的输出，永远不纳入自身清单校验，
  但必须显式打印 `selfref=1` 并计入 summary，**不静默隐藏**。W74 起新清单不得再列它。

判定：
  rc=0 全部 OK；rc=1 任一 BAD（哈希 / 字节 / NUL / 缺文件）；
  rc=2 工具或清单格式故障（找不到清单 / 零可解析行 / 行无法解析 / 件数声明不符 /
  重复路径 / 路径逃逸）。rc=2 不得当通过。
必红自证：改任一行哈希一位 ⇒ rc=1；把新格式列宽改成非 `\\s+` 可解析 ⇒ rc=2；
  隐藏自指文件 ⇒ `selfref` 计数测试必红。证据见 evidence/raw/w74/。

用法：
  python scripts/verify-manifests.py             # 全仓 evidence/raw/*/MANIFEST_w*.txt
  python scripts/verify-manifests.py --wave 72   # 只验某一波
  python scripts/verify-manifests.py --selftest-paper evidence/raw/w104/g6_selftest_w104.txt
      # W104（ⓒ）：附加 selftest 证据纸「抬头 head / 声明总数 T / 正文 PASS 行数」自洽校验。
      # 不传该参数时完全走老口径（26 份 manifest 差集校验），老波纸格式差异不判红。
  python scripts/verify-manifests.py --selftest-paper-latest
      # W114（ⓖ）自动发现最新波 g6 纸并跑 ①–⑨；W116 起同一路径追加判据
      # ⑩（纸 ↔ 代码树绑定：wave 自指 + head/base + commit/code_tree）与
      # ⑪（交付锚四字段 + 承接链在契约㉒ 登记表的外部对账）。
      # W117（判据第六层）：⑪ 收紧为登记表全 40 位全串比对 + git 对象库锚
      # （存在性 + HEAD 祖先，git 不可用降级 NOTE）；⑩ 追加 at 内容锚
      # （纸 at ≥ BASE 提交时间，堵 M10′ 旧纸改标签）；`--expect-wave N` 把
      # 「当前应查哪个波号」钉死（CI 传 CURRENT_WAVE，堵 M13 latest 浮动）。
      # 注意：`--expect-wave` 是**纸波号断言**（发现的 g6 纸波号必须等于它），
      # 不占位置参数 `--wave`（后者限定 MANIFEST 扫描范围）——两名易混，W120 注记。
      # W119（判据第八层）：⑩″ 纸时间线（下界 + 上界）/ ⑬ 脚本锚 / ⑭ 扩面 /
      # ⑫ 钉波 / ⑮ 措辞 / ⑯-b 内嵌执行头 / ⑯-c 承接幂等。
      # W120（判据第九层 · 伪造成本抬升层）：⑯-d 收尾批内容稳定锚
      # （证据纸在 code_tree 与工作树之间只许 commit/at 行变化与追加新行，
      # 堵「at 与纸内工具 ts 同改即双绿」）；⑬ 增函数体实质锚（no-op 化必红）；
      # ⑮ 扩语义族（「零 FAULT」「全链 0 FAULT」等改写形同判）。
      #
      # 【退役声明 · W152 开荒简化 / W165 补注】`--selftest-paper` / `--selftest-paper-latest`
      # 及 ⑩–⑯ 判据链以旧仓 40 位 SHA-1 交付锚 / 跨仓 run 登记为真值源，在 SHA-256 新仓
      # 不适用 ⇒ CI 已不再调用（CI 只跑默认模式：在仓 MANIFEST 哈希复算 + 判据 ⑫ 钉波 +
      # scripts/tests 单测）。本地手跑该模式时最新波缺 g6 纸 ⇒ fail-closed 输出
      # 「未找到合规 g6 纸」/ rc=2 属预期（退役路径的保留行为，不是证据数据故障）。
"""

import glob
import hashlib
import os
import re
import subprocess
import sys
from datetime import datetime, timezone

# 与 .gitattributes 的 `*.xxx binary` 声明同步（改一处必须改两处）
BINARY_EXTS = {".png", ".jpg", ".jpeg", ".jar", ".apk", ".webp", ".p12", ".keystore"}

# 任意空白分隔：W73 的 `\s{2}` 在 w70 的 4 空格对齐行上静默漏扫 12/15 件。
NEW_ROW = re.compile(r"^([0-9a-f]{64})\s+(\d+)\s+(\S.*)$")
OLD_ROW = re.compile(r"^\s*\|?\s*\d+\s*\|\s*([^|]+?)\s*\|\s*([0-9a-f]{64})\s*\|")
DECLARED_COUNT = re.compile(r"(\d+)\s*(?:件全列|件全覆盖|制品)")
HEX64_AT_START = re.compile(r"^[0-9a-f]{64}\b")
PIPE_NUMBER = re.compile(r"^\|?\s*\d+\s*\|")
MANIFEST_NAME = re.compile(r"MANIFEST_w(\d+)\.txt$")

# W104（ⓒ g6 纸内自洽）：selftest 证据纸的抬头 head / 声明总数 T / 正文 PASS 行。
# 抬头 head 用「行首 head =」锁定，避开正文第 7 行「arch-guard-selftest: head = ...」。
PAPER_HEAD = re.compile(r"^head\s*=\s*([0-9a-fA-F]{40})\s*$")
PAPER_DECLARED_TOTAL = re.compile(r"CASES\s*\+\s*\d+\s*条循环外独立控制\s*=\s*(\d+)")
PAPER_TOTAL_FALLBACK = re.compile(r"=\s*(\d+)\s*[；;]")
PAPER_PASS_LINE = re.compile(r"^PASS\s")
# W113（外审 P1）：PASS 行条目形态 —— `PASS  <id>  <描述>`（pass_case 的 printf 口径）。
PAPER_PASS_ENTRY = re.compile(r"^PASS\s{2}(\S+)\s+(.*)$")
# W113：arch-guard-selftest.sh 的 CASES 数组条目（首两字段 = 守卫 ID | 描述）。
# 描述字段可含 `\"` 转义引号（G19），故字符类只排 `|`。
SELFTEST_CASE_LINE = re.compile(r'\s*"([^|]+)\|([^|]+)\|')
# W114（外审 P2，M3 反向绕过堵口）：循环外独立控制的 (id, 描述) 白名单 ——
# 这些 PASS 行不来自 CASES 数组，来自 arch-guard-selftest.sh 的循环外控制函数
# （run_g11_exprbody_control 两条 + VAC-G1b / VAC-G21 两条）。静态登记 + 漂移即红：
# selftest 侧改了控制描述而这里没同步 ⇒ 纸内新描述不在 CASES ∪ 本表 ⇒ FAULT（fail-closed）。
SELFTEST_CONTROL_ENTRIES = [
    ("G11", "表达式体正控①：同文件块体孪生 180 行必红（守卫未空转）"),
    ("G11", "表达式体正控②：150 行表达式体不误报"),
    ("VAC-G1b", "清空扫描目标 ⇒ G1b 报 VACUOUS（不是 OK）"),
    ("VAC-G21", "空转条数超基线 ⇒ G21 棘轮判红"),
]

# W116（判据 ⑨，M8 堵口）：CASES 条数 / 纸抬头总数的**第三独立锚**。
# ⑤⑥⑦⑧ 四条断言全部以「解析出来的 CASES」为参照系 ⇒ 把 arch-guard-selftest.sh 的
# CASES 数组与 g6 纸**同步删同一条**、抬头 52→51 时，四条全绿、零 FAULT（外审实测 M8：
# `cases=47 total=51 pass=51 自洽 OK`）。根因是缺一个不随解析结果漂移的固定参照点。
# 本常量把「条数」与「总数」各钉一个代码侧常量：
#   改 selftest 条数 ⇒ 必须同步 ① CASES 数组 ② 本常量 ③ 纸抬头 —— 三处对账，
#   任一处理单独改动（删一条只改两处）必红。
# W117：G10 例外 cap 自证走**独立控制树**（cap4 先例：pass 行入 selftest 输出、
# 不入 CASES / 不入纸计数）—— CASES 48 / 总数 52 不变，历史纸 ⑤⑧⑨ 不破。
# W205：selftest CASES +3（G6 core-agent-run 禁边 / G5b 注释化 / G15b 注释化）
# ⇒ 51 / 55（本常量与 CASES、纸抬头三处对账，见上方 W116 注）。
# W210：selftest CASES +1（G15c 受保护清单第三锚 m_g15c_anchor）⇒ 52 / 56。
EXPECTED_SELFTEST_CASES = 52
EXPECTED_SELFTEST_TOTAL = 56

# W116（判据 ⑩）：纸 ↔ 代码树绑定的路径形态与机器字段（全部行首锚定）。
# 波号必须由**路径**独立推出，再与纸内 `wave = w<N>` 自指行互证 ——
# 只信纸内自述会让「旧纸复制成新波名」自证成立（M10 根因）。
PAPER_WAVE_DIR = re.compile(r"^w(\d+)$")
PAPER_FILE = re.compile(r"^g6_selftest_w(\d+)\.txt$")
PAPER_WAVE_SELF = re.compile(r"^wave\s*=\s*w(\d+)\s*$")
PAPER_COMMIT = re.compile(r"^commit\s*=\s*([0-9a-fA-F]{40})\b")
# W117（判据 ⑩′，M10′ 堵口）：纸的生成时刻（UTC，分钟精度）。
# 旧纸复制 + 改 wave/head/commit 三行后，`at` 仍是旧时刻 ⇒ 早于新 BASE 的提交时间 ⇒ FAULT。
PAPER_AT = re.compile(r"^\s*at\s*=\s*(\d{4}-\d{2}-\d{2}T\d{2}:\d{2})Z")

# W118（判据 ⑩″，E-118-03 堵口）：纸 at 与纸内内容时间线的一致性。
# 外审三次实锤（W116/W117 终态绿纸、W117 g0 纸）：追加内容（附表 run created /
# 工具输出 ts）后 `at` 不更新 ⇒ 纸内出现晚于 at 的时间戳，证据身份矛盾。
# 判据：at（分钟精度）必须 ≥ 纸内**其余行**出现的最晚时间戳（同按分钟截断比较，
# 容忍同分钟内的秒差）。只比对「行首 at」之外的行 —— 抬头行自身的时间不算内容时间线。
PAPER_BODY_TS = re.compile(r"\b(\d{4}-\d{2}-\d{2}T\d{2}:\d{2})[:\d]*Z")

# W118（判据 ⑬，E-118-06 / V9 变异堵口）：g10-exc 静默 OK 的**独立计数锚**。
# `run_g10_exc_control` 成功只打 OK 行、不进 CASES / 不进 52（保 ⑨ 冻结锚的理由成立），
# 代价是「删掉该控制调用无任何判据察觉」（EXT-I-2 V9 实测：删调用 ⇒ CASES 48、
# 纸 52/52、全链零 FAULT）。本锚要求 g6 纸内必须含该 OK 行（形态 = selftest 实际
# 输出：`  OK    G10   例外行数上限…`）；控制被删 ⇒ 下一波纸缺行 ⇒ FAULT。
# 清单形态：将来第二个静默控制只需往本表加一项（id + 描述前缀）。
# W127（A 线 W2U-2 拆分）：G10 例外摘除，控制输出描述改为「G10 例外摘除后：…」；
# 兼容旧波「例外行数上限」两种形态（--expect-wave 仍钉本波）。
SILENT_CONTROL_OK_LINES = [
    re.compile(r"^\s*OK\s+G10\s+(?:例外行数上限|G10 例外摘除后)"),
]

# W118（判据 ⑭，E-118-01 堵口）：权威交付件占位字面 fail-closed 扫描。
# W117 两处实锤：派单卡 §九 功能占比数字格写 `FUNC_CUM_PLACEHOLDER`、index ④ 边界
# 声明写大写 sha 占位字面 —— number-reconcile 的 target pattern 要求具体数字形态，
# 占位字面所在行不匹配 ⇒ 6 指标 30 targets 全绿（对账覆盖「写了数字的格子」，
# 不覆盖「该写数字却写了占位符的格子」）。本扫描对最新波 index.md + 四交付件
# 扫两类字面：`*_PLACEHOLDER` 与大写 `*_SHA`（allowlist = 已知合法 CI 常量名）。
# 命中 ⇒ rc=2（权威面不得残留占位符；勘误引用也不得复写字面——W118 交付件以
# 「占位字面」描述性指代，不复述原串）。不扫 `PENDING`：大写 PENDING 的历史
# 叙述引用（「w116 台账 scanned=PENDING 已回填」）与真占位无法机械区分，
# 误伤面大于收益（W116 该缺陷本身已由源多值 strict-source 判据覆盖）。
PLACEHOLDER_TOKEN = re.compile(
    r"\b[A-Z][A-Z0-9_]*_PLACEHOLDER\b|\b[A-Z][A-Z0-9_]+_SHA\b")
# W119（判据 ⑭ 扩面，E-119-04）：`<指标>=PENDING` 形态单独判 —— 机器对账锚句里的
# PENDING 是「该写数字却写占位」的确证形态（W116 台账 scanned=PENDING 未回填即此形态）；
# 历史叙述里的 PENDING（「W116 该值已回填」）不在本窄规则内，误伤面可控。
PLACEHOLDER_PENDING_ASSIGN = re.compile(
    r"\b(?:arch-guard|archguard|fulltest|selftest|scanned|verify|rows|tests|checks|"
    r"targets|line_cap|func_cum)\s*=\s*PENDING\b")
# allowlist 收窄（W119，E-119-04）：只放行交付件里真实会引用的 CI 常量名。
# `BASE_SHA` / `HEAD_SHA` / `GITHUB_SHA` 是 CI 运行时变量，交付件不应出现 ⇒ 不再放行。
PLACEHOLDER_ALLOWLIST = {
    "RECONCILE_SPEC_SHA",
}

# W119（判据 ⑩″ 射程真实化，E-119-02）：证据纸 at 的时间线检查面。
# 命名面 = `g<N>_*.txt` 与终态绿纸；`MANIFEST_w*.txt` 是清单（无 at 行），不在本检查面。
EVIDENCE_PAPER = re.compile(r"^(g\d+_.+|verify_manifests_w\d+_final)\.txt$")
# 上界容差：at（分钟精度）允许早于「文件最后写入时刻 / 该文件最后提交时刻」的窗口。
AT_UPPER_TOLERANCE_SEC = 900
# ⑫ 全仓钉波（W119，E-119-06）：CURRENT_WAVE 常量是唯一期望波来源；
# 无 flag 的全仓扫描若发现更大波号目录 ⇒ 假链（M13″ 同型）⇒ FAULT。
CI_CURRENT_WAVE = re.compile(r"CURRENT_WAVE:\s*'(\d+)'")
# ⑮ 措辞锚（W119，E-119-08；W120 扩语义族，E-120-07 / EXT-M S2-4 堵口）：
# 宣称强度不得高于场景强度。「全链零 FAULT」的近义改写（「零 FAULT」「全链 0 FAULT」
# 「全链零FAULT」）与原串同强度 —— 精确字符串锚会被改写 / 断词 / 换词绕过（外审实测
# 三变体全放行）。本正则收录语义族：可选「全链」前缀 + 零/0 + 可省空格 + FAULT；
# 命中行必须同行带限定语（BOUNDED_MARKERS）。
UNBOUNDED_CLAIM_RE = re.compile(r"(?:全链)?\s*[零0]\s*FAULT")
BOUNDED_MARKERS = ("声明绑定", "条件成立")

# W120（判据 ⑯-d，E-120-03 / 呈主理人 P1-1 堵口）：收尾批证据纸内容稳定锚。
# W119 实锤：收尾批把 13 张纸 `at` 统一钉值（合法、已登记）之外，还把 g7 纸内嵌
# 工具输出时间戳从 11:32:41Z 改写成 11:23:37Z（未登记）—— ⑩″ 下界的两个比较端
# （纸抬头 at 与纸内工具 ts）同处一个可写文件，同改即双绿。本判据把「收尾批允许
# 改写的字段」钉成白名单：对每张在 code_tree 提交时已存在的证据纸，其 code_tree
# 版本中除身份行外的每一行，必须按原顺序出现在工作树版本中（允许追加新行，
# 不允许改写 / 删除 / 重排既有行）。身份行 = `commit =`（收尾批回填）与 `at =`
# （收尾批更新）；`created` / 登记表行等追加形态走「新行」通道，不受影响。
PAPER_IDENTITY_LINE = re.compile(r"^\s*(?:commit|at)\s*=")

# W116（判据 ⑪）：index.md 交付锚四字段。值域由解析正则 + 调用方二次校验共同把住：
# base / prev_final_evidence_tree 只认 40 位 hex；code_tree / final_evidence_tree
# 允许 `pending`（提交不能包含自己的 sha ⇒ 本批终态由下一批承接）。
INDEX_BASE = re.compile(r"^\s*base\s*=\s*([0-9a-fA-F]{40})\s*$")
INDEX_CODE_TREE = re.compile(r"^\s*code_tree\s*=\s*(\S+)\s*$")
INDEX_FINAL_TREE = re.compile(r"^\s*final_evidence_tree\s*=\s*(\S+)\s*$")
INDEX_PREV_FINAL = re.compile(r"^\s*prev_final_evidence_tree\s*=\s*([0-9a-fA-F]{40})\s*$")
HEX40 = re.compile(r"^[0-9a-fA-F]{40}$")

# W116（判据 ⑪ 外部锚）：契约㉒ 登记表（w105 §五）的**表格行第三列**（head 列）
# 才是外部真值。表行形态 `| \`48808806958\` | Build | \`fda365dc…（40 位）\` | … |`。
# 只收 head 列：run id 列是 10–11 位纯数字、同样是合法 hex —— 若连它一起收，
# 一个手抄错的 sha 只要恰好全为数字就会假绿；说明文字里的 sha 不在登记列，
# 同样不得当外部锚。
# W117（外审四源 P1，E-117-01）：登记表 head 列**全量回填 40 位 hex**，本正则从
# 7–40 位收紧为**只认 40 位** —— 7 位短 sha 不再入集合，「前 7 位命中即放行」的
# 28-bit 分辨率缺口（第 8–40 位手抄错一位不红）就此关闭。
TABLE_HEX_CELL = re.compile(r"^[0-9a-fA-F]{40}$")
CI_SECTION_FIVE = re.compile(r"^##\s*五[、.]")
MD_SECTION = re.compile(r"^##\s")
DISPATCH_CONTRACT = "docs/w105-dispatch.md"


def display_path(root: str, path: str) -> str:
    """展示层脱敏：一律输出相对仓库的 POSIX 路径，绝不回显本机绝对路径。"""
    try:
        return os.path.relpath(os.path.abspath(path), root).replace("\\", "/")
    except Exception:  # noqa: BLE001 — 任何异常都不许泄漏本机路径
        return "<path>"


def parse_selftest_cases(root: str):
    """W113（外审 P1）：从 scripts/arch-guard-selftest.sh 解析 CASES 清单。

    返回 [(id, desc)]；脚本缺失 / 数组为空 ⇒ None（调用方 fail-closed 判 FAULT）。
    CASES 描述里 shell 双引号内的 `\\"` 转义在此还原为 `"`（与 selftest 实际
    print 出的 PASS 行同形，否则 G19 等含引号证据串永远对不上）。
    """
    path = os.path.join(root, "scripts", "arch-guard-selftest.sh")
    if not os.path.isfile(path):
        return None
    try:
        text = read_bytes(path).decode("utf-8", "replace")
    except OSError:
        return None
    cases = []
    in_arr = False
    for line in text.splitlines():
        if line.startswith("CASES=("):
            in_arr = True
            continue
        if not in_arr:
            continue
        if line.startswith(")"):
            break
        m = SELFTEST_CASE_LINE.match(line)
        if m:
            cases.append((m.group(1), m.group(2).replace('\\"', '"')))
    return cases or None


def check_selftest_paper(path: str, root: str):
    """W104（ⓒ）+ W113（外审 P1）+ W114（外审 P1/P2）：selftest 证据纸自洽对账。

    ① 抬头 head = <40位hex> 合法；② 抬头声明总数 T 存在；③ 正文 `PASS ` 行数 == T；
    ④ **PASS 行 (id, 描述) 去重**（同条目出现两次 = 凑数，W112 g6 实锤：缺 G1、重复 G9
    仍凑够 52 条放行）；⑤ **与 arch-guard-selftest.sh 的 CASES 清单对账** —— 每条
    CASES 的 (id, 描述) 必须在纸内有对应 PASS 行；⑥ **反向出处对账（W114，M3 堵口）**——
    纸内每条 PASS 必须属于 CASES ∪ 循环外控制白名单（W113 实测：伪造 `PASS ZZZ` +
    抬头 52→53 可绕过 ①-⑤）。⑧ declared == len(CASES) + len(控制)；⑨（W116，M8 堵口）
    **第三独立锚**：len(CASES) == EXPECTED_SELFTEST_CASES 且 declared ==
    EXPECTED_SELFTEST_TOTAL —— ⑤–⑧ 都是「解析值互证」，把 CASES 数组与纸内条目同步
    删一条、抬头 -1 时全绿；⑨ 只比固定常量，堵住这一同源削弱方向。任一缺失或不符 ⇒
    FAULT，由 main 合并成 rc≠0（判红），不得 vacuous 绿。只读这一个文件 + CASES 源；
    不传 --selftest-paper / --selftest-paper-latest 时本函数不被调用，老波口径零变化。
    """
    faults = []
    abs_path = path if os.path.isabs(path) else os.path.join(root, path)
    disp = display_path(root, abs_path)
    if not os.path.isfile(abs_path):
        return [f"selftest-paper 文件不存在：{disp}"]
    lines = read_bytes(abs_path).decode("utf-8", "replace").splitlines()

    head = None
    for line in lines:
        m = PAPER_HEAD.match(line)
        if m:
            head = m.group(1)
            break
    if head is None:
        faults.append("抬头缺少合法 head = <40位hex> 行")

    declared = None
    for line in lines:
        m = PAPER_DECLARED_TOTAL.search(line)
        if m:
            declared = int(m.group(1))
            break
    if declared is None:
        # 格式漂移兜底：cmd 抬头行里 「= T；」形态仍可机械读出，避免主理人写法微调致假红。
        for line in lines[:30]:
            if line.lstrip().startswith("cmd"):
                m = PAPER_TOTAL_FALLBACK.search(line)
                if m:
                    declared = int(m.group(1))
                    break
    if declared is None:
        faults.append("抬头缺少总数声明（形如「… 条 CASES + … 条循环外独立控制 = T」）")

    pass_lines = sum(1 for line in lines if PAPER_PASS_LINE.match(line))
    if declared is not None and pass_lines != declared:
        faults.append(f"正文 PASS 行数 {pass_lines} != 抬头声明总数 {declared}")

    # W113（外审 P1）④：PASS 行条目去重。
    pass_entries = []
    for line in lines:
        m = PAPER_PASS_ENTRY.match(line)
        if m:
            pass_entries.append((m.group(1), m.group(2).rstrip()))
    seen = {}
    for entry in pass_entries:
        seen[entry] = seen.get(entry, 0) + 1
    for entry, count in seen.items():
        if count > 1:
            faults.append(
                "PASS 行重复（凑数嫌疑）×%d：PASS  %s  %s" % (count, entry[0], entry[1]))

    # W113（外审 P1）⑤：与 CASES 清单对账（fail-closed：解析不出清单即 FAULT）。
    cases = parse_selftest_cases(root)
    if cases is None:
        faults.append("无法解析 scripts/arch-guard-selftest.sh 的 CASES 清单（fail-closed）")
    else:
        paper_set = set(pass_entries)
        missing = [c for c in cases if c not in paper_set]
        for c in missing:
            faults.append("CASES 缺 PASS 行：PASS  %s  %s" % c)
        # W114（外审 P2，M3 堵口）⑥：反向对账 —— 纸内每条 PASS 必须有出处
        # （CASES ∪ 循环外控制白名单）。W113 实测：追加一条伪造 `PASS ZZZ` 并把
        # 抬头 52→53，旧判据全部通过（总数自洽 + 去重不命中 + CASES 全在）。
        # 本断言堵死「多写一行」方向：无出处的 PASS 行一律 FAULT。
        allowed = set(cases) | set(SELFTEST_CONTROL_ENTRIES)
        for entry in paper_set:
            if entry not in allowed:
                faults.append(
                    "PASS 行无出处（不在 CASES ∪ 循环外控制白名单）：PASS  %s  %s" % entry)
        # W115（外审 EXT-C P1-3，M6 堵口）⑦：正向对账 —— 循环外控制白名单 ⊆ 纸内 PASS。
        # EXT-C 实测（变异 M6）：删掉一条控制 PASS（VAC-G1b）+ 抬头 52→51 ⇒ ①-⑥ 全绿
        # ——「少写一行真实守卫正控」与「多写一行伪造」是同级的门禁绕过方向。静态登记 +
        # 漂移即红：selftest 侧控制清单若与本表漂移，⑥（新描述无出处）或⑦（旧条目缺行）
        # 必有一边红。
        missing_controls = [c for c in SELFTEST_CONTROL_ENTRIES if c not in paper_set]
        for c in missing_controls:
            faults.append(
                "循环外控制缺 PASS 行（控制白名单 ⊄ 纸）：PASS  %s  %s" % c)
        # W115（同上）⑧：声明总数 == len(CASES) + len(控制) —— 抬头与两份源清单同时
        # 对账，杜绝「删控制 + 同步改抬头」的凑数形态（M6 的完整链）。
        if declared is not None and declared != len(cases) + len(SELFTEST_CONTROL_ENTRIES):
            faults.append(
                "抬头声明总数 %d != CASES %d + 循环外控制 %d（删控制凑数嫌疑）"
                % (declared, len(cases), len(SELFTEST_CONTROL_ENTRIES)))
        # W116（外审 P1，判据 ⑨，M8 堵口）：第三独立锚 —— 上面的 ⑤–⑧ 全以解析出的
        # CASES 为参照系，同步删「CASES 一条 + 纸内一条 + 抬头 -1」时四者自洽全绿。
        # 这两条断言只比常量，不与任何解析结果互证 ⇒ 单处理改动必红。
        # 显式路径模式（--selftest-paper）同样生效：历史纸的条数口径也被钉住。
        if len(cases) != EXPECTED_SELFTEST_CASES:
            faults.append(
                "CASES 条数 %d != 独立锚常量 EXPECTED_SELFTEST_CASES=%d"
                "（改 selftest 必须同步 CASES / 本常量 / 纸抬头三处）"
                % (len(cases), EXPECTED_SELFTEST_CASES))
        if declared is not None and declared != EXPECTED_SELFTEST_TOTAL:
            faults.append(
                "抬头声明总数 %d != 独立锚常量 EXPECTED_SELFTEST_TOTAL=%d"
                "（同步删 CASES 与抬头的凑数形态）"
                % (declared, EXPECTED_SELFTEST_TOTAL))

    if not faults:
        print(f"selftest-paper: {disp}  head={head[:12]}…  "
              f"total={declared}  pass={pass_lines}  cases={len(cases)}  自洽 OK")
    return faults


def _paper_wave(abs_path: str):
    """W116（判据 ⑩）：从纸路径反推波号。返回 (wave, why)。

    波号必须由**路径**独立给出（父目录 `w<N>` ⊕ 文件名 `g6_selftest_w<N>.txt` 同号），
    再与纸内 `wave = w<N>` 自指行互证。任一处缺失 / 不同号 ⇒ (None, 原因)。
    """
    parent = os.path.basename(os.path.dirname(abs_path))
    name = os.path.basename(abs_path)
    md = PAPER_WAVE_DIR.match(parent)
    mf = PAPER_FILE.match(name)
    if md is None or mf is None:
        return None, "父目录须为 w<N>、文件名须为 g6_selftest_w<N>.txt（实际 %s/%s）" % (
            parent, name)
    if md.group(1) != mf.group(1):
        return None, "目录波号 w%s 与文件名波号 w%s 不一致" % (md.group(1), mf.group(1))
    return int(md.group(1)), None


def _parse_index_anchors(lines):
    """W116（判据 ⑩/⑪）：解析 index.md 交付锚机器字段（行首锚定、容忍首尾空白）。

    返回 dict，缺失字段值为 None。**解析与值域判定分离**：这里只取原文，
    值域（40 位 hex / pending）由调用方判红，避免「解析出怪值当合法」。
    """
    patterns = {
        "base": INDEX_BASE,
        "code_tree": INDEX_CODE_TREE,
        "final_evidence_tree": INDEX_FINAL_TREE,
        "prev_final_evidence_tree": INDEX_PREV_FINAL,
    }
    fields = {key: None for key in patterns}
    for line in lines:
        for key, pat in patterns.items():
            if fields[key] is None:
                m = pat.match(line)
                if m:
                    fields[key] = m.group(1).strip()
    return fields


def check_paper_binding(paper_path: str, root: str):
    """W116（外审 P1，判据 ⑩）：证据纸 ↔ 代码树绑定，堵 M10「旧纸复制成新波」。

    外审实测 M10：把 `evidence/raw/w114/g6_selftest_w114.txt` 原样复制成
    `evidence/raw/w116/g6_selftest_w116.txt` 后，`latest_selftest_paper` 选中它、
    `check_selftest_paper` 返回 0 FAULT —— W114/W115 的 CASES 相同，⑦⑧ 无法区分
    「本波真产物」与「上一波复制件」。根因：旧判据只看「最大编号目录里有一份内容
    自洽的文本」，不核**来源身份**。本函数把身份钉成三条互证：

      ① 路径波号：父目录 `w<N>` 与文件名 `g6_selftest_w<N>.txt` 必须同号；
      ② 纸内自指：`^wave\\s*=\\s*w(\\d+)\\s*$` 必须存在且 == 路径波号；
      ③ 树绑定：纸 `head`（= 判据锚） == 同目录 index.md 的 `base`；
         纸 `commit`（代码树）↔ index.md 的 `code_tree`（pending ⇒ 纸不得有 commit；
         40hex ⇒ 纸必须载同值 commit）；
      ③′ 内容锚（W117，M10′ 堵口）：纸 `at` ≥ BASE 提交时间（git 可用时；旧纸复制
         即使补写 ①②③ 三行，at 仍是旧时刻 ⇒ 必红）。
      ③″ 时间线锚（W118，E-118-03 堵口）：纸 `at` ≥ 纸内**其余行**最晚时间戳
         （追加内容不更新 at 的三次实锤，本判据机械抓）。
      ④ 静默控制锚（W118，V9 堵口）：g6 纸必须含 SILENT_CONTROL_OK_LINES 清单里的
         每条 OK 行 —— 删掉 run_g10_exc_control 调用（判据自证被移除）必红。

    任一不符 ⇒ FAULT（fail-closed）。只读纸 + 同目录 index.md + git；**只在
    `--selftest-paper-latest` 路径调用** —— 显式 `--selftest-paper` 保留老语义
    （历史纸无这些字段，单纸复核 / 负控用，不得因此判红）。
    """
    faults = []
    abs_path = paper_path if os.path.isabs(paper_path) else os.path.join(root, paper_path)
    disp = display_path(root, abs_path)
    if not os.path.isfile(abs_path):
        return [f"selftest-paper 文件不存在：{disp}"]

    wave, why = _paper_wave(abs_path)
    if why is not None:
        # 路径定位不了波号 ⇒ 后面所有互证都无参照系，直接 fail-closed 收口。
        return [f"纸路径无法定位波号（fail-closed）：{disp} —— {why}"]
    lines = read_bytes(abs_path).decode("utf-8", "replace").splitlines()

    # ② 纸内 wave 自指（M10：复制件带的是旧波的 CASES，自指行是它唯一自曝点）。
    paper_wave = None
    for line in lines:
        m = PAPER_WAVE_SELF.match(line)
        if m:
            paper_wave = int(m.group(1))
            break
    if paper_wave is None:
        faults.append("纸内缺少 wave 自指行（形如 `wave = w<N>`）：%s" % disp)
    elif paper_wave != wave:
        faults.append("wave 自指不符：纸内 w%d != 目录 w%d" % (paper_wave, wave))

    head = None
    for line in lines:
        m = PAPER_HEAD.match(line)
        if m:
            head = m.group(1)
            break
    if head is None:
        faults.append("抬头缺少合法 head = <40位hex> 行（BASE 绑定无法核）")

    paper_commit = None
    for line in lines:
        m = PAPER_COMMIT.match(line)
        if m:
            paper_commit = m.group(1).lower()
            break

    # ① 同目录 index.md 必须存在（没有 index 就没有 BASE / 代码树可比对）。
    index_path = os.path.join(os.path.dirname(abs_path), "index.md")
    if not os.path.isfile(index_path):
        faults.append("同目录 index.md 缺失（纸 ↔ 代码树无法绑定）：%s"
                      % display_path(root, index_path))
        return faults
    idx = _parse_index_anchors(
        read_bytes(index_path).decode("utf-8", "replace").splitlines())
    if idx["base"] is None:
        faults.append("index 缺机器字段 `base = <40位hex>`（或值域不符）：%s"
                      % display_path(root, index_path))
    if idx["code_tree"] is None:
        faults.append("index 缺机器字段 `code_tree = <40位hex | pending>`（或值域不符）：%s"
                      % display_path(root, index_path))

    # ③ 纸 head == index base（同一批的判据锚必须同指一棵树）。
    if head is not None and idx["base"] is not None and head.lower() != idx["base"].lower():
        faults.append("BASE 绑定不符：纸 head=%s… != index base=%s…"
                      % (head[:12], idx["base"][:12]))

    # ③′ W117（判据 ⑩′，M10′ 堵口）：内容锚 —— 纸 `at` 必须 ≥ BASE 的提交时间。
    # 外审实测 M10′：W114 真纸复制后**补写** wave/head/commit 三行即可让 ⑩ 全绿
    # （52 条 PASS 正文跨波相同，无内容差异可锚）。`at` 是第四个必须同步改写的字段：
    # 旧纸的 at 是旧时刻，必然早于新 BASE 的提交时间 ⇒ 本断言必红。
    # W117 审查席 P1 加固：原实现 `paper_at=None` 初始 + 仅非 None 才检查 ⇒
    # **删掉 at 行 / 写坏格式即静默放过**（M10′ 绕过换皮）。现改 fail-closed：
    # git 可用且 base 为 40hex 时，纸必须有**合法** at 行（缺 / 坏格式均 FAULT）；
    # git 不可用（副本树 / 无 .git）⇒ 仍 NOTE 跳过（离线口径，不误伤历史纸）。
    PAPER_AT_LINE = re.compile(r"^\s*at\s*=")
    has_at_line = any(PAPER_AT_LINE.match(line) for line in lines)
    paper_at = None
    at_parse_bad = False
    for line in lines:
        if not PAPER_AT_LINE.match(line):
            continue
        m = PAPER_AT.match(line)
        if m is None:
            at_parse_bad = True
            continue
        try:
            paper_at = datetime.strptime(
                m.group(1), "%Y-%m-%dT%H:%M").replace(tzinfo=timezone.utc).timestamp()
        except ValueError:
            at_parse_bad = True
        break
    if at_parse_bad:
        faults.append("纸 `at` 行格式无法解析（须 YYYY-MM-DDTHH:MMZ）——"
                      "写坏格式是 M10′ 绕过形态，fail-closed")
    if idx["base"] is not None and HEX40.match(idx["base"]):
        if not _git_available(root):
            print("NOTE  paper-binding: git 不可用（副本树/无 .git）—— "
                  "⑩′ at 内容锚跳过（离线口径，登记表/三行绑定仍在）")
        elif not has_at_line:
            faults.append("纸缺 `at = <YYYY-MM-DDTHH:MMZ>` 行（fail-closed："
                          "删 at 行是 M10′ 绕过形态，旧纸改三行即可全绿）")
        elif not at_parse_bad and paper_at is not None:
            base_epoch = _git_commit_epoch(root, idx["base"].lower())
            if base_epoch is None:
                faults.append("BASE 提交时间查询失败（git log %s）⇒ at 内容锚无法核（fail-closed）"
                              % idx["base"][:12])
            elif paper_at < base_epoch:
                faults.append(
                    "纸 at 早于 BASE 提交时间（旧纸复制嫌疑）：at=%s < base=%s 提交"
                    % (datetime.fromtimestamp(paper_at, timezone.utc).strftime("%Y-%m-%dT%H:%MZ"),
                       datetime.fromtimestamp(base_epoch, timezone.utc).strftime("%Y-%m-%dT%H:%MZ")))

    # ③″ 时间线锚（W118，E-118-03 堵口）：at（分钟精度）必须 ≥ 纸内其余行的
    # 最晚时间戳（同按分钟截断）。纸内「追加内容不更新 at」的三次实锤
    # （W116 终态绿纸 at 晚于所在提交 5 分钟、W117 g0 at 早于附表 run 11 小时、
    # W117 终态绿纸 at 晚于纸内工具 ts 7 分钟）都是这个形态。
    # at 本身不可解析时 ⑩′ 已判红，此处不重复。
    if paper_at is not None:
        body_max_min = None
        for line in lines:
            if PAPER_AT_LINE.match(line):
                continue  # 抬头 at 行自身不算内容时间线
            for m in PAPER_BODY_TS.finditer(line):
                try:
                    ts_min = datetime.strptime(
                        m.group(1), "%Y-%m-%dT%H:%M").replace(
                        tzinfo=timezone.utc).timestamp() // 60
                except ValueError:
                    continue
                if body_max_min is None or ts_min > body_max_min:
                    body_max_min = ts_min
        if body_max_min is not None:
            at_min = paper_at // 60
            if at_min < body_max_min:
                faults.append(
                    "纸 at 早于纸内最晚工具时间戳（追加内容未同步更新 at，"
                    "E-118-03）：at=%s < 纸内 ts=%s —— at 必须取最后修改时刻"
                    % (datetime.fromtimestamp(at_min * 60, timezone.utc).strftime(
                        "%Y-%m-%dT%H:%MZ"),
                       datetime.fromtimestamp(body_max_min * 60, timezone.utc).strftime(
                        "%Y-%m-%dT%H:%MZ")))

    # ④ 静默控制锚（W118，V9 堵口）：g6 纸内必须含每条静默控制的 OK 行。
    # run_g10_exc_control 成功不计数（⑨ 冻结锚），删除调用曾零判据察觉 ——
    # 本锚把「控制仍在跑」钉进纸面：纸缺行 ⇒ 控制被删（或 selftest 没跑）⇒ FAULT。
    for pattern in SILENT_CONTROL_OK_LINES:
        if not any(pattern.match(line) for line in lines):
            faults.append(
                "g6 纸缺静默控制 OK 行：%s —— 守卫自证被移除嫌疑"
                "（run_g10_exc_control 被删 / selftest 未跑，fail-closed，V9 堵口）"
                % pattern.pattern.strip())

    # ⑤ 内嵌执行头锚（W119，判据 ⑯-b，E-119-01 子锚 / M10″3 堵口）：
    # selftest 原始输出抬头自带 `arch-guard-selftest: head = <sha>  at = <ISO>`。
    # 外审 M10″3 实测：复制四波前 g6 纸 + 改 wave/head/commit/at 四行 + 手写一行 OK
    # ⇒ W118 的 ⑬ 纸面锚放行（它只查 OK 行是否存在）。内嵌 head 是**复制件带过来的
    # 旧波 BASE**，四条自声明标签改不掉它 ⇒ 本锚要求恰 1 条且 head ∈ {纸 head, 纸 commit}。
    selftest_head = re.compile(
        r"^arch-guard-selftest:\s+head\s*=\s*([0-9a-fA-F]{40})\s+at\s*=\s*(\S+)")
    embedded = []
    for line in lines:
        m = selftest_head.match(line)
        if m:
            embedded.append((m.group(1).lower(), m.group(2)))
    if len(embedded) != 1:
        faults.append(
            "g6 纸内嵌执行头行数 %d != 1（`arch-guard-selftest: head = <40hex> at = <ISO>`；"
            "缺失/重复均 fail-closed，⑯-b）" % len(embedded))
    else:
        emb_head, emb_at = embedded[0]
        allowed_heads = {h for h in (head, paper_commit) if h}
        if emb_head not in {h.lower() for h in allowed_heads}:
            faults.append(
                "g6 内嵌执行头与纸身份不符：内嵌 head=%s… ∉ {纸 head, 纸 commit}"
                "（旧纸复制 + 改四行标签的痕迹，M10″3 堵口，⑯-b）" % emb_head[:12])
        if paper_at is not None:
            try:
                emb_epoch = datetime.strptime(
                    emb_at.rstrip("Z").split("+")[0][:16],
                    "%Y-%m-%dT%H:%M").replace(tzinfo=timezone.utc).timestamp()
            except ValueError:
                faults.append("g6 内嵌执行头 at 无法解析：%r（⑯-b）" % emb_at)
            else:
                if emb_epoch > paper_at:
                    faults.append(
                        "g6 内嵌执行头 at 晚于纸 at（执行时刻在纸最后修改之后，"
                        "时间线矛盾，⑯-b）")

    # ③ 纸 commit ↔ index code_tree（pending 与具体 sha 是两个互斥状态）。
    code_tree = idx["code_tree"]
    if code_tree == "pending":
        if paper_commit is not None:
            faults.append(
                "纸声明了具体代码树而 index 仍 pending：纸 commit=%s…" % paper_commit[:12])
    elif code_tree is not None:
        if HEX40.match(code_tree):
            if paper_commit is None:
                faults.append(
                    "index code_tree=%s… 但纸内缺 `commit = <40位hex>` 行" % code_tree[:12])
            elif paper_commit != code_tree.lower():
                faults.append(
                    "纸 commit 与 index code_tree 不一致：纸=%s… index=%s…"
                    % (paper_commit[:12], code_tree[:12]))
        else:
            faults.append(
                "index `code_tree` 值域不符（须 40 位 hex 或 pending）：%r" % code_tree)
    return faults


def _wave_number(root, wave=None):
    """解析波号：显式值优先，否则取 evidence/raw 最大波号目录；无 ⇒ None。"""
    if wave is not None:
        return int(wave)
    latest = _latest_wave_dir(root)
    return int(latest[1:]) if latest else None


def _paper_at_value(lines):
    """取纸抬头 `at = YYYY-MM-DDTHH:MMZ` 的 epoch 秒（分钟精度）。

    返回 (epoch 或 None, 是否有 at 行, 是否格式坏)。
    """
    at_line = re.compile(r"^\s*at\s*=")
    has_at = any(at_line.match(line) for line in lines)
    for line in lines:
        if not at_line.match(line):
            continue
        m = PAPER_AT.match(line)
        if m is None:
            return None, has_at, True
        try:
            return (datetime.strptime(m.group(1), "%Y-%m-%dT%H:%M")
                    .replace(tzinfo=timezone.utc).timestamp(), has_at, False)
        except ValueError:
            return None, has_at, True
    return None, has_at, False


def check_paper_timeline(root: str, wave=None):
    """W119（判据 ⑩″ 射程真实化，E-119-02 / S1-2 堵口）：对**指定波全部证据纸**行使。

    W118 的 ⑩″ 只挂在 `check_paper_binding`（`--selftest-paper-latest` 发现的 g6 一张纸），
    而外审三次实锤里的两次（W117 g0 纸、终态绿纸）根本不在射程内 —— 本函数把面扩到
    `evidence/raw/w<N>/` 下全部 `g<N>_*.txt` + 终态绿纸（`MANIFEST` 是清单、无 at 行，
    不在面内），并对每张纸行使：

      下界（W118 原判据）：`at` ≥ 纸内其余行最晚 Z 时间戳（分钟截断）；
      上界（W119 新，S2-2 堵口）：`at` ≤ max(文件 mtime, 该文件最后提交时刻) + 容差
        —— at 写未来日期（W117 终态绿纸同型）必红。CI checkout 后 mtime = checkout
        时刻、git 可用时取该文件最后提交时刻，两者都是「纸最长可能存在的时刻」。

    纸缺 `at` 行 / 格式坏 ⇒ FAULT（fail-closed：本波起的证据纸一律带 at）。
    只扫**指定波**（CI 传 `--expect-wave`），不回溯历史波 —— 锁件一字不动。
    """
    n = _wave_number(root, wave)
    if n is None:
        return ["证据纸时间线检查无对象（evidence/raw 下无 w<N> 目录，fail-closed）"]
    wave_dir = os.path.join(root, "evidence", "raw", "w%d" % n)
    if not os.path.isdir(wave_dir):
        return ["--expect-wave %d 指定的证据目录不存在（证据纸时间线 fail-closed）" % n]
    faults = []
    papers = sorted(
        p for p in glob.glob(os.path.join(wave_dir, "*.txt"))
        if EVIDENCE_PAPER.match(os.path.basename(p)))
    if not papers:
        return ["证据目录 w%d 下无证据纸（至少 g6 + 终态绿纸，fail-closed）" % n]
    for path in papers:
        disp = display_path(root, path)
        lines = read_bytes(path).decode("utf-8", "replace").splitlines()
        at_epoch, has_at, bad = _paper_at_value(lines)
        if not has_at:
            faults.append("证据纸缺 `at = <YYYY-MM-DDTHH:MMZ>` 行（fail-closed）：%s" % disp)
            continue
        if bad or at_epoch is None:
            faults.append("证据纸 `at` 行格式无法解析（fail-closed）：%s" % disp)
            continue
        at_min = int(at_epoch) // 60
        body_max_min = None
        for line in lines:
            if re.match(r"^\s*at\s*=", line):
                continue
            for m in PAPER_BODY_TS.finditer(line):
                try:
                    ts_min = int(datetime.strptime(
                        m.group(1), "%Y-%m-%dT%H:%M").replace(
                        tzinfo=timezone.utc).timestamp()) // 60
                except ValueError:
                    continue
                if body_max_min is None or ts_min > body_max_min:
                    body_max_min = ts_min
        if body_max_min is not None and at_min < body_max_min:
            faults.append(
                "证据纸 at 早于纸内最晚时间戳（追加内容未同步更新 at）：%s —— "
                "at=%s < 纸内 ts=%s" % (
                    disp,
                    datetime.fromtimestamp(at_min * 60, timezone.utc).strftime(
                        "%Y-%m-%dT%H:%MZ"),
                    datetime.fromtimestamp(body_max_min * 60, timezone.utc).strftime(
                        "%Y-%m-%dT%H:%MZ")))
        # 上界：纸不可能「在未来被最后写入」。
        bound = os.path.getmtime(path)
        rel = os.path.relpath(path, root).replace("\\", "/")
        rc, text = _git_run(root, ["log", "-1", "--format=%ct", "--", rel])
        if rc == 0 and text.isdigit():
            bound = max(bound, int(text))
        if at_epoch > bound + AT_UPPER_TOLERANCE_SEC:
            faults.append(
                "证据纸 at 晚于文件最后写入/提交时刻（at 写未来，S2-2 堵口）：%s —— "
                "at=%s > 上界=%s" % (
                    disp,
                    datetime.fromtimestamp(at_epoch, timezone.utc).strftime(
                        "%Y-%m-%dT%H:%MZ"),
                    datetime.fromtimestamp(bound, timezone.utc).strftime(
                        "%Y-%m-%dT%H:%MZ")))
    return faults


def check_paper_content_stability(root: str, wave=None):
    """W120（判据 ⑯-d 收尾批内容稳定锚，E-120-03 / 呈主理人 P1-1 堵口）。

    W119 实锤（收尾批自证）：收尾批把 13 张证据纸的 `at` 统一钉值（合法、已登记）
    之外，还把 `g7_secretgate_w119.txt` 的**纸内工具输出时间戳**从
    `w46-local-secret-gate: … at = 2026-12-12T11:32:41Z` 改写成 `…11:23:37Z`，
    且未登记 —— ⑩″ 下界的两个比较端（纸抬头 `at` 与纸内工具 `ts`）同处一个
    仓内可写文件，同改即双绿（外审 C1 实证：同改 + 重算 MANIFEST 后 rc=0）。

    本判据把「收尾批允许改写的字段」钉成白名单：对本波每张在 `code_tree` 提交时
    已存在的证据纸，其 code_tree 版本中除身份行（`commit =` / `at =`）外的每一行，
    必须按原顺序出现在工作树版本中 —— 允许**追加**新行（g0 登记表行 / note 追加、
    `created` 行），不允许**改写 / 删除 / 重排**既有行。g7 型工具 ts 改写 = 改写
    既有行 ⇒ FAULT。**终态绿纸不在本锚面**（`verify_manifests_w<N>_final.txt` 按
    设计在每波收尾批重生成终态数字 —— W119 流程明文「绿纸终态重生成」；其完整性由
    MANIFEST 哈希链 / ⑩″ 时间线 / number-reconcile verify 键行使）。收尾批新建纸
    （code_tree 不存在）⇒ NOTE 跳过。git 不可用 ⇒ NOTE（离线口径，同 ⑩′/⑪″）。
    """
    n = _wave_number(root, wave)
    if n is None:
        return ["证据纸内容稳定锚无对象（evidence/raw 下无 w<N> 目录，fail-closed）"]
    index_path = os.path.join(root, "evidence", "raw", "w%d" % n, "index.md")
    if not os.path.isfile(index_path):
        return ["同波 index.md 缺失（⑯-d 内容稳定锚 fail-closed）"]
    idx = _parse_index_anchors(
        read_bytes(index_path).decode("utf-8", "replace").splitlines())
    code_tree = idx["code_tree"]
    if code_tree is None or not HEX40.match(code_tree):
        print("NOTE  paper-stability: code_tree 为 pending / 缺失（主批阶段），"
              "⑯-d 收尾批内容稳定锚待收尾批回填后行使")
        return []
    if not _git_available(root):
        print("NOTE  paper-stability: git 不可用（副本树/无 .git）—— "
              "⑯-d 收尾批内容稳定锚跳过（离线口径，⑩″ / ⑯-b 仍在）")
        return []
    # W121（M 报告 P2-1 堵口）：code_tree 必须是**真实 git 提交对象**。实测：把 index
    # code_tree 与所有纸 commit 同步改成 40hex 假 sha ⇒ _git_run("show", "<fake>:…")
    # 对每张纸都失败、逐纸走「收尾批新建纸」NOTE + continue ⇒ ⑯-d 整体空转仍 rc=0。
    # 区分「整 sha 不存在」（= 伪造，FAULT）与「单张纸在 code_tree 不存在」（= 收尾批
    # 新建纸，NOTE）—— 前者 fail-closed，后者保留白名单通道。
    rc_obj, _ = _git_run(root, ["cat-file", "-e", code_tree + "^{commit}"])
    if rc_obj != 0:
        return ["⑯-d 内容稳定锚：index code_tree=%s… 不是当前仓库的 git 提交对象"
                "（伪造 sha / 手抄错位必红，fail-closed；假 sha 会让每张纸走"
                "「新建纸」NOTE 从而整锚空转）" % code_tree[:12]]
    wave_dir = os.path.join(root, "evidence", "raw", "w%d" % n)
    papers = sorted(
        p for p in glob.glob(os.path.join(wave_dir, "*.txt"))
        if EVIDENCE_PAPER.match(os.path.basename(p))
        and not re.fullmatch(r"verify_manifests_w\d+_final\.txt",
                             os.path.basename(p)))
    faults = []
    for path in papers:
        disp = display_path(root, path)
        rel = os.path.relpath(path, root).replace("\\", "/")
        rc, base_text = _git_run(root, ["show", "%s:%s" % (code_tree, rel)])
        if rc != 0:
            print("NOTE  paper-stability: %s 在 code_tree 提交时不存在"
                  "（收尾批新建纸，⑯-d 跳过；身份锚 ⑩ / ⑯-b 仍行使）" % disp)
            continue
        base_lines = [ln for ln in base_text.splitlines()
                      if not PAPER_IDENTITY_LINE.match(ln)]
        head_lines = [ln for ln in read_bytes(path).decode("utf-8", "replace").splitlines()
                      if not PAPER_IDENTITY_LINE.match(ln)]
        missing = None
        it = iter(head_lines)
        for need in base_lines:
            if not any(h == need for h in it):
                missing = need
                break
        if missing is not None:
            faults.append(
                "证据纸在收尾批被改写（⑯-d 内容稳定锚，P1-1 堵口）：%s —— "
                "code_tree 版本行「%s」在工作树中丢失 / 被改写 / 重排；"
                "收尾批只允许回填 commit 行、更新 at 行与追加新行" % (disp, missing[:80]))
    return faults


def check_silent_control_script(root: str):
    """W119（判据 ⑬ 升级为脚本锚，E-119-03 / V1 堵口）；W120 函数体锚（E-120-06 / S2-1）。

    W118 的 ⑬ 只要求 g6 纸含 `OK G10` 行 —— 纸是仓内可写文件，手抄一行即可让
    「删掉 run_g10_exc_control 调用」全绿（外审 V1 实证）。本函数把锚下沉到**脚本本体**：
    `scripts/arch-guard-selftest.sh` 必须恰有 1 处定义 + 恰有 1 处顶层调用
    （定义行 `run_g10_exc_control() {` 不计入调用）；删调用 / 注释调用 ⇒ FAULT。
    纸面锚（⑬）保留：两者互为独立面（脚本被删调用 ⇒ 本锚红；纸漏 OK 行 ⇒ 纸锚红）。

    W120（EXT-M S2-1 实测堵口）：只数定义/调用行时，把函数体整段换成 `: # no-op`
    （保留定义行 + 顶层调用行各 1）仍 rc=0 —— 定义/调用计数不验证控制真的跑了守卫。
    本函数追加**函数体实质锚**：定义行到第一个顶格 `}` 之间的函数体必须仍含
    `run_guard`（守卫执行）与 `m_g10_exc`（变异注入）调用；体被掏空 / no-op 化 ⇒ FAULT。
    """
    path = os.path.join(root, "scripts", "arch-guard-selftest.sh")
    if not os.path.isfile(path):
        return ["scripts/arch-guard-selftest.sh 缺失（静默控制脚本锚 fail-closed）"]
    lines = read_bytes(path).decode("utf-8", "replace").splitlines()
    def_line = re.compile(r"^run_g10_exc_control\s*\(\)\s*\{")
    call_line = re.compile(r"^\s*run_g10_exc_control\s*(?:$|#)")
    defs = sum(1 for line in lines if def_line.match(line))
    calls = sum(1 for line in lines
                if call_line.match(line) and not def_line.match(line))
    faults = []
    if defs != 1:
        faults.append("run_g10_exc_control 定义数 %d != 1（脚本结构漂移）" % defs)
    if calls != 1:
        faults.append(
            "run_g10_exc_control 调用数 %d != 1（静默控制被删/被注释，V9/V1 堵口，"
            "判据 ⑬ 脚本锚）" % calls)
    # W120（E-120-06 / EXT-M S2-1 堵口）：函数体实质锚。
    body_lines = []
    in_body = False
    for line in lines:
        if def_line.match(line):
            in_body = True
            continue
        if in_body:
            if line.startswith("}"):
                break
            body_lines.append(line)
    # W121（E 报告 P2-1 堵口）：token 只认**非注释行**。R1 实测：把体内两条实质调用
    # `if ! m_g10_exc "$T"` / `run_guard "$T" "$OUT"` 注成 `# …`（定义行 / 顶层调用 /
    # 纸面 OK 行全不动）⇒ 旧实现 body_text 子串仍在、三面全绿而静默控制已空转 ——
    # 与 W120 刚修的 G24 ② 注释形态同型。Bash 注释 = 首个非空白字符是 `#`；
    # 行尾注释（`run_guard x # y`）仍算代码（与 G24 ② 的行首/行尾双剥口径一致）。
    body_nc = [ln for ln in body_lines if not ln.lstrip().startswith("#")]
    body_nc_text = "\n".join(body_nc)
    for token in ("run_guard", "m_g10_exc"):
        if token not in body_nc_text:
            faults.append(
                "run_g10_exc_control 函数体**非注释行**缺实质调用 `%s`"
                "（空实现 / no-op 化 / 实质调用被注释化，⑬ 脚本锚 S2-1 + W121 注释过滤堵口，"
                "判据 ⑬ 函数体锚）" % token)
    return faults


def _delivery_files(root: str, wave: int):
    """W119 共用：指定波的交付件面（index + dispatch + 验收物 + 交接）。"""
    files = [
        os.path.join(root, "evidence", "raw", "w%d" % wave, "index.md"),
        os.path.join(root, "docs", "w%d-dispatch.md" % wave),
        os.path.join(root, "docs", "analysis", "w%d-acceptance.md" % wave),
    ]
    files.extend(sorted(glob.glob(
        os.path.join(root, "docs", "handoff-*-wave%d.md" % wave))))
    return [p for p in files if os.path.isfile(p)]


def check_claim_wording(root: str, wave=None):
    """W119（判据 ⑮，E-119-08 / S2-5 堵口）；W120 扩语义族（E-120-07 / S2-4 堵口）。

    离线副本树实跑固定输出两条 git NOTE（⑩′ / ⑪″ 跳过），但 W118 交付件仍写
    「全链零 FAULT」。本判据：指定波交付件里每处宣称强度高于场景强度的措辞
    （`UNBOUNDED_CLAIM_RE` 语义族：全链零 FAULT / 零 FAULT / 全链 0 FAULT /
    全链零FAULT 等）所在行必须同时带限定语（`声明绑定` 或 `条件成立`），
    否则 FAULT —— 把裁决文本里的降级写进交付件本体，并由机器守。
    W119 的精确字符串锚被外审实测以三种改写绕过（「全链 0 FAULT」「零 FAULT」
    「全链零FAULT」均 rc=0），W120 起改语义族正则。
    """
    n = _wave_number(root, wave)
    if n is None:
        return ["措辞锚无对象（evidence/raw 下无 w<N> 目录，fail-closed）"]
    faults = []
    for path in _delivery_files(root, n):
        disp = display_path(root, path)
        for lineno, line in enumerate(
                read_bytes(path).decode("utf-8", "replace").splitlines(), 1):
            m = UNBOUNDED_CLAIM_RE.search(line)
            if m is None:
                continue
            if any(marker in line for marker in BOUNDED_MARKERS):
                continue
            faults.append(
                "宣称强度未限定：%s（%s:%d）—— 「%s」必须同行带「声明绑定」或"
                "「条件成立」限定（⑮，E-119-08 / E-120-07）"
                % (disp, disp, lineno, m.group(0)))
    return faults


def check_no_future_waves(root: str):
    """W119（判据 ⑫ 全仓钉波，E-119-06 / S2-1 堵口）：无 flag 全仓扫描不得纳入未来波。

    W118 实测：构造自洽 `evidence/raw/w120/` 假链后，收尾批绿纸同款的无 flag 命令
    `verify-manifests.py` 返回 rc=0 且把假链判 OK（manifests=61）。本函数读
    `.github/workflows/build.yml` 的 `CURRENT_WAVE` 常量，若 evidence/raw 下存在
    波号更大的目录 ⇒ FAULT（未登记未来波 / 假链）。
    """
    path = os.path.join(root, ".github", "workflows", "build.yml")
    if not os.path.isfile(path):
        return ["build.yml 缺失（CURRENT_WAVE 无法核，⑫ fail-closed）"]
    m = CI_CURRENT_WAVE.search(read_bytes(path).decode("utf-8", "replace"))
    if m is None:
        return ["build.yml 缺 CURRENT_WAVE 常量（⑫ 钉波 fail-closed）"]
    current = int(m.group(1))
    raw_dir = os.path.join(root, "evidence", "raw")
    if not os.path.isdir(raw_dir):
        return []
    faults = []
    for name in sorted(os.listdir(raw_dir)):
        wm = re.fullmatch(r"w(\d+)", name)
        if wm and os.path.isdir(os.path.join(raw_dir, name)) and int(wm.group(1)) > current:
            faults.append(
                "证据目录波号 w%s > CURRENT_WAVE %d（未登记未来波 / 假链，"
                "⑫ 全仓钉波 fail-closed）" % (wm.group(1), current))
    return faults


def _latest_wave_dir(root: str):
    """W116（判据 ⑪）：返回 evidence/raw 下最大波号目录名（如 `w115`）；无则 None。"""
    raw_dir = os.path.join(root, "evidence", "raw")
    if not os.path.isdir(raw_dir):
        return None
    best = None
    best_n = -1
    for name in os.listdir(raw_dir):
        m = re.fullmatch(r"w(\d+)", name)
        if not m or not os.path.isdir(os.path.join(raw_dir, name)):
            continue
        n = int(m.group(1))
        if n > best_n:
            best_n, best = n, name
    return best


def _section_five_hex(root: str):
    """W116（判据 ⑪ 外部锚）：收集 docs/w105-dispatch.md §五 表行**第三列**的 hex 记号。

    口径（W117 收紧，E-117-01）：
      - 只认以 `|` 起首的表格行（容忍前导空白）；按 `|` 分割，去掉首尾 `|` 后取
        **第 3 个单元格**（索引 2 = head 列）；
      - 单元格整体须为 **40 位 hex**（`^[0-9a-f]{40}$`，忽略大小写；W116 的 7–40 位
        口径留下「第 8–40 位手抄错一位不红」的 28-bit 缺口，W117 起登记表全列
        40 位 hex、本正则同步收紧），
        去首尾空白 + 反引号 + 加粗标记后再判；
      - run id 列（第 1 格）、说明文字里的 sha 一律不进集合；
      - 表头 / 分隔行（`|---`）的第三格不是 hex，自然落空。

    返回小写字符串集合；契约文件缺失 ⇒ None（调用方 fail-closed）。
    只取 §五 段（`^## 五、` 起、下一个 `^## ` 止），避免把全文散落的 sha 当外部真值。
    """
    path = os.path.join(root, DISPATCH_CONTRACT)
    if not os.path.isfile(path):
        return None
    lines = read_bytes(path).decode("utf-8", "replace").splitlines()
    in_section = False
    found = set()
    for line in lines:
        if not in_section:
            if CI_SECTION_FIVE.match(line):
                in_section = True
            continue
        if MD_SECTION.match(line):  # 下一个二级标题 ⇒ §五 结束
            break
        if not line.lstrip().startswith("|"):
            continue
        cells = line.strip().strip("|").split("|")
        if len(cells) < 3:
            continue
        cell = cells[2].strip().strip("*").strip("`").strip()
        if TABLE_HEX_CELL.match(cell):
            found.add(cell.lower())
    return found


def _git_run(root: str, args, timeout=15):
    """在 root 跑一条 git 命令，返回 (rc, stdout)；git 不可用 / 超时 ⇒ (None, '')。"""
    try:
        out = subprocess.run(["git"] + args, cwd=root, capture_output=True,
                             text=True, timeout=timeout)
    except Exception:  # noqa: BLE001 — 无 git / 权限 / 超时一律走降级
        return None, ""
    return out.returncode, out.stdout.strip()


def _git_available(root: str) -> bool:
    rc, _ = _git_run(root, ["rev-parse", "--git-dir"])
    return rc == 0


def _git_commit_epoch(root: str, sha: str):
    """sha 的提交时间（epoch 秒）；git 不可用 / 查询失败 ⇒ None（调用方降级）。"""
    rc, text = _git_run(root, ["log", "-1", "--format=%ct", sha])
    if rc != 0 or not text.isdigit():
        return None
    return int(text)


def check_placeholders(root: str, wave=None):
    """W118（E-118-01，判据 ⑭）：权威交付件占位字面 fail-closed 扫描。

    扫描范围 = 最新波（或 expect_wave 指定波）的 `index.md` + `docs/w<N>-dispatch.md`
    + `docs/analysis/w<N>-acceptance.md` + `docs/handoff-*-wave<N>.md`（存在才扫）。
    字面族：`*_PLACEHOLDER` / 大写 `*_SHA`（allowlist 放行已知合法 CI 常量名）。
    指定波（显式或 latest 推得）的**证据目录不存在** ⇒ FAULT（fail-closed，
    与 check_index_anchors 的 M13′ 堵口同语义）。
    缺席的交付件不在此判（dispatch / 验收物缺失由验收对账与交接判据管）。
    """
    if wave is None:
        wave_dir = _latest_wave_dir(root)
        if wave_dir is None:
            return ["evidence/raw 下无 w<N> 证据目录（占位符扫描无对象，fail-closed）"]
        wave = wave_dir[1:]
    if not os.path.isdir(os.path.join(root, "evidence", "raw", "w%s" % wave)):
        return ["--expect-wave %s 指定的证据目录不存在（占位符扫描 fail-closed）" % wave]
    n = int(wave)
    files = _delivery_files(root, n)
    # W119（E-119-04 扩面）：证据侧同样入面 —— numbers.json / 全部证据纸（含绿纸）。
    wave_dir = os.path.join(root, "evidence", "raw", "w%d" % n)
    files.append(os.path.join(wave_dir, "numbers.json"))
    files.extend(sorted(
        p for p in glob.glob(os.path.join(wave_dir, "*.txt"))
        if EVIDENCE_PAPER.match(os.path.basename(p))))
    faults = []
    for path in files:
        if not os.path.isfile(path):
            continue
        faults.extend(_placeholder_faults(
            display_path(root, path),
            read_bytes(path).decode("utf-8", "replace").splitlines()))
    # 台账只扫**本波段**（`### W<N> 段` 起、下一个 `### W` 止）：历史段的 PENDING
    # 叙述引用（「W116 该值已回填」）不误伤，本波段内的占位/机器数字 PENDING 必红。
    ledger = os.path.join(root, "docs", "06-deferred-ledger.md")
    if os.path.isfile(ledger):
        faults.extend(_ledger_section_placeholder_faults(root, ledger, n))
    return faults


def _placeholder_faults(disp: str, lines, base_lineno: int = 1):
    """占位字面 + `<指标>=PENDING` 两类形态的统一扫描（W119 扩面共用）。

    `base_lineno` 供台账段复用：段内行一次性扫描时行号仍指向**文件真实行号**
    （W119 自检修正：旧实现逐行调用会把行号恒报 1，外审按行号复核会扑空）。
    """
    faults = []
    for offset, line in enumerate(lines):
        lineno = base_lineno + offset
        for m in PLACEHOLDER_TOKEN.finditer(line):
            token = m.group(0)
            if token in PLACEHOLDER_ALLOWLIST:
                continue
            faults.append(
                "交付件占位字面：%s（%s:%d）—— 权威面不得残留占位符"
                "（应写具体值；勘误引用也不得复写字面）" % (token, disp, lineno))
        m2 = PLACEHOLDER_PENDING_ASSIGN.search(line)
        if m2 is not None:
            faults.append(
                "机器数字仍是 PENDING：%s（%s:%d）—— 该格必须写实取值"
                "（W116 台账同型缺陷，E-119-04）" % (m2.group(0), disp, lineno))
    return faults


def _ledger_section_placeholder_faults(root: str, path: str, wave: int):
    """只扫台账 `### W<N> 段` 到下一个 `### W` 之间的行（W119）。"""
    disp = display_path(root, path)
    lines = read_bytes(path).decode("utf-8", "replace").splitlines()
    start_pat = re.compile(r"^###\s+W%d\s+段" % wave)
    any_section = re.compile(r"^###\s+W\d+\s+段")
    faults = []
    inside = False
    lineno = 0
    section = []
    for lineno, line in enumerate(lines, 1):
        if not inside:
            if start_pat.match(line):
                inside = True
            continue
        if any_section.match(line):
            break
        section.append((lineno, line))
    if section:
        # 段内连续块一次性扫描：行号 = 文件真实行号（段首为基准）。
        base = section[0][0]
        faults.extend(_placeholder_faults(disp, [l for _n, l in section], base))
    # 段存在性：本波必须已有台账段（否则扫描面为空 = 空转）。
    if not any(start_pat.match(line) for line in lines):
        faults.append("台账缺 W%d 段（占位符扫描无对象，fail-closed）" % wave)
    return faults


def check_index_anchors(root: str, expect_wave=None):
    """W116（外审 P1，判据 ⑪）：交付锚三术语 + 承接链外部对账。

    背景（外审 P1）：W115 index ① 的「最终证据树」写的是散文「本收尾批提交 sha
    （外审按 HEAD 取…）」，**没有具体 sha** —— 一推送，「按 HEAD 取」就取到下一批；
    且「交付锚」一词在树内有四种含义，同一术语不同判据面。

    本判据把交付锚收敛成四个**机器字段**（行首锚定、容忍首尾空白），只作用于
    evidence/raw 下**最大波号**目录的 index.md：

      `base = <40hex>`                    本批基线（与 g6 纸 head 互证，见 ⑩）
      `code_tree = <40hex | pending>`     代码树（外审按此取改动 diff）
      `final_evidence_tree = <40hex | pending>`  本批证据终态（自指悖论 ⇒ pending）
      `prev_final_evidence_tree = <40hex>`        **上一批**的最终证据树（链式承接）

    链式闭包：提交不能包含自己的 sha，故每批终态由**下一批**承接 —— 每批必须把
    上一批的收尾批 commit 钉成具体 sha，永不自指、永不回改锁件。

    外部锚（W117 两层，E-117-01）：
      ① 登记表全串对账（离线可用）：`prev_final_evidence_tree` **全 40 位**必须在
         `docs/w105-dispatch.md` §五 登记表内命中（W116 只比前 7 位 —— 第 8–40 位
         手抄错一位不红，外审实测改末位 + 重生成 MANIFEST 全绿）；登记表 head 列
         已全量回填 40 位 hex。
      ② git 对象库锚（git 可用时，CI 生效）：`prev` 必须真实存在于对象库
         （`git cat-file -e <prev>^{commit}`）且是当前 HEAD 的祖先
         （`git merge-base --is-ancestor`）—— 伪造 sha / 指向无关提交必红。
         副本树 / 无 .git 环境 ⇒ NOTE 跳过（离线口径，① 仍在）。

    只读 index.md + 契约登记表 + git 对象库；不读网络。

    W118（E-118-02 / S2-1 堵口）：`expect_wave` 给定时（CI `--expect-wave`）**按波号
    取目录**，不再 `_latest_wave_dir` 浮动发现 —— 伪造更大波号自洽假链（M13′）时，
    index 锚仍查期望波，不会被拖走。不传时保留旧口径（离线复核最新波）。
    """
    faults = []
    if expect_wave is not None:
        wave_dir = "w%s" % expect_wave
        if not os.path.isdir(os.path.join(root, "evidence", "raw", wave_dir)):
            return ["--expect-wave %s 指定的证据目录不存在（fail-closed，M13′ 堵口）"
                    % wave_dir]
    else:
        wave_dir = _latest_wave_dir(root)
        if wave_dir is None:
            return ["evidence/raw 下无 w<N> 证据目录（交付锚无法核，fail-closed）"]
    index_path = os.path.join(root, "evidence", "raw", wave_dir, "index.md")
    disp = display_path(root, index_path)
    if not os.path.isfile(index_path):
        return ["最大波目录 %s 缺 index.md（交付锚无法核，fail-closed）" % wave_dir]
    idx = _parse_index_anchors(
        read_bytes(index_path).decode("utf-8", "replace").splitlines())

    for key in ("base", "code_tree", "final_evidence_tree", "prev_final_evidence_tree"):
        if idx[key] is None:
            allowed = ("40 位 hex" if key in ("base", "prev_final_evidence_tree")
                       else "40 位 hex 或 pending")
            faults.append(
                "交付锚缺机器字段 `%s`（行首锚定，值须 %s）：%s" % (key, allowed, disp))

    # 值域：两个「树」字段允许 pending；base / prev 的 40hex 已由解析正则把住。
    for key in ("code_tree", "final_evidence_tree"):
        value = idx[key]
        if value is not None and value != "pending" and not HEX40.match(value):
            faults.append("交付锚 `%s` 值域不符（须 40 位 hex 或 pending）：%r" % (key, value))

    # 链式闭包：本批终态 pending ⇒ 上一批终态必须是具体 sha（承接不断链）。
    prev_tree = idx["prev_final_evidence_tree"]
    if idx["final_evidence_tree"] == "pending" and prev_tree is None:
        faults.append(
            "final_evidence_tree=pending 但 prev_final_evidence_tree 缺失/非 40hex"
            "（承接链断：每批必须钉住上一批的最终证据树）")

    # W119（⑯-c 承接幂等锚，E-119-01 子锚）：链式承接的**定义式** —— 上一批最终证据树
    # 就是本批 BASE。外审 M11′ 实测：把 w105 双 run head 列与 index `prev` 同步改成
    # 本波**主批** sha（M11′「上一批收尾批」被换成本波主批）⇒ ⑪ 全绿、git 祖先检查全过。
    # 本断言只比两个仓内字段：prev != base ⇒ 必红；若连 base 一起改，则 ⑩ 的
    # 「纸 head == index base」与纸内 wave/at 链同时红（两值同改不能双绿）。
    if (prev_tree is not None and idx["base"] is not None
            and HEX40.match(prev_tree) and HEX40.match(idx["base"])
            and prev_tree.lower() != idx["base"].lower()):
        faults.append(
            "承接链幂等破坏：prev_final_evidence_tree=%s… != base=%s…"
            "（上一批最终证据树必须等于本批 BASE，⑯-c）"
            % (prev_tree[:12], idx["base"][:12]))

    # 外部锚①：prev 全 40 位必须在契约㉒ 登记表（w105 §五）命中（W117 收紧，不再是前 7 位）。
    if prev_tree is not None and HEX40.match(prev_tree):
        registry = _section_five_hex(root)
        if registry is None:
            faults.append(
                "契约登记表缺失（%s）⇒ 承接链无外部真值（fail-closed）" % DISPATCH_CONTRACT)
        else:
            if prev_tree.lower() not in registry:
                faults.append(
                    "承接链未在契约㉒ 登记表命中（全 40 位比对）：prev_final_evidence_tree=%s…"
                    "（不在 %s §五；表值 = 公开 API 实取 run head_sha，全列 40 位 hex）"
                    % (prev_tree[:12], DISPATCH_CONTRACT))
            # 外部锚②：git 对象库（CI 有全量历史 ⇒ 生效；副本树 ⇒ NOTE 降级）。
            if not _git_available(root):
                print("NOTE  index-anchors: git 不可用（副本树/无 .git）—— "
                      "⑪″ git 对象库锚跳过（离线口径，登记表全串对账仍在）")
            else:
                rc, _ = _git_run(root, ["cat-file", "-e", prev_tree + "^{commit}"])
                if rc != 0:
                    faults.append(
                        "承接链 sha 不在 git 对象库：prev=%s…（伪造 / 手抄错位必红）"
                        % prev_tree[:12])
                else:
                    rc2, _ = _git_run(root, ["merge-base", "--is-ancestor",
                                             prev_tree, "HEAD"])
                    if rc2 == 1:
                        faults.append(
                            "承接链 sha 不是当前 HEAD 祖先：prev=%s…（链式承接断裂）"
                            % prev_tree[:12])
                    elif rc2 != 0:
                        faults.append(
                            "git merge-base 执行失败（rc=%s）⇒ 承接链无法核验（fail-closed）" % rc2)

    # W121（M 报告 P2-1 同源堵口）：code_tree 为 40hex 时必须是真实 git 对象且为
    # HEAD 祖先 —— check_index_anchors 此前只验 prev，不验 code_tree（M 报告 P1 事实链
    # 第 1 条：假 sha 让 ⑯-d 逐纸 NOTE 跳过，本锚与 ⑯-d 双面堵）。主批阶段 pending ⇒ 跳过；
    # 收尾批回填主批 sha ⇒ 主批必是收尾批祖先。
    code_tree = idx["code_tree"]
    if (code_tree is not None and code_tree != "pending"
            and HEX40.match(code_tree) and _git_available(root)):
        rc_ct, _ = _git_run(root, ["cat-file", "-e", code_tree + "^{commit}"])
        if rc_ct != 0:
            faults.append(
                "交付锚 code_tree=%s… 不在 git 对象库（伪造 / 手抄错位必红，fail-closed）"
                % code_tree[:12])
        else:
            rc_ca, _ = _git_run(root, ["merge-base", "--is-ancestor", code_tree, "HEAD"])
            if rc_ca == 1:
                faults.append(
                    "交付锚 code_tree=%s… 不是当前 HEAD 祖先（代码树漂移 / 指向无关提交）"
                    % code_tree[:12])
            elif rc_ca != 0:
                faults.append(
                    "git merge-base 执行失败（rc=%s）⇒ code_tree 无法核验（fail-closed）" % rc_ca)
    return faults


def repo_root() -> str:
    here = os.path.dirname(os.path.abspath(__file__))
    return os.path.dirname(here)


def head_sha() -> str:
    try:
        out = subprocess.run(
            ["git", "rev-parse", "HEAD"], capture_output=True, text=True, timeout=10
        )
        if out.returncode == 0:
            return out.stdout.strip()
    except Exception:  # noqa: BLE001 — 无 git 环境（selftest 副本）走占位符
        pass
    return "<non-git-tree>"


def read_bytes(path: str) -> bytes:
    with open(path, "rb") as f:
        return f.read()


def normalized(data: bytes) -> bytes:
    """LF 归一：仅把 CRLF 折成 LF（与 git text eol=lf 的 clean 行为一致）。"""
    return data.replace(b"\r\n", b"\n")


def _safe_rel(path_text: str, root: str, base: str):
    """返回 (abs_path, repo_relative)；越界 / 绝对路径 / `..` 返回 None。"""
    raw = path_text.strip().replace("\\", "/")
    if not raw:
        return None
    if os.path.isabs(raw) or re.match(r"^[A-Za-z]:/", raw) or raw.startswith("//"):
        return None
    if any(part == ".." for part in raw.split("/")):
        return None
    abs_path = os.path.normpath(os.path.join(base, raw))
    root_abs = os.path.abspath(root)
    try:
        if os.path.commonpath([root_abs, os.path.abspath(abs_path)]) != root_abs:
            return None
    except ValueError:
        return None
    rel = os.path.relpath(abs_path, root_abs).replace("\\", "/")
    return abs_path, rel


def self_ref_path(manifest_path: str):
    m = MANIFEST_NAME.search(os.path.basename(manifest_path))
    if not m:
        return None
    wave = m.group(1)
    return f"evidence/raw/w{wave}/verify_manifests_w{wave}.txt"


def declared_count(text: str):
    for line in text.splitlines()[:20]:
        m = DECLARED_COUNT.search(line)
        if m:
            return int(m.group(1))
    return None


def parse_manifest(manifest_path: str, root: str):
    """解析清单。返回 dict(rows, selfref, faults, declared)。

    rows 元素：hash / bytes / abs / rel / label / selfref。
    """
    raw = read_bytes(manifest_path).decode("utf-8", "replace")
    base = os.path.dirname(manifest_path)
    declared = declared_count(raw)
    own = self_ref_path(manifest_path)
    rows = []
    faults = []
    backslash_rows = []
    for lineno, line in enumerate(raw.splitlines(), 1):
        s = line.strip()
        if not s or s.startswith("#") or s.startswith(">") or s.startswith("----"):
            continue
        mm = NEW_ROW.match(s)
        if mm:
            # W83（外审 P3-5 兜底）：清单路径必须正斜杠（W76 台账起口径）。
            # 旧版在 _safe_rel 里静默 `replace("\\","/")` 归一 ⇒ W79（13 处）/
            # W82（18 处）反斜杠清单照样 rc=0，纸面路径不可直接复制复核。
            # 归一保留（历史件不判红，W29 字节冻结），但**登记为可见故障之外的
            # 提示行**，并在 summary 里计数 ⇒ 「静默归一」变「可观测」。
            if "\\" in mm.group(3):
                backslash_rows.append(lineno)
            target = _safe_rel(mm.group(3), root, root)
            if target is None:
                faults.append(f"line {lineno}: 路径非法或越界：{mm.group(3)[:80]}")
                continue
            abs_path, rel = target
            rows.append(
                {
                    "hash": mm.group(1),
                    "bytes": int(mm.group(2)),
                    "abs": abs_path,
                    "rel": rel,
                    "label": rel,
                    "selfref": rel == own,
                }
            )
            continue
        mo = OLD_ROW.match(s)
        if mo:
            target = _safe_rel(mo.group(1), root, base)
            if target is None:
                faults.append(f"line {lineno}: 路径非法或越界：{mo.group(1)[:80]}")
                continue
            abs_path, rel = target
            rows.append(
                {
                    "hash": mo.group(2),
                    "bytes": None,
                    "abs": abs_path,
                    "rel": rel,
                    "label": rel,
                    "selfref": rel == own,
                }
            )
            continue
        if HEX64_AT_START.match(s) or PIPE_NUMBER.match(s):
            faults.append(f"line {lineno}: 行形态无法解析（拒绝静默跳过）：{s[:100]}")
    seen = {}
    for row in rows:
        if row["rel"] in seen:
            faults.append(f"重复路径：{row['rel']}（line {seen[row['rel']]} 与后续行）")
        else:
            seen[row["rel"]] = "?"
    if not rows:
        faults.append("零可解析行（格式变了？改格式必须先改本工具）")
    if declared is not None and declared != len(rows):
        faults.append(f"件数声明 {declared} != 实际解析行数 {len(rows)}")
    return {"rows": rows, "faults": faults, "declared": declared,
            "backslash_rows": backslash_rows}


def verify_rows(rows):
    """返回 (ok, bad, selfref)。selfref 行只计数、不校验（工具输出不得自证）。"""
    ok = 0
    bad = []
    selfref = 0
    for row in rows:
        if row["selfref"]:
            selfref += 1
            continue
        rel = row["rel"]
        abs_path = row["abs"]
        if not os.path.isfile(abs_path):
            bad.append(f"MISSING  {rel}  （清单声明存在、工作树不存在）")
            continue
        data = read_bytes(abs_path)
        ext = os.path.splitext(abs_path)[1].lower()
        if ext in BINARY_EXTS:
            calc, calcn, algo = data, len(data), "raw"
        else:
            calc = normalized(data)
            calcn = len(calc)
            algo = "lf-norm"
        digest = hashlib.sha256(calc).hexdigest()
        if digest != row["hash"]:
            bad.append(
                f"BAD(hash)  {rel}  declared={row['hash'][:12]}/{row['bytes']}  "
                f"actual={digest[:12]}/{calcn}  algo={algo}"
            )
            continue
        if row["bytes"] is not None and str(calcn) != str(row["bytes"]):
            bad.append(
                f"BAD(bytes)  {rel}  declared={row['bytes']}  actual={calcn}  algo={algo}"
            )
            continue
        if ext not in BINARY_EXTS:
            nul = data.count(b"\x00")
            if nul:
                bad.append(
                    f"BAD(nul)  {rel}  含 {nul} 个 NUL 字节（文本证据不可 grep；"
                    "W72 g3_selftest 前科，重跑取证时避免 pty/tee 混入）"
                )
                continue
        ok += 1
    return ok, bad, selfref


def verify_manifest(manifest_path: str, root: str):
    parsed = parse_manifest(manifest_path, root)
    ok, bad, selfref = verify_rows(parsed["rows"])
    return {
        "rows": len(parsed["rows"]),
        "ok": ok,
        "bad": bad,
        "selfref": selfref,
        "faults": parsed["faults"],
        "declared": parsed["declared"],
        "backslash_rows": parsed.get("backslash_rows") or [],
    }


def latest_selftest_paper(root: str):
    """W114（外审 P1，判据机器化）+ W115（EXT-B P3-2 / EXT-C P2-2，M7）+ W116（M9）。

    自动发现**最新波**的 g6 纸：扫 `evidence/raw/w<N>/g6_selftest_w<N>.txt`。
    fail-closed 四态（任一命中 ⇒ None，调用方判 FAULT，不得静默回退旧纸）：
      ① 证据目录不存在 / 无任何 g6 纸；
      ② **目录号对齐（W115 新增）**：`evidence/raw/` 下最大波号目录 W 里没有
         `g6_selftest_W.txt` —— 新批建了证据目录却没放 g6 纸（EXT-C 变异 M7 实测：
         旧版回退上一波纸并全绿，新批纸静默漏检）；
      ③ 批粒度跳跃（W115 新增）：新波目录名跳号（如 w114 → w120）时同样按最大
         目录号对齐 —— 「最新批目录必须有自己的 g6 纸」与波号连续性无关；
      ④ **证据目录完整性（W116 新增，M9 堵口）**：被选中的波目录里必须同时有
         `MANIFEST_w<N>.txt`。EXT 实测 M9：在 `evidence/raw/` 建一个**更大波号**
         目录、只放一份合规复制纸 ⇒ 本波真缺陷纸漏检。证据目录没有清单 ⇒
         该批未成形，按无纸处理（fail-closed）。
    """
    raw_dir = os.path.join(root, "evidence", "raw")
    if not os.path.isdir(raw_dir):
        return None
    best = None
    best_n = -1
    max_dir_n = -1
    for name in os.listdir(raw_dir):
        m = re.fullmatch(r"w(\d+)", name)
        if not m:
            continue
        n = int(m.group(1))
        if n > max_dir_n:
            max_dir_n = n
        cand = os.path.join(raw_dir, name, f"g6_selftest_w{n}.txt")
        if n > best_n and os.path.isfile(cand):
            best = cand
            best_n = n
    if best is None:
        return None
    # M7 堵口：最新批目录（最大 wN）必须有自己的 g6 纸；best 只认「有纸的最大号」，
    # 若它小于最大目录号 ⇒ 新批目录缺纸 ⇒ fail-closed（不回退旧纸静默绿）。
    if best_n < max_dir_n:
        return None
    # M9 堵口：被选中的波目录必须同时有 MANIFEST（证据目录成形的前提）。
    if not os.path.isfile(os.path.join(raw_dir, f"w{best_n}", f"MANIFEST_w{best_n}.txt")):
        return None
    return best


def main() -> int:
    wave = None
    selftest_paper = None
    paper_latest = False
    expect_wave = None
    args = sys.argv[1:]
    i = 0
    while i < len(args):
        a = args[i]
        if a == "--wave" and i + 1 < len(args):
            wave = args[i + 1]
            i += 2
        elif a.startswith("--wave="):
            wave = a.split("=", 1)[1]
            i += 1
        elif a == "--selftest-paper" and i + 1 < len(args):
            selftest_paper = args[i + 1]
            i += 2
        elif a.startswith("--selftest-paper="):
            selftest_paper = a.split("=", 1)[1]
            i += 1
        elif a == "--selftest-paper-latest":
            paper_latest = True
            i += 1
        elif a == "--expect-wave" and i + 1 < len(args):
            expect_wave = args[i + 1]
            i += 2
        elif a.startswith("--expect-wave="):
            expect_wave = a.split("=", 1)[1]
            i += 1
        else:
            print("usage: python scripts/verify-manifests.py [--wave N] "
                  "[--selftest-paper PATH] [--selftest-paper-latest] "
                  "[--expect-wave N]", file=sys.stderr)
            return 2

    root = repo_root()
    os.chdir(root)
    pattern = f"evidence/raw/w{wave or '*'}/MANIFEST_w{wave or '*'}.txt"
    manifests = sorted(glob.glob(pattern))
    if not manifests:
        print(f"FAULT: 未找到清单（pattern={pattern}）—— 段/目录改名时不得当通过", file=sys.stderr)
        return 2

    print(f"verify-manifests: head = {head_sha()}  ts = "
          f"{datetime.now(timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ')}")

    total_ok = total_bad = total_rows = total_selfref = total_faults = 0
    total_backslash = 0
    for m in manifests:
        result = verify_manifest(m, root)
        total_rows += result["rows"]
        total_ok += result["ok"]
        total_bad += len(result["bad"])
        total_selfref += result["selfref"]
        total_faults += len(result["faults"])
        bs = len(result.get("backslash_rows") or [])
        total_backslash += bs
        state = "OK" if not result["bad"] and not result["faults"] else "BAD"
        # W76（外审 P2-4 根因修复）：glob 在 Windows 上用 os.sep 拼非通配段 ⇒ 输出里出现
        # `evidence/raw\w59\MANIFEST_w59.txt` 这类混合分隔符，纸面路径无法直接复制复核。
        # 只在**展示层**归一为 POSIX `/`：解析侧 `_safe_rel` 早已把 `\` 折成 `/`，判定语义零变化。
        disp = m.replace(os.sep, "/") if os.sep != "/" else m
        print(
            f"  {disp}  rows={result['rows']}  verified={result['ok']}  "
            f"selfref={result['selfref']}  backslash={bs}  {state}"
        )
        for fault in result["faults"]:
            print(f"      FAULT  {fault}")
        for bad in result["bad"]:
            print(f"      {bad}")

    rc = 2 if total_faults else (0 if total_bad == 0 else 1)
    # W85（外审 R4 建议 2 / B-2）：summary 计数机器对账不变式（与 check-anchors
    # 五元组同物种）。逐行分桶后每一行必有归属 ⇒ rows == ok + bad + selfref 恒成立
    # （faults 行在分桶前已 continue、不进 rows；bad 行含 MISSING/BAD(hash)/BAD(bytes)/
    # BAD(nul) 四形态）。全仓 26 份 manifest 预核验逐份成立（411 == 410 + 0 + 1）。
    # 不变式破坏 = 解析或分桶逻辑改坏 ⇒ 判红（rc=2），不得静默。
    if total_rows != total_ok + total_bad + total_selfref:
        print(
            f"FAULT: 不变式破坏 rows({total_rows}) != "
            f"ok({total_ok}) + bad({total_bad}) + selfref({total_selfref})"
            , file=sys.stderr
        )
        return 2
    print(
        f"summary: manifests={len(manifests)} rows={total_rows} ok={total_ok} "
        f"bad={total_bad} selfref={total_selfref} faults={total_faults} "
        f"backslash={total_backslash}  rc={rc}"
    )
    # W119（判据 ⑫，E-119-06 / S2-1 堵口）：**无 flag 的全仓模式**（收尾批绿纸同款
    # 命令）不得把「未登记的未来波目录」纳入终态口径 —— W118 实测自洽 w120 假链
    # 被无 flag 扫描判 OK（manifests=61）。钉波来源 = build.yml 的 CURRENT_WAVE。
    if wave is None:
        future_faults = check_no_future_waves(root)
        for fault in future_faults:
            print(f"FAULT  future-waves: {fault}")
        if future_faults:
            rc = 2 if rc == 0 else rc
    # W104（ⓒ）：附加纸内自洽校验。不传参数时此段不执行 ⇒ 老波 26 份差集口径零变化。
    # W114（外审 P1，判据机器化）：`--selftest-paper-latest` 由 CI 调用 —— 自动发现
    # 最新波 g6 纸并跑同一判据，把「每波纸是否被判据检查」从人工动作变成推送门禁；
    # 显式路径形态保留（g8 纸正/负控、单纸复核用），老波零变化。
    if paper_latest:
        discovered = latest_selftest_paper(root)
        if discovered is None:
            print("FAULT  selftest-paper-latest: 未找到合规 g6 纸"
                  "（最大波目录缺 g6 纸 / 缺 MANIFEST_w<N>.txt，fail-closed；"
                  "W152 开荒简化后本模式已不在 CI 调用，仅旧波本地复核）")
            rc = 2 if rc == 0 else rc
        else:
            # W117（E-117-05，M13 堵口）：波号钉死 —— `latest` 发现器是浮动的
            # （伪造更大波号的完整证据链会把三个 latest 判据一起拖走）。
            # CI 显式传 `--expect-wave $CURRENT_WAVE`：发现纸的波号必须等于期望波，
            # 否则 rc=2。期望波常量随 EXPECTED_TESTS 每波维护，忘 bump ⇒ fail-closed 红。
            m = re.search(r"g6_selftest_w(\d+)\.txt$", discovered.replace("\\", "/"))
            if expect_wave is not None:
                if m is None:
                    print("FAULT  selftest-paper-latest: 发现的纸路径无法解析波号：%s"
                          % display_path(root, discovered))
                    rc = 2 if rc == 0 else rc
                elif int(m.group(1)) != int(expect_wave):
                    print("FAULT  selftest-paper-latest: 发现的纸波号 w%s != "
                          "--expect-wave %s（波号钉死判据，M13 堵口）"
                          % (m.group(1), expect_wave))
                    rc = 2 if rc == 0 else rc
            selftest_paper = discovered
    if selftest_paper is not None:
        paper_faults = check_selftest_paper(selftest_paper, root)
        for fault in paper_faults:
            print(f"FAULT  selftest-paper: {fault}")
        if paper_faults:
            rc = 2 if rc == 0 else rc
        # W116（判据 ⑩ ⑪）只在**自动发现**路径生效：显式 --selftest-paper 是
        # 「单纸复核 / 负控」形态（历史纸没有 wave / index 机器字段），
        # 若一并判红会把老波纸全部误伤 ⇒ 显式路径保留老语义（判据 ①–⑨）。
        if paper_latest:
            binding_faults = check_paper_binding(selftest_paper, root)
            for fault in binding_faults:
                print(f"FAULT  paper-binding: {fault}")
            if binding_faults:
                rc = 2 if rc == 0 else rc
            anchor_faults = check_index_anchors(root, expect_wave)
            for fault in anchor_faults:
                print(f"FAULT  index-anchors: {fault}")
            if anchor_faults:
                rc = 2 if rc == 0 else rc
            # W119（⑩″ 射程真实化，E-119-02）：对**本波全部证据纸**（含 g0 / 绿纸）
            # 行使 at 时间线下界 + 上界；不再只挂 g6 一张纸。
            timeline_faults = check_paper_timeline(
                root, int(expect_wave) if expect_wave is not None else None)
            for fault in timeline_faults:
                print(f"FAULT  paper-timeline: {fault}")
            if timeline_faults:
                rc = 2 if rc == 0 else rc
            # W120（⑯-d 收尾批内容稳定锚，E-120-03）：收尾批不得改写证据纸既有内容
            # （白名单 = commit 行回填 / at 行更新 / 追加新行）；g7 工具 ts 同改型必红。
            stability_faults = check_paper_content_stability(
                root, int(expect_wave) if expect_wave is not None else None)
            for fault in stability_faults:
                print(f"FAULT  paper-stability: {fault}")
            if stability_faults:
                rc = 2 if rc == 0 else rc
            # W119（⑬ 脚本锚，E-119-03）：静默控制必须在脚本里仍被调用（纸面锚之外
            # 的第二独立面 —— 手抄 OK 行不再能单独放行 V9/V1 形态）。
            script_faults = check_silent_control_script(root)
            for fault in script_faults:
                print(f"FAULT  silent-control: {fault}")
            if script_faults:
                rc = 2 if rc == 0 else rc
            # W119（⑮ 措辞锚，E-119-08）：宣称强度不得高于场景强度。
            wording_faults = check_claim_wording(
                root, int(expect_wave) if expect_wave is not None else None)
            for fault in wording_faults:
                print(f"FAULT  claim-wording: {fault}")
            if wording_faults:
                rc = 2 if rc == 0 else rc
            # W118（⑭，E-118-01）：交付件占位字面 fail-closed 扫描（同波号钉死）。
            ph_faults = check_placeholders(
                root, int(expect_wave) if expect_wave is not None else None)
            for fault in ph_faults:
                print(f"FAULT  placeholders: {fault}")
            if ph_faults:
                rc = 2 if rc == 0 else rc
    return rc


if __name__ == "__main__":
    sys.exit(main())
