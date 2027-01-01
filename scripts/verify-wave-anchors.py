#!/usr/bin/env python3
"""波次证据锚句对账（W215 新增；W214 一等项）。

为什么需要（两次人工勘误的根因固化）：
  - W210 汇总面 G10 终值写 47848（批 1 腾行后时点值），干净树真值 48201
    （W211 段勘误）；W212 汇总面 G10 终值写 48232（照抄 W211 真值），
    干净树真值 48241（W214 段勘误）。
  - W213 g2 变异纸 4/4 sha_before 与终态树不一致（跑在批 1 提交前中间态
    工作树），m4 更恰等于 BASE blob 且该版本无守卫行、测试类亦不存在
    ⇒ 变异 RED 不可归因。
  两类事故同根：**机器对账锚句与变异纸 sha 链只有人工复算，没有机器判据**。
  W214 审查建议：核 g1_guard 全仓合计与台账/handoff 锚句一致（四处）、
  核 g2_mutations 每条 sha_before 等于证据基线 commit 的 blob 字节，
  并以 W212 48232 作负控样本。

本工具把两件事钉成只读判据（`--wave N`，缺省取 evidence/raw 最大现存波号）：
  A. G10 锚句对账
     源 = evidence/raw/wN/g1_guard_wN.txt 的 `[G10] 全仓合计 X/49999`。
     三个稳定载体必选（作用域 = 当波；历史段只读、不参与断言）：
       1) 台账 docs/06-deferred-ledger.md `### WN 段` 的
          `**机器对账锚句**` 行（`**判据**` 行若含 G10 值亦参与断言，可选 ——
          W203/W204 判据行无 G10，该载体无值不参与断言）；
       2) docs/handoff-*-waveN.md 的 `G10 **X/49999**` 锚句行；
       3) evidence/raw/wN/index.md 的 g1_guard 行。
     每个 `NNNN/49999` 必须 == X（分子分母都比）。已登记勘误（ERRATA）命中时
     打 NOTE 豁免；`--no-exempt` 关闭豁免（负控：W210 47848 / W212 48232
     必须判红，证明工具确实会报差异）。
  B. g2 sha 链
     evidence/raw/wN/g2_mutations_wN.txt 每条变异的 `sha_before` 必须等于
     `git cat-file -p <g2 抬头 head>:<file>` 的 sha256（代码批提交后干净树
     的 blob 字节）；sha_mutated（若有）必须 != sha_before（注入确实改了
     字节）；restored_ok=True；RESULT=RED。本波无 g2 纸（如 W208/W209）
     ⇒ NOTE 跳过，不判红。

退出码：0 全对（含已登记豁免）；1 对账不符；2 故障（缺件 / 解析失败 /
git 不可用 —— fail-closed，不得当通过）。只读：不写任何文件、不联网。
"""

import hashlib
import os
import re
import subprocess
import sys

# ---- G10 锚句（载体的选行谓词，见 W214 审查「公平选行」要求） ----
# 源行（g1 纸）：`[G10] 全仓合计 48304/49999（各模块行数见上）`；老波亦有
# `G10 行数闸门（22 模块；全仓 49053/49999…）` 形态 ⇒ 谓词 = 行含「全仓」+ 数值，
# 全文件取值集合必须恰 1 个元素（g1 内部自洽，W214 审查 R6）。
# 锚句数值形态：4–6 位分子 / 5 位分母（`1723/0/0/0` 之类不会误中）。
ANCHOR_VAL_RE = re.compile(r"(\d{4,6})/(\d{5})")
# 台账段边界：`### W<N> 段` 起、下一个 `### W… 段` 止（历史段只读）。
LEDGER_ANY_SECTION = re.compile(r"^###\s+W\d+\s+段")
# index 的 g1 行形态：`| g1_guard_w214.txt | ...`（W214 审查 R7：w195/w196 的
# 数值在 g4 行 ⇒ 不在本判据面；那是历史波格式，不参与当波对账）。
INDEX_G1_ROW = re.compile(r"^\|\s*g1_guard_w\d+\.txt\s*\|")

