#!/usr/bin/env python3
"""契约矩阵「现役状态」列机读对账（W194）.

`docs/03-contracts.md` §五 的 32 行迁移触发矩阵自带一列「现役状态」。该列是本仓
Agent 内核能力面的真值源，但 W193 外审 P2-2 指出：列本身零判据覆盖 —— 改错不红、
删列不红、把 ⛔ 改 ✅ 不红。本脚本把「这一列该怎么读」固化成机器判据：

  - ✅ / ♻ 行：状态列里的每个反引号符号必须在 `*/src/main/**/*.kt` 里**存在**
    （路径式 token `module/.../Name` 按模块内文件或符号核；纯标识符按剥注释、剥字符串
    字面量后的词边界核；文件名式 token `plan.json` 按原始源码字面量核）；
  - ⛔ 行：机制列里的每个反引号标识符必须在生产 main 源集**零引用**
    （剥注释 / 剥字符串字面量后词边界零命中）；模块目录名（如 `core-model`）不算符号；
  - 行数固定 32 行、编号 1..32 连续；状态列必须以 ✅/♻/⛔ 之一开头；
  - 每行状态标记（✅/♻/⛔）冻结在 `STATUS_MARK_BASELINE`：单行翻标记（如把 ⛔
    改回 ✅）即判红；⛔ 行的可检机制符号集冻结在 `DEAD_MECHANISM_BASELINE`：换成
    另一个在文档登记过的零引用符号同样判红；
  - ⛔ 行里没有可检符号的行（机制名无反引号 / 只有模块名）必须显式登记在
    `UNVERIFIABLE_BASELINE`（新增未登记 ⇒ FAULT，防「加一行 ⛔ 就免疫检查」）；
  - ⛔ 行的可检机制符号必须在 `docs/**/*.md`（契约表自身除外）登记过（历史裁决纸 /
    manifest），防把机制名改成任意虚构词绕过零引用检查；
  - 例外语义基线 `SEMANTIC_EXCEPTION_BASELINE` 钉住 #19 的「真机退化 no-op /
    W61 疑难维持」文案，改回「已实装」即判红；
  - 文件名式 token（如 `plan.json`）只在**剥注释但保留字符串字面量**的源码里核对，
    注释里的同名文字不算存在。

退出码：0 通过；1 判红（存在性 / 零引用不符）；2 工具或格式故障（文档缺失 / 表缺失 /
行数或状态无法解析）。判据细节与口径见 `scripts/tests/test_verify_contract_status.py`。
"""
import re
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]
CONTRACTS_REL = "docs/03-contracts.md"
EXPECTED_ROWS = 32
STATUS_MARKS = ("✅", "♻", "⛔")
# ⛔ 行中机制列无可检符号的基线（#16 机制名无反引号；#23 无反引号；#28 仅模块目录名）
UNVERIFIABLE_BASELINE = {"16", "23", "28"}
# 例外语义基线（W195）：num -> (要求的状态前缀, 必须出现的短语, 禁止出现的短语)。
# 防 #19 被静默改回「已实装」；禁止词只在当前文本确实不含时启用（#19 现文含「不合并成「已解决」」）。
SEMANTIC_EXCEPTION_BASELINE = {
    "19": ("✅", ("真机退化 no-op", "W61 外审 P2 疑难维持"), ("已实装",)),
}
# 32 行状态标记冻结基线（W195；防止把 ⛔ 行单点改成 ✅ 后只查符号存在性而变绿）。
STATUS_MARK_BASELINE = (
    "✅", "✅", "✅", "✅", "✅", "✅", "✅", "✅", "✅", "♻",
    "✅", "✅", "✅", "✅", "✅", "⛔", "⛔", "⛔", "✅", "⛔",
    "✅", "✅", "⛔", "⛔", "⛔", "⛔", "⛔", "⛔", "⛔", "⛔",
    "✅", "✅",
)
# ⛔ 行可检机制符号精确基线（W195；空元组 = 该行无机制符号，走 UNVERIFIABLE_BASELINE）。
# 冻结后换用另一个「文档里有登记且生产零引用」的符号也能判红，堵虚构/替身符号免疫。
DEAD_MECHANISM_BASELINE = {
    "16": (),
    "17": ("StreamRepetitionDetector",),
    "18": ("StreamRepetitionDetector",),
    "20": ("freezeAwareTimeout",),
    "23": (),
    "24": ("ToolDisclosure",),
    "25": ("TextToolProtocol",),
    "26": ("RunThermalGate", "ThermalGovernor"),
    "27": ("history_v2",),
    "28": (),
    "29": ("AiCapabilityMode",),
    "30": ("ConversationCache", "ConversationRepository"),
}

