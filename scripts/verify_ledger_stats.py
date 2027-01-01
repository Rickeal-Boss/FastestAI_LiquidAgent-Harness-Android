#!/usr/bin/env python3
"""台账 §一 表格行 ↔ §二 统计表 只读对账（W219 新增；W218 外审 P1-1）。

为什么需要（W218 销账批的账实不符）：
  W218 销账批逐行改写 docs/06-deferred-ledger.md §一 状态列后，§二 统计表仍写
  CLOSED 46 / CARRIED 0 / OPEN 0，而 §一 实际 46 行 = CLOSED 45 / OPEN 1
  （W5-02 常驻载体维持 OPEN）。改表是纯文档提交，build.yml 的 paths-ignore
  （docs/** 与 **/*.md）⇒ 0 Build run，此前无任何机读判据能拦住「改表不改统计」。

判据（只读：不写任何文件、不联网）：
  1) 解析 `## 一、台账`（到下一个 `## ` 行）之间行首 `| W<数字>-<数字> |` 的编号行，
     按状态列（第 4 列，反引号包裹）统计 CLOSED / CARRIED / OPEN；状态列非三值
     之一 ⇒ 结构故障（fail-closed）。
  2) 解析 `## 二、统计`（到下一个 `## ` 行）表里 `CLOSED` / `CARRIED` / `OPEN` /
     `合计` 四行声明的数字；缺任何一行 ⇒ 结构故障。
  3) 实数 == 表值 且 合计 == §一 编号行数 ⇒ rc=0；不等 ⇒ rc=1 MISMATCH
     （逐项打印 表值 vs 实数）。

退出码：0 全对；1 对账不符；2 故障（缺段 / 缺表 / 解析出 0 行 / 非法状态值 ——
fail-closed，不得当通过）。

⚠️ 本脚本不是 arch-guard 的 G 编号守卫（不新增 G 编号、不改 scripts/arch-guard.sh）；
   挂载点 = .github/workflows/secret-scan.yml 的 `verify_ledger_stats` 步
   （纯文档改表提交也跑，与 verify_contract_status / verify-wave-anchors 同型）。
"""

import os
import re
import sys

LEDGER_REL = "docs/06-deferred-ledger.md"
SECTION_ONE = "## 一、台账"
SECTION_TWO = "## 二、统计"
# 行首编号行：`| W26-01 | ...`（§一 表格行；历史行证据列可含 `|`，故不按总列数判格式）。
ROW_RE = re.compile(r"^\| (W\d+-\d+) \|")
# §二 统计表行：`| `CLOSED` | 46 | ...` / `| **合计** | **46** | ...`
STAT_ROW_RE = re.compile(r"^\|\s*`(CLOSED|CARRIED|OPEN)`\s*\|\s*(\d+)\s*\|")
TOTAL_ROW_RE = re.compile(r"^\|\s*\*\*合计\*\*\s*\|\s*\*\*(\d+)\*\*\s*\|")
STATUSES = ("CLOSED", "CARRIED", "OPEN")


def _read_lines(path):
    with open(path, "rb") as f:
        return f.read().decode("utf-8", "replace").splitlines()


def _section(lines, heading_prefix):
    """返回 (start, end) 0-based 行区间（含标题行，不含下一个 `## ` 行）；无 ⇒ None。"""
    start = None
    for i, line in enumerate(lines):
        if start is None:
            if line.startswith(heading_prefix):
                start = i
            continue
        if line.startswith("## "):
            return start, i
    if start is not None:
        return start, len(lines)
    return None