# ---- 已登记勘误（显式例外；不是让工具去「理解」勘误） ----
# (波号, 错值) -> 勘误出处与真值说明。历史纸不回改，命中即 NOTE 豁免。
# W206 为 W215 复核新发现（四载体 49315 vs g1 49320），W215 段补勘误登记。
ERRATA = {
    (200, "49572"): "W218 段勘误（W200 汇总面 G10 终值）——真值 49643，"
                    "以 g1_guard_w200.txt 为准；根因：49572 是 W199 终态真值"
                    "（g1_guard_w199 / index / handoff 三载体一致），台账缺 "
                    "`### W199 段` 标题，W199 正文被 `_ledger_section(200)` 吞并，"
                    "其锚句（:3061）被误当 W200 段锚句与 49643 对账；历史纸不回改",
    (206, "49315"): "W215 段勘误（W206 汇总面 G10 终值，W214 审查新发现）——"
                    "真值 49320，以 g1_guard_w206.txt 为准；历史纸不回改",
    (207, "49315"): "W208 段勘误（W207 汇总面 G10 终值）——真值 49323，"
                    "以 g1_guard_w207.txt 为准；历史纸不回改",
    (210, "47848"): "W211 段勘误（W210 汇总面 G10 终值）——真值 48201，"
                    "以 g1_guard_w210.txt 为准；历史纸不回改",
    (212, "48232"): "W214 段勘误（W212 汇总面 G10 终值）——真值 48241，"
                    "以 g1_guard_w212.txt:43 为准；历史纸不回改",
}

# ---- g2 变异纸 ----
G2_HEAD_RE = re.compile(r"^head\s*=\s*([0-9a-fA-F]{40,64})\b")
G2_MUT_RE = re.compile(r"^\[([A-Za-z0-9]+)\]")
# W211/W212 的变异纸把 sha 截成 16 位前缀（W213 起 64 位全长）⇒ 前缀比对，
# 长度下限 8 位（与仓内 anchor 前缀一致）。
SHA_PREFIX_RE = re.compile(r"^[0-9a-f]{8,64}$")
# 纸头 head：g1 行 `head = <sha>  at = ...` / index 行 `head = <sha>（...）`。
PAPER_HEAD_RE = re.compile(r"^head\s*=\s*([0-9a-fA-F]{40,64})\b")

# ---- g2 链的已披露历史缺陷豁免（同 ERRATA 口径：只收已正式披露的） ----
# W213：g2 跑在批 1 提交前中间态工作树（4/4 sha_before 与终态树不一致，m4 恰等
# BASE blob）—— W214 段披露。默认 NOTE 豁免；--no-exempt 时判红。
ERRATA_G2 = {
    213: "W214 段披露（W213 g2 跑在批1 提交前中间态工作树；4/4 sha_before 与终态树不一致）",
}


def _read_bytes(path):
    with open(path, "rb") as f:
        return f.read()


def _read_lines(path):
    return _read_bytes(path).decode("utf-8", "replace").splitlines()


def _rel(root, path):
    try:
        return os.path.relpath(path, root).replace("\\", "/")
    except Exception:  # noqa: BLE001 — 展示层永不回显本机绝对路径
        return "<path>"


def _g1_total(root, wave):
    """返回 (total, cap, fault)：读 g1_guard_wN.txt 的 G10 全仓合计。

    谓词 = 行含「全仓」+ `X/49999` 形态（W214 审查 R6：老波 g1 有
    `[G10] 全仓合计 X/Y` / `全仓 X/Y` 两种格式 ⇒ 不能只认字面前缀）。
    全文件取值集合必须恰 1 个元素（g1 内部自洽，否则 fail-closed）。
    """
    path = os.path.join(root, "evidence", "raw", "w%d" % wave,
                        "g1_guard_w%d.txt" % wave)
    if not os.path.isfile(path):
        return None, None, "g1 纸缺失：%s（fail-closed）" % _rel(root, path)
    vals = set()
    for line in _read_lines(path):
        if "全仓" not in line:
            continue
        for m in ANCHOR_VAL_RE.finditer(line):
            vals.add((int(m.group(1)), int(m.group(2))))
    if len(vals) != 1:
        return None, None, (
            "g1 纸「全仓」行取值集合 != 1 个元素（实测 %s；fail-closed）：%s"
            % (sorted(vals), _rel(root, path)))
    total, cap = next(iter(vals))
    return total, cap, None