# W196：✅/♻ 行状态列反引号符号集冻结基线（对称性补齐 W195 P2-1：此前基线与冻结只覆盖「标记」与
# ⛔ 侧，✅/♻ 侧换成任意真实存在的符号、删一个符号都 rc=0）。
LIVE_STATUS_TOKEN_BASELINE = {
    "1": ("Tool", "ParamGatedTool", "EffectAwareTool", "core-agent/.../tool/", "ToolSpec", "ToolEffect", "core-model/ToolSpec"),
    "2": ("ToolArgsValidator",),
    "3": ("core-context/WindowContextCompressor",),
    "4": ("core-context/sanitizeForProvider",),
    "5": ("core-model/TokenEstimator",),
    "6": ("core-model/StreamAccumulator", "DeltaTracker"),
    "7": ("core-agent/approval/ToolApprovalCache",),
    "8": ("ToolApprovalHandler", "core-agent-loop/ToolApprovalFlow"),
    "9": ("AgentRunJournal", "FileRunJournalStore", "RunTermination"),
    "10": ("RunState", "RoundHeadGate", "maxRunPromptTokens"),
    "11": ("core-agent-loop/RoundHeadGate", "wallClockSoftMillis"),
    "12": ("RoundHeadGate", "wallClockHardMillis"),
    "13": ("core-agent/tool/ToolExecutionGuard",),
    "14": ("ToolExecutionGuard",),
    "15": ("core-agent/tool/ToolOscillation", "ToolExecutionGuard"),
    "19": ("core-agent/journal/FreezeClock", "nanoTime", "RunState", "elapsedMillis"),
    "21": ("memoryTools",),
    "22": ("planTools", "PlanStateHolder", "plan.json"),
    "31": ("BottleneckReport", "RunTermination", "EventReducer"),
    "32": ("core-model/StreamAccumulator",),
}
# W196：32 行机制列反引号符号集冻结基线（改错列 / 删符号同样判红；⛔ 侧另有 DEAD_MECHANISM_BASELINE 精确比对）。
MECHANISM_BASELINE = {
    "1": ("Tool", "ToolSpec", "ToolEffect", "ParamGatedTool", "EffectAwareTool"),
    "2": ("ToolArgsValidator",),
    "3": ("WindowContextCompressor",),
    "4": ("sanitizeForProvider",),
    "5": ("TokenEstimator",),
    "6": ("DeltaTracker",),
    "7": ("ToolApprovalCache",),
    "8": ("ToolApprovalHandler",),
    "9": ("AgentRunJournal",),
    "10": ("RunTokenLedger",),
    "11": (),
    "12": (),
    "13": (),
    "14": (),
    "15": (),
    "16": (),
    "17": ("StreamRepetitionDetector",),
    "18": ("StreamRepetitionDetector",),
    "19": ("FreezeClock",),
    "20": ("freezeAwareTimeout",),
    "21": ("memory",),
    "22": ("plan",),
    "23": (),
    "24": ("ToolDisclosure",),
    "25": ("TextToolProtocol",),
    "26": ("RunThermalGate", "ThermalGovernor"),
    "27": ("history_v2",),
    "28": ("core-model",),
    "29": ("AiCapabilityMode",),
    "30": ("ConversationCache", "ConversationRepository"),
    "31": ("BottleneckReport",),
    "32": ("StreamAccumulator",),
}
# W196：checked_symbols 从报告值升为断言值（✅/♻ 侧符号总数钉死；改错 / 删符号即计数不符）。
EXPECTED_CHECKED_SYMBOLS = 42

