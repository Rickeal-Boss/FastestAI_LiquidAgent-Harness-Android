#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""W66 · 台账出口判据逐项实跑（P1-1 收口版）。

与 `evidence/raw/w64/src_ledger_checks.py` 的差别只有一处，但很关键：
**§2.5a 不再输出「全树命中数」作为通过条件**。

原写法把「docs+evidence 全树含字面 §2.5a 的行数」当判据量，而判据脚本自身、
它产出的证据、MANIFEST、以及每一波新交接/派单卡都会命中该字面 ⇒ 计数随入仓
自动增长（W64 时点 16 → W65 feat 时点 31 → W65 tip 47），读者会把「47」当成
口径变了，实际是**检查动作自身制造命中**。W66 起改成显式悬空判据：

  判据量 = 悬空指针数（必须 0）
  悬空指针 = §2.5a 的基章节 §2.5 在**唯一权威目标文档** `docs/analysis/w34-acceptance.md`
            中不存在，或该文档不存在。
  §x.yZ 视作 §x.y 的子项标号 ⇒ 只要基章节存在即可解析，不算悬空。

全树命中总数仍然打印，但标为「扫描范围说明（非判据）」，不参与通过/失败。

必红变异（证明判据会被行使，不是恒绿）：
  W66_P1_MUTATE=dropped  ⇒ 在内存副本里删掉 w34-acceptance 的 §2.5 章节标题，
                             判据必须输出 悬空指针=1 且 rc=1。
  W66_P1_MUTATE=noop     ⇒ 不动，正常态 rc=0。
输出只含计数 / 布尔 / 相对路径，不含本机绝对路径与隐私字面。
"""
import io
import os
import re
import sys

OUT = os.environ.get("W66_P1_OUT", "p1_ledger_criteria_w66.txt")  # 相对路径
MUTATE = os.environ.get("W66_P1_MUTATE", "noop")
TARGET_DOC = "docs/analysis/w34-acceptance.md"
SECTION = "2.5"

lines_out = []


def say(s=""):
    lines_out.append(str(s))


def rd(p):
    return io.open(p, encoding="utf-8").read()


ledger = rd("docs/06-deferred-ledger.md")
rows = [l for l in ledger.splitlines() if l.startswith("| W")]


def row(rid):
    """按行首 ID 正则定位整行原串（未命中返回 None；不再拆列，对注记里的 `|` 免疫）。"""
    return next((l for l in rows if re.match(r"\|\s*" + re.escape(rid) + r"\s*\|", l)), None)


say("=== W66 台账出口判据逐项实跑（P1-1 收口：§2.5a 改显式悬空判据）===")
say("")

# ---------- W34-01 ----------
say("[W34-01] 两文件「130」计数 + 全 docs「130」计数（描述量，非判据）")
for p in ("docs/analysis/w33-acceptance.md", "docs/handoff-20261119-wave33.md"):
    say("  %s: 130命中=%d" % (p, rd(p).count("130")))
docs_130 = 0
for r, _, fs in os.walk("docs"):
    for f in fs:
        if f.endswith(".md"):
            try:
                docs_130 += rd(os.path.join(r, f)).count("130")
            except Exception:
                pass
say("  全 docs 130命中=%d" % docs_130)

# ---------- W34-03 / W19-14 双查 ----------
say("")
say("[W34-03] W19-14 结案形态 + W34-03 对象说明（双查，任一缺即 RED）")
w1914 = row("W19-14")
w3403 = row("W34-03")
ok_w1914 = bool(w1914) and ("CLOSED" in w1914 and "删除" in w1914)
ok_w3403 = bool(w3403) and ("已删" in w3403 and "consolidated" in w3403)
say("  W19-14 结案形态 CLOSED+删除=%s" % ok_w1914)
say("  W34-03 对象说明 已删+consolidated=%s" % ok_w3403)

# ---------- W9-01 五 token ----------
say("")
say("[W9-01] 五 token 整行 in 检查（列漂移免疫）")
w901 = row("W9-01")
five_ok = 0
for tok in ("applied", "dropped=9", "net=-256", ":407", "savingChars"):
    hit = bool(w901) and (tok in w901)
    five_ok += 1 if hit else 0
    say("  含「%s」=%s" % (tok, hit))
say("  五 token 命中=%d/5" % five_ok)

# ---------- W35-03 ----------
say("")
say("[W35-03] 8 行证据列 W34 命中 + 新开行检查")
ids8 = ["W30-01", "W30-02", "W30-03", "W31-01", "W32-01", "W33-01", "W33-02", "W33-03"]
hits = 0
for rid in ids8:
    r = row(rid)
    if r and ("W34" in r):
        hits += 1
say("  8 行证据列 W34 命中=%d/8" % hits)
say("  W35-04 是否存在=%s" % (row("W35-04") is not None))

# ---------- E: §2.5a 显式悬空判据 ----------
say("")
say("[W35-01] §2.5a 悬空判据（判据量 = 悬空指针数，必须 0）")
doc_exists = os.path.exists(TARGET_DOC)
say("  唯一权威目标文档 %s 存在=%s" % (TARGET_DOC, doc_exists))

sec_ok = False
if doc_exists:
    body = rd(TARGET_DOC)
    if MUTATE == "dropped":
        # 内存副本里删掉 §2.5 的章节标题（不改磁盘），用于证明判据会响
        body = re.sub(r"^#+\s*§?\s*2\.5(\D|$)", "", body, flags=re.M)
        say("  [MUTATE=dropped] 已在内存副本中删除 §2.5 章节标题（磁盘未改）")
    sec_ok = re.search(r"^#+\s*§?\s*" + re.escape(SECTION) + r"(\D|$)", body, re.M) is not None
say("  基章节 §%s 存在=%s" % (SECTION, sec_ok))

dangling = 0 if (doc_exists and sec_ok) else 1
say("  悬空指针=%d" % dangling)

# 扫描范围说明（非判据）
scan_hits = 0
scan_files = set()
for base in ("docs", "evidence"):
    for r, _, fs in os.walk(base):
        for f in fs:
            p = os.path.join(r, f)
            try:
                txt = rd(p)
            except Exception:
                continue
            n = sum(1 for l in txt.splitlines() if "§2.5a" in l)
            if n:
                scan_hits += n
                scan_files.add(p.replace("\\", "/"))
say("  [扫描范围说明·非判据] 全树含字面 §2.5a 的行=%d 文件数=%d"
    "（该数随入仓文档增长，检查动作自身也制造命中，故不作通过条件）"
    % (scan_hits, len(scan_files)))

# ---------- 汇总 ----------
fail = []
if not ok_w1914:
    fail.append("W19-14")
if not ok_w3403:
    fail.append("W34-03")
if five_ok != 5:
    fail.append("W9-01-five-token")
if hits != 8:
    fail.append("W35-03-eight-rows")
if dangling != 0:
    fail.append("§2.5a-悬空")

say("")
say("=== 判定：%s （失败项：%s）===" % ("PASS" if not fail else "FAIL", ",".join(fail) or "无"))
io.open(OUT, "w", encoding="utf-8").write("\n".join(lines_out) + "\n")
print("\n".join(lines_out))
sys.exit(0 if not fail else 1)