def _ledger_section(lines, wave):
    """台账 `### W<N> 段` 的行（含行号 1-based）；无该段 ⇒ None。"""
    start = re.compile(r"^###\s+W%d\s+段" % wave)
    inside = False
    out = []
    found = False
    for lineno, line in enumerate(lines, 1):
        if not inside:
            if start.match(line):
                inside = True
                found = True
            continue
        if LEDGER_ANY_SECTION.match(line):
            break
        out.append((lineno, line))
    return out if found else None


def collect_g10_anchors(root, wave):
    """收集当波载体的 G10 锚句数值（三个稳定载体 + 可选 ledger-判据）。

    返回 (anchors, faults)。anchor = (carrier, lineno, num, den, snippet)。
    选行谓词按 W214 审查「公平选行」要求：只取锚句行，避开勘误叙述行。
    """
    anchors = []
    faults = []

    # 1) 台账段：判据行 + 机器对账锚句行
    ledger = os.path.join(root, "docs", "06-deferred-ledger.md")
    if not os.path.isfile(ledger):
        faults.append("台账缺失：docs/06-deferred-ledger.md（fail-closed）")
    else:
        section = _ledger_section(_read_lines(ledger), wave)
        if section is None:
            faults.append("台账缺 `### W%d 段`（当波锚句无对象，fail-closed）" % wave)
        else:
            # 选行谓词（W214 审查「公平选行」）：只取两个标签行 ——
            #   `**机器对账锚句**` 行取行内第一个 X/49999；
            #   `**判据**` 行取 `G10` 之后第一个 X/49999（W203/W204 判据行无 G10 ⇒
            #   该载体无值，不选行即不参与断言 —— 锚句行才是全波段稳定载体）。
            for lineno, line in section:
                if "**机器对账锚句**" in line:
                    m = ANCHOR_VAL_RE.search(line)
                    if m:
                        anchors.append(("ledger-锚句", lineno, int(m.group(1)),
                                        int(m.group(2)), line.strip()[:100]))
                elif "**判据**" in line:
                    pos = line.find("G10")
                    if pos < 0:
                        continue
                    m = ANCHOR_VAL_RE.search(line[pos:])
                    if m:
                        anchors.append(("ledger-判据", lineno, int(m.group(1)),
                                        int(m.group(2)), line.strip()[:100]))

    # 2) handoff：行含 G10 且含 X/49999，排除含「勘误」的叙述行；取 G10 后第一个值
    # （W214 审查 R1：`G10 49315/49999（不变）` 无加粗星号也要命中；
    #  R2：勘误行含旧值 + 勘误真值，必须按「勘误」排除）。
    handoffs = sorted(
        os.path.join(root, "docs", f)
        for f in os.listdir(os.path.join(root, "docs"))
        if re.fullmatch(r"handoff-.*-wave%d\.md" % wave, f)
    ) if os.path.isdir(os.path.join(root, "docs")) else []
    for hp in handoffs:
        for lineno, line in enumerate(_read_lines(hp), 1):
            if "G10" not in line or "勘误" in line:
                continue
            pos = line.find("G10")
            m = ANCHOR_VAL_RE.search(line[pos:])
            if m:
                anchors.append(("handoff", lineno, int(m.group(1)),
                                int(m.group(2)), line.strip()[:100]))

    # 3) index.md：`| g1_guard_wN.txt |` 表格行（R7：g4 行里的数码不算本载体）。
    idx = os.path.join(root, "evidence", "raw", "w%d" % wave, "index.md")
    if os.path.isfile(idx):
        for lineno, line in enumerate(_read_lines(idx), 1):
            if not INDEX_G1_ROW.match(line):
                continue
            m = ANCHOR_VAL_RE.search(line)
            if m:
                anchors.append(("index", lineno, int(m.group(1)),
                                int(m.group(2)), line.strip()[:100]))

    # 载体齐全性（缺失任一稳定载体 ⇒ fail-closed，防「删掉锚句逃过对账」）。
    # 三个稳定载体必选：ledger-锚句 / handoff / index；`ledger-判据` 行可选
    # （W203/W204 判据行无 G10 ⇒ 该载体无值不参与断言；存在则照常参与断言）。
    carriers = set(a[0] for a in anchors)
    for need in ("ledger-锚句", "handoff", "index"):
        if need not in carriers:
            faults.append("G10 锚句载体缺失：%s（三个稳定载体缺一即 fail-closed）" % need)
    return anchors, faults