BACKTICK = re.compile(r"`([^`]+)`")
IDENT = re.compile(r"^[A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*)*$")
FILENAME = re.compile(r"^[A-Za-z0-9_./-]+\.(?:json|txt|md|kt)$")


def strip_kotlin_comments_and_strings(src):
    """剥掉 // 行注释、/* */ 块注释（Kotlin 可嵌套）、"..." / \"\"\"...\"\"\" / '...' 字面量。

    判据只看「代码里的符号引用」：注释里的名字不算存在、也不算零引用被打破。
    字面量整体抹成空格（保留换行），避免 `plan.json` 这类字符串误当标识符。
    """
    out = []
    i, n = 0, len(src)
    mode, depth = None, 0
    while i < n:
        c = src[i]
        two = src[i:i + 2]
        if mode is None:
            if two == "//":
                mode, i = "line", i + 2
                continue
            if two == "/*":
                mode, depth, i = "block", 1, i + 2
                continue
            if src[i:i + 3] == '"""':
                mode, i = "raw", i + 3
                out.append(" ")
                continue
            if c == '"':
                mode, i = "str", i + 1
                out.append(" ")
                continue
            if c == "'":
                mode, i = "char", i + 1
                out.append(" ")
                continue
            out.append(c)
            i += 1
        elif mode == "line":
            if c == "\n":
                mode = None
                out.append("\n")
            i += 1
        elif mode == "block":
            if two == "/*":
                depth += 1
                i += 2
            elif two == "*/":
                depth -= 1
                i += 2
                if depth == 0:
                    mode = None
            else:
                i += 1
        elif mode == "str":
            if c == "\\":
                i += 2
                continue
            if c == '"':
                mode = None
            i += 1
        elif mode == "raw":
            if src[i:i + 3] == '"""':
                mode = None
                i += 3
            else:
                i += 1
        elif mode == "char":
            if c == "\\":
                i += 2
                continue
            if c == "'":
                mode = None
            i += 1
    return "".join(out)


def strip_kotlin_comments(src):
    """剥离 // 行注释与 /* */ 块注释（Kotlin 可嵌套），保留字符串 / 字符字面量原文。

    文件名式 token（如 plan.json）只在字符串字面量里有意义：注释里的同名文字不能冒充
    生产字面量；因此本函数不能复用会把字符串整体抹空的 strip_kotlin_comments_and_strings。
    """
    out = []
    i, n = 0, len(src)
    mode, depth = None, 0
    while i < n:
        c = src[i]
        two = src[i:i + 2]
        if mode is None:
            if two == "//":
                mode, i = "line", i + 2
                continue
            if two == "/*":
                mode, depth, i = "block", 1, i + 2
                continue
            if src[i:i + 3] == '"""':
                out.append('"""')
                mode, i = "raw", i + 3
                continue
            out.append(c)
            i += 1
            if c == '"':
                mode = "str"
            elif c == "'":
                mode = "char"
        elif mode == "line":
            if c == "\n":
                out.append("\n")
                mode = None
            i += 1
        elif mode == "block":
            if two == "/*":
                depth += 1
                i += 2
            elif two == "*/":
                depth -= 1
                i += 2
                if depth == 0:
                    mode = None
            else:
                if c == "\n":
                    out.append("\n")
                i += 1
        elif mode == "raw":
            if src[i:i + 3] == '"""':
                out.append('"""')
                mode = None
                i += 3
            else:
                out.append(c)
                i += 1
        else:  # str / char
            out.append(c)
            if c == "\\" and i + 1 < n:
                out.append(src[i + 1])
                i += 2
            else:
                if (mode == "str" and c == '"') or (mode == "char" and c == "'"):
                    mode = None
                i += 1
    return "".join(out)