def parse_ledger_rows(lines):
    """解析 §一 编号行状态列。返回 ((counts, total), fault)；fault 非 None ⇒ rc=2。"""
    sec = _section(lines, SECTION_ONE)
    if sec is None:
        return None, "台账缺 `%s` 段（fail-closed）" % SECTION_ONE
    counts = {k: 0 for k in STATUSES}
    total = 0
    bad = []
    for lineno in range(sec[0] + 1, sec[1]):
        line = lines[lineno]
        m = ROW_RE.match(line)
        if not m:
            continue
        total += 1
        # 状态列 = 第 4 列（ID / 项 / 开立于 / 状态）；证据列允许含 `|`（历史行
        # 7 列 / 9 列），故只按前 3 个分隔符切分取第 4 段。
        parts = line[1:].split("|", 4)
        if len(parts) < 4:
            bad.append("行 %d %s 列数不足（无法取状态列）" % (lineno + 1, m.group(1)))
            continue
        status = parts[3].strip().strip("`").strip()
        if status not in counts:
            bad.append("行 %d %s 状态列非法：%r（只允许 CLOSED/CARRIED/OPEN）"
                       % (lineno + 1, m.group(1), parts[3].strip()))
            continue
        counts[status] += 1
    if total == 0:
        return None, "§一 解析出 0 行编号行（判据未行使，fail-closed）"
    if bad:
        return None, "；".join(bad)
    return (counts, total), None


def parse_stats_table(lines):
    """解析 §二 统计表四行数字。返回 (declared, fault)；fault 非 None ⇒ rc=2。"""
    sec = _section(lines, SECTION_TWO)
    if sec is None:
        return None, "台账缺 `%s` 段（fail-closed）" % SECTION_TWO
    declared = {}
    for lineno in range(sec[0] + 1, sec[1]):
        line = lines[lineno]
        m = STAT_ROW_RE.match(line)
        if m:
            declared[m.group(1)] = int(m.group(2))
            continue
        mt = TOTAL_ROW_RE.match(line)
        if mt:
            declared["合计"] = int(mt.group(1))
    missing = [k for k in ("CLOSED", "CARRIED", "OPEN", "合计") if k not in declared]
    if missing:
        return None, "§二 统计表缺行：%s（fail-closed）" % " / ".join(missing)
    return declared, None


def evaluate(path):
    """对账入口。返回 (rc, lines)；rc 0/1/2 语义见模块 docstring。"""
    if not os.path.isfile(path):
        return 2, ["FAULT 台账不存在：%s（fail-closed）" % path]
    lines = _read_lines(path)
    rows, fault = parse_ledger_rows(lines)
    if fault is not None:
        return 2, ["FAULT " + fault]
    declared, fault = parse_stats_table(lines)
    if fault is not None:
        return 2, ["FAULT " + fault]
    counts, total = rows
    out = [
        "ledger-stats: §一 编号行 = %d（CLOSED=%d CARRIED=%d OPEN=%d）"
        % (total, counts["CLOSED"], counts["CARRIED"], counts["OPEN"]),
        "ledger-stats: §二 表值 = CLOSED %d / CARRIED %d / OPEN %d / 合计 %d"
        % (declared["CLOSED"], declared["CARRIED"], declared["OPEN"],
           declared["合计"]),
    ]
    mismatches = []
    for key in STATUSES:
        if declared[key] != counts[key]:
            mismatches.append("MISMATCH %s: 表值 %d vs 实数 %d"
                              % (key, declared[key], counts[key]))
    if declared["合计"] != total:
        mismatches.append("MISMATCH 合计: 表值 %d vs 实数（§一 编号行数）%d"
                          % (declared["合计"], total))
    if mismatches:
        out.extend(mismatches)
        out.append("summary: rc=1 mismatches=%d rows=%d" % (len(mismatches), total))
        return 1, out
    out.append("summary: rc=0 rows=%d（表值 == 实数）" % total)
    return 0, out


def repo_root():
    return os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main(argv=None):
    argv = list(sys.argv[1:] if argv is None else argv)
    ledger = None
    i = 0
    while i < len(argv):
        a = argv[i]
        if a == "--ledger" and i + 1 < len(argv):
            ledger = argv[i + 1]
            i += 2
        elif a.startswith("--ledger="):
            ledger = a.split("=", 1)[1]
            i += 1
        else:
            print("usage: python3 scripts/verify_ledger_stats.py [--ledger <path>]",
                  file=sys.stderr)
            return 2
    if ledger is None:
        ledger = os.path.join(repo_root(), "docs", "06-deferred-ledger.md")
    rc, lines = evaluate(ledger)
    for line in lines:
        print(line)
    return rc


if __name__ == "__main__":
    sys.exit(main())