def check_g10_anchors(root, wave, no_exempt=False):
    """G10 锚句对账。返回 (mismatches, faults, notes)。"""
    mismatches, faults, notes = [], [], []
    total, cap, fault = _g1_total(root, wave)
    if fault is not None:
        return mismatches, [fault], notes
    anchors, afaults = collect_g10_anchors(root, wave)
    faults.extend(afaults)
    for carrier, lineno, num, den, snippet in anchors:
        if num == total and den == cap:
            continue
        reason = ERRATA.get((wave, str(num)))
        if reason is not None and not no_exempt:
            notes.append(
                "NOTE errata-exempt: %s:%d 值 %d/%d != g1 %d/%d（%s）"
                % (carrier, lineno, num, den, total, cap, reason))
            continue
        mismatches.append(
            "G10 锚句不符：%s:%d 写 %d/%d != g1_guard %d/%d（%s）"
            % (carrier, lineno, num, den, total, cap, snippet))
    return mismatches, faults, notes


def parse_g2(text):
    """解析 g2 变异纸。返回 (head, mutations)。

    mutation = {"id", "file", "sha_before", "sha_mutated", "restored_ok",
                "result"}；缺字段为 None（由 check_g2_sha_chain 判红）。
    """
    head = None
    muts = []
    cur = None
    for line in text.splitlines():
        m = G2_HEAD_RE.match(line)
        if m and head is None:
            head = m.group(1).lower()
        mm = G2_MUT_RE.match(line)
        if mm:
            cur = {"id": mm.group(1), "file": None, "sha_before": None,
                   "sha_mutated": None, "sha_restored": None,
                   "restored_ok": None, "result": None}
            muts.append(cur)
            continue
        if cur is None:
            continue
        fm = re.search(r"\bfile=(\S+)", line)
        if fm and cur["file"] is None:
            cur["file"] = fm.group(1)
        sm = re.search(r"\bsha_before=([0-9a-fA-F]{8,64})\b", line)
        if sm and cur["sha_before"] is None:
            cur["sha_before"] = sm.group(1).lower()
        smt = re.search(r"\bsha_mutated=([0-9a-fA-F]{8,64})\b", line)
        if smt and cur["sha_mutated"] is None:
            cur["sha_mutated"] = smt.group(1).lower()
        smr = re.search(r"\bsha_restored=([0-9a-fA-F]{8,64})\b", line)
        if smr and cur["sha_restored"] is None:
            cur["sha_restored"] = smr.group(1).lower()
        if "restored_ok=True" in line:
            cur["restored_ok"] = True
        elif "restored_ok=False" in line:
            cur["restored_ok"] = False
        rm = re.match(r"^\s*RESULT=(\S+)", line)
        if rm:
            cur["result"] = rm.group(1)
    return head, muts


def _git_blob_sha256(root, rev, path):
    """`git cat-file -p <rev>:<path>` 的 sha256。返回 (sha, err)。"""
    try:
        proc = subprocess.run(
            ["git", "cat-file", "-p", "%s:%s" % (rev, path)],
            cwd=root, capture_output=True, timeout=30)
    except Exception as exc:  # noqa: BLE001 — 无 git / 超时一律 fail-closed
        return None, "git 不可用（%s）" % exc
    if proc.returncode != 0:
        return None, "git cat-file 失败（rc=%d）：%s:%s" % (
            proc.returncode, rev[:12], path)
    return hashlib.sha256(proc.stdout).hexdigest(), None


def _paper_head(path):
    """读纸头 `head = <sha>` 行（40–64 hex）；无 ⇒ None。"""
    for line in _read_lines(path):
        m = PAPER_HEAD_RE.match(line)
        if m:
            return m.group(1).lower()
    return None