def load_registration_docs(root):
    """契约表外的历史纸（docs/**/*.md，排除 03-contracts.md）：用于 ⛔ 机制符号登记核对。"""
    root = Path(root)
    docs = {}
    docs_dir = root / "docs"
    if not docs_dir.is_dir():
        return docs
    for path in sorted(docs_dir.rglob("*.md")):
        rel = path.relative_to(root).as_posix()
        if rel == CONTRACTS_REL:
            continue
        docs[rel] = path.read_text(encoding="utf-8")
    return docs


def load_main_sources(root):
    """{相对 POSIX 路径: 原始文本}，只收 `*/src/main/**/*.kt`（跳过 build 目录）。"""
    sources = {}
    root = Path(root)
    for module in sorted(p for p in root.iterdir() if p.is_dir() and (p / "build.gradle.kts").is_file()):
        main = module / "src" / "main"
        if not main.is_dir():
            continue
        for path in sorted(main.rglob("*.kt")):
            if "build" in path.parts:
                continue
            rel = path.relative_to(root).as_posix()
            sources[rel] = path.read_text(encoding="utf-8")
    return sources


def parse_matrix(text):
    """返回 (rows, faults)。rows = [{'num','mechanism','status'}]；faults = [str]。"""
    rows, faults = [], []
    lines = text.splitlines()
    header_idx = None
    for idx, line in enumerate(lines):
        if line.startswith("|") and "| # |" in line and "机制" in line and "现役状态" in line:
            header_idx = idx
            break
    if header_idx is None:
        return [], ["找不到含「现役状态」列的迁移触发矩阵表头"]
    for line in lines[header_idx + 2:]:
        if not line.startswith("|"):
            break
        cells = [c.strip() for c in line.strip().strip("|").split("|")]
        if len(cells) < 7:
            faults.append("矩阵行列数不足（%d）：%s" % (len(cells), line[:80]))
            continue
        rows.append({"num": cells[0], "mechanism": cells[1], "status": cells[6]})
    if len(rows) != EXPECTED_ROWS:
        faults.append("矩阵行数 %d != 期望 %d" % (len(rows), EXPECTED_ROWS))
    for i, row in enumerate(rows, 1):
        if row["num"] != str(i):
            faults.append("第 %d 行编号为 %r，应为 %d（行序/编号漂移）" % (i, row["num"], i))
        if not row["status"].startswith(STATUS_MARKS):
            faults.append("行 %s 现役状态列不以 ✅/♻/⛔ 开头：%s" % (row["num"], row["status"][:40]))
    return rows, faults


def _segments(token):
    return [seg for seg in token.split(".") if seg]


def _word_hit(seg, stripped):
    return re.search(r"\b" + re.escape(seg) + r"\b", stripped) is not None


def _exists_token(token, stripped_map, stripped_text, literal_blob, module_dirs):
    """✅/♻ 行状态列的 token 是否存在。返回 (ok, reason)。"""
    if "/" in token:
        parts = [p for p in token.split("/") if p]
        module = parts[0]
        if module not in module_dirs:
            return False, "路径 token 的模块段不存在：%s" % token
        source_prefix = module + "/src/main/"
        module_sources = {k: v for k, v in stripped_map.items() if k.startswith(source_prefix)}
        if "..." in parts:
            target_dir = parts[-1]
            if any(("/" + target_dir + "/") in k for k in module_sources):
                return True, ""
            return False, "路径 token 目录在模块 main 源集里不存在：%s" % token
        last = parts[-1]
        if any(k.rsplit("/", 1)[-1] == last + ".kt" for k in module_sources):
            return True, ""
        module_blob = "\n".join(module_sources.values())
        if _word_hit(last, module_blob):
            return True, ""
        return False, "路径 token 末段 %r 在模块 %s 的 main 源集既无同名 .kt 也非符号" % (last, module)
    if FILENAME.match(token):
        if token in literal_blob:
            return True, ""
        return False, "文件名式 token 未在 main 源码字面量出现：%s" % token
    if IDENT.match(token):
        missing = [seg for seg in _segments(token) if not _word_hit(seg, stripped_text)]
        if missing:
            return False, "符号 %s 在 main 源集不存在（缺 %s）" % (token, "/".join(missing))
        return True, ""
    return False, "无法分类的 token：%s" % token