def _head_consistency(root, wave, g2_head):
    """g1 / index / g2 纸头 head 一致性（存在者之间必须相等）。返回 mismatches。"""
    heads = {}
    g1 = os.path.join(root, "evidence", "raw", "w%d" % wave, "g1_guard_w%d.txt" % wave)
    idx = os.path.join(root, "evidence", "raw", "w%d" % wave, "index.md")
    if os.path.isfile(g1):
        h = _paper_head(g1)
        if h:
            heads["g1_guard"] = h
    if os.path.isfile(idx):
        h = _paper_head(idx)
        if h:
            heads["index"] = h
    if g2_head:
        heads["g2"] = g2_head
    if len(set(heads.values())) > 1:
        return ["纸头 head 不一致（证据基线应同指代码终态）：%s"
                % ", ".join("%s=%s…" % (k, v[:12]) for k, v in heads.items())]
    return []


def check_g2_sha_chain(root, wave, no_exempt=False):
    """g2 sha_before ↔ head blob 的 sha256。返回 (mismatches, faults, notes)。"""
    mismatches, faults, notes = [], [], []
    path = os.path.join(root, "evidence", "raw", "w%d" % wave,
                        "g2_mutations_w%d.txt" % wave)
    if not os.path.isfile(path):
        notes.append("NOTE g2: 本波无 g2 变异纸（%s 不存在，跳过）"
                     % _rel(root, path))
        return mismatches, faults, notes
    text = _read_bytes(path).decode("utf-8", "replace")
    head, muts = parse_g2(text)
    if not muts:
        if "sha_before=" in text:
            faults.append("g2 纸有 sha_before 但零变异条目（解析失败 / fail-closed）：%s"
                          % _rel(root, path))
        else:
            # 早期变异纸是自由文本形态（无 file/sha 字段）⇒ 无法核 sha 链。
            notes.append("NOTE g2: 本波 g2 纸为非结构化旧形态（无 sha_before= 字段，"
                         "sha 链跳过）：%s" % _rel(root, path))
        return mismatches, faults, notes
    if head is None:
        faults.append("g2 纸缺 `head = <40/64hex>` 行（fail-closed）：%s"
                      % _rel(root, path))
    else:
        mismatches.extend(_head_consistency(root, wave, head))
    g2_exempt_reason = ERRATA_G2.get(wave)
    for mu in muts:
        mid = mu["id"]
        if not mu["file"] or not mu["sha_before"]:
            faults.append("g2 [%s] 缺 file=/sha_before= 字段（fail-closed）" % mid)
            continue
        if not SHA_PREFIX_RE.match(mu["sha_before"]):
            faults.append("g2 [%s] sha_before 非 hex 前缀：%s" % (mid, mu["sha_before"]))
            continue
        if mu["sha_mutated"] is not None and mu["sha_mutated"] == mu["sha_before"]:
            mismatches.append("g2 [%s] sha_mutated == sha_before（注入未改字节，空转变异）"
                              % mid)
        if (mu["sha_restored"] is not None
                and not mu["sha_restored"].startswith(mu["sha_before"][:len(mu["sha_restored"])])
                and not mu["sha_before"].startswith(mu["sha_restored"])):
            mismatches.append("g2 [%s] sha_restored != sha_before（还原未回原字节）" % mid)
        if mu["restored_ok"] is not True:
            mismatches.append("g2 [%s] restored_ok 非 True（还原未确认）" % mid)
        if mu["result"] != "RED":
            mismatches.append("g2 [%s] RESULT=%r != RED（所验判据没有真的响）"
                              % (mid, mu["result"]))
        if head is None:
            continue
        actual, err = _git_blob_sha256(root, head, mu["file"])
        if err is not None:
            faults.append("g2 [%s] sha 链不可核：%s（fail-closed）" % (mid, err))
            continue
        # 纸面 sha 可能是 16 位前缀（W211/W212）或 64 位全长（W213 起）⇒ 前缀比对。
        if not actual.startswith(mu["sha_before"]):
            if g2_exempt_reason is not None and not no_exempt:
                notes.append(
                    "NOTE errata-exempt(g2): [%s] sha_before 与 head=%s 的 blob 不符"
                    "（%s）" % (mid, head[:12], g2_exempt_reason))
                continue
            mismatches.append(
                "g2 [%s] sha_before 与 head=%s 的 blob 不符：纸=%s… 实=%s…（%s）"
                % (mid, head[:12], mu["sha_before"][:16], actual[:16], mu["file"]))
    return mismatches, faults, notes