def evaluate(text, main_sources, registration_docs=None):
    """纯对账核心。返回 (rc, report_lines)。rc: 0 通过 / 1 判红 / 2 格式故障。

    registration_docs: {相对路径: 文本}（load_registration_docs 的产物）；缺省/空 ⇒
    ⛔ 行机制符号一律判「未登记」（fail-closed，禁止省略该参数伪装通过）。
    """
    rows, faults = parse_matrix(text)
    if faults:
        return 2, ["FAULT: " + f for f in faults] + ["summary: rc=2 faults=%d" % len(faults)]
    module_dirs = {k.split("/", 1)[0] for k in main_sources}
    stripped = {k: strip_kotlin_comments_and_strings(v) for k, v in main_sources.items()}
    stripped_all = "\n".join(stripped.values())
    literal_blob = "\n".join(strip_kotlin_comments(v) for v in main_sources.values())
    registration_blob = "\n".join((registration_docs or {}).values())

    report, bad = [], []
    ok_rows = checked = zero_ref = 0
    for row in rows:
        num, mark = row["num"], row["status"][0]
        tokens_status = BACKTICK.findall(row["status"])
        tokens_mech = BACKTICK.findall(row["mechanism"])
        semantic_ok = True
        idx = int(num) - 1 if num.isdigit() else -1
        expected_status = STATUS_MARK_BASELINE[idx] if 0 <= idx < len(STATUS_MARK_BASELINE) else None
        if mark != expected_status:
            semantic_ok = False
            bad.append("行 %s 状态标记被改动（基线 %s ≠ 实见 %s）；翻标记必须在判据脚本同步登记" % (num, expected_status, mark))
        if num in SEMANTIC_EXCEPTION_BASELINE:
            expected_mark, phrases, forbidden = SEMANTIC_EXCEPTION_BASELINE[num]
            if not row["status"].startswith(expected_mark):
                semantic_ok = False
                bad.append("行 %s 例外语义基线要求状态以 %s 开头：%s" % (num, expected_mark, row["status"][:40]))
            for phrase in phrases:
                if phrase not in row["status"]:
                    semantic_ok = False
                    bad.append("行 %s 例外语义缺失登记短语 %r（不得改回「已实装」）" % (num, phrase))
            for phrase in forbidden:
                if phrase in row["status"]:
                    semantic_ok = False
                    bad.append("行 %s 例外语义出现禁用短语 %r（与「真机退化 no-op」冲突）" % (num, phrase))
        # W196：机制列符号集对全部 32 行精确比对（✅/♻ 侧改机制列此前改错不红）。
        expected_mech_all = MECHANISM_BASELINE.get(num)
        if expected_mech_all is None:
            semantic_ok = False
            bad.append("行 %s 未登记在 MECHANISM_BASELINE" % num)
        elif tuple(tokens_mech) != expected_mech_all:
            semantic_ok = False
            bad.append("行 %s 机制列符号与 MECHANISM_BASELINE 不一致（基线=%s，实见=%s）" % (
                num, "/".join(expected_mech_all), "/".join(tokens_mech)))
        if mark in ("✅", "♻"):
            if not tokens_status:
                bad.append("行 %s（%s）状态列无可检符号" % (num, mark))
                continue
            # W196：✅/♻ 侧符号集精确基线（W195 P2-1）—— 换真实符号 / 删符号都判红。
            expected_live = LIVE_STATUS_TOKEN_BASELINE.get(num)
            if expected_live is None:
                semantic_ok = False
                bad.append("行 %s（%s）未登记在 LIVE_STATUS_TOKEN_BASELINE" % (num, mark))
            elif tuple(tokens_status) != expected_live:
                semantic_ok = False
                bad.append("行 %s（%s）状态列符号与 LIVE_STATUS_TOKEN_BASELINE 不一致（基线=%s，实见=%s）" % (
                    num, mark, "/".join(expected_live), "/".join(tokens_status)))
            row_ok = semantic_ok
            for token in tokens_status:
                checked += 1
                ok, reason = _exists_token(token, stripped, stripped_all, literal_blob, module_dirs)
                if not ok:
                    row_ok = False
                    bad.append("行 %s（%s）%s" % (num, mark, reason))
            if row_ok:
                ok_rows += 1
        else:  # ⛔
            checkable = []
            for token in tokens_mech:
                if token in module_dirs:
                    continue  # 模块目录名不是符号
                if IDENT.match(token):
                    checkable.append(token)
                else:
                    bad.append("行 %s（⛔）机制列 token 无法分类：%s" % (num, token))
            expected_mech = DEAD_MECHANISM_BASELINE.get(num)
            if expected_mech is None:
                semantic_ok = False
                bad.append("行 %s（⛔）未登记在 DEAD_MECHANISM_BASELINE" % num)
            elif tuple(checkable) != expected_mech:
                semantic_ok = False
                bad.append("行 %s（⛔）机制符号与 DEAD_MECHANISM_BASELINE 不一致（基线=%s，实见=%s）" % (num, "/".join(expected_mech), "/".join(checkable)))
            if not checkable:
                if num not in UNVERIFIABLE_BASELINE:
                    bad.append("行 %s（⛔）无可检符号且未登记在 UNVERIFIABLE_BASELINE" % num)
                continue
            row_ok = semantic_ok
            for token in checkable:
                zero_ref += 1
                missing_reg = [seg for seg in _segments(token) if not _word_hit(seg, registration_blob)]
                if missing_reg:
                    row_ok = False
                    bad.append("行 %s（⛔）机制符号未在契约表外历史文档登记（疑似虚构/改名免疫）：%s（缺 %s）" % (num, token, "/".join(missing_reg)))
                hits = [seg for seg in _segments(token) if _word_hit(seg, stripped_all)]
                if hits:
                    row_ok = False
                    bad.append("行 %s（⛔）声称未实装/判死，但机制符号 %s 在 main 源集有引用（%s）" % (num, token, "/".join(hits)))
            if row_ok:
                ok_rows += 1

    # W196：checked_symbols 从报告值升成断言值（✅/♻ 侧符号总数钉死；改错 / 删符号即计数不符）。
    if checked != EXPECTED_CHECKED_SYMBOLS:
        bad.append("checked_symbols=%d 与 EXPECTED_CHECKED_SYMBOLS=%d 不符（✅/♻ 侧符号被改错或增删）"
                   % (checked, EXPECTED_CHECKED_SYMBOLS))
    report.append("rows=%d ok=%d checked_symbols=%d zero_ref_symbols=%d bad=%d"
                  % (len(rows), ok_rows, checked, zero_ref, len(bad)))
    report.extend("FAIL: " + b for b in bad)
    rc = 1 if bad else 0
    report.append("summary: rc=%d" % rc)
    return rc, report


def main():
    args = sys.argv[1:]
    root = REPO_ROOT
    if args:
        root = Path(args[0]).resolve()
    doc = Path(root) / CONTRACTS_REL
    if not doc.is_file():
        print("FAULT: 契约文档不存在：%s" % CONTRACTS_REL)
        print("summary: rc=2")
        return 2
    rc, lines = evaluate(
        doc.read_text(encoding="utf-8"),
        load_main_sources(root),
        load_registration_docs(root),
    )
    print("verify_contract_status（docs/03-contracts.md §五 现役状态列机读对账）")
    for line in lines:
        print(line)
    return rc


if __name__ == "__main__":
    sys.exit(main())