def _latest_wave_dir(root):
    """evidence/raw 下最大波号目录（如 w214）⇒ int；无 ⇒ None。"""
    raw = os.path.join(root, "evidence", "raw")
    if not os.path.isdir(raw):
        return None
    best = None
    for name in os.listdir(raw):
        m = re.fullmatch(r"w(\d+)", name)
        if m and os.path.isdir(os.path.join(raw, name)):
            n = int(m.group(1))
            if best is None or n > best:
                best = n
    return best


def _current_wave(root):
    path = os.path.join(root, ".github", "workflows", "build.yml")
    if not os.path.isfile(path):
        return None
    m = re.search(r"CURRENT_WAVE:\s*'(\d+)'",
                  _read_bytes(path).decode("utf-8", "replace"))
    return int(m.group(1)) if m else None


def evaluate(root, wave, no_exempt=False):
    """对账入口（测试直接调）。返回 (rc, lines)。

    rc: 0 全对（含已登记豁免）/ 1 对账不符 / 2 结构故障（缺件、解析失败、
    git 不可用 —— fail-closed）。结构故障与不符同时出现时取 2（更高优先级）。
    """
    lines = []
    if wave is None:
        # 缺省 = evidence/raw 最大现存波号（W215 CI 席口径：CURRENT_WAVE 在首笔即
        # bump 而证据目录要到证据批才在树 ⇒ 若缺省读 CURRENT_WAVE，首笔推送会
        # 「wN+1 目录不存在」假红；最大现存目录恒有件、且证据批落地后自动切当波）。
        wave = _latest_wave_dir(root)
        if wave is None:
            return 2, ["FAULT: 未指定 --wave 且 evidence/raw 无 w<N> 目录（fail-closed）"]
        lines.append("NOTE wave: 缺省取 evidence/raw 最大现存波号 = %d" % wave)
    g_mis, g_faults, g_notes = check_g10_anchors(root, wave, no_exempt)
    s_mis, s_faults, s_notes = check_g2_sha_chain(root, wave, no_exempt)
    for n in g_notes + s_notes:
        lines.append(n)
    for f in g_faults + s_faults:
        lines.append("FAULT " + f)
    for f in g_mis + s_mis:
        lines.append("MISMATCH " + f)
    if g_faults or s_faults:
        rc = 2
    elif g_mis or s_mis:
        rc = 1
    else:
        rc = 0
    return rc, lines


def repo_root():
    return os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main():
    argv = sys.argv[1:]
    wave = None
    no_exempt = False
    i = 0
    while i < len(argv):
        a = argv[i]
        if a == "--wave" and i + 1 < len(argv):
            wave = int(argv[i + 1])
            i += 2
        elif a.startswith("--wave="):
            wave = int(a.split("=", 1)[1])
            i += 1
        elif a == "--latest":
            wave = None
            i += 1
        elif a == "--no-exempt":
            no_exempt = True
            i += 1
        else:
            print("usage: python3 scripts/verify-wave-anchors.py "
                  "[--wave N | --latest] [--no-exempt]", file=sys.stderr)
            return 2
    root = repo_root()
    rc, lines = evaluate(root, wave, no_exempt)
    print("verify-wave-anchors: wave=%s no_exempt=%s" %
          (wave if wave is not None else "(latest)", no_exempt))
    for line in lines:
        print(line)
    print("summary: rc=%d notes=%d faults=%d mismatches=%d" %
          (rc, sum(1 for l in lines if l.startswith("NOTE")),
           sum(1 for l in lines if l.startswith("FAULT")),
           sum(1 for l in lines if l.startswith("MISMATCH"))))
    return rc


if __name__ == "__main__":
    sys.exit(main())
