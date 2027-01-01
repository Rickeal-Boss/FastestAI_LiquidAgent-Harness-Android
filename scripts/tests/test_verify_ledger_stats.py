#!/usr/bin/env python3
"""W219 行为级用例：`scripts/verify_ledger_stats.py`（台账 §一 状态列 ↔ §二 统计表对账）。

W218 外审 P1-1：§一 逐行改状态列后 §二 统计表未同步（写 CLOSED 46 / OPEN 0，实数
CLOSED 45 / OPEN 1）；本文件钉住三态：
  1. 正控：表值 == 实数 且 合计 == 编号行数 ⇒ rc=0；
  2. 负控：表值 != 实数（逐项）或合计 != 行数 ⇒ rc=1 MISMATCH；
  3. 结构故障：缺 `## 一、台账` / 缺 `## 二、统计` / 缺统计行 / 零编号行 /
     非法状态值 ⇒ rc=2 FAULT（fail-closed，不得当通过）。

不依赖 Gradle；由 CI 既有 unit-tests step 在 Gradle 之前执行；EXPECTED_TESTS 只统计
Kotlin @Test，故本文件不改基线。不用真实台账做断言（主会话稍后订正 §二 数字，钉真实
快照会让用例随订正翻转）；真实台账只做「可解析」形态检查。
"""

import importlib.util
import io
import contextlib
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "verify_ledger_stats.py"
SPEC = importlib.util.spec_from_file_location("verify_ledger_stats_w219", MODULE_PATH)
LS = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(LS)

ROOT = Path(__file__).resolve().parents[2]


def _row(rid, status):
    return "| %s | 项 | W1 | `%s` | - | 证据 |\n" % (rid, status)


def _ledger(rows, closed, carried, open_, total):
    body = "".join(_row(rid, st) for rid, st in rows)
    return (
        "# 06 — 挂账单一台账\n\n"
        "## 一、台账\n\n"
        "| ID | 项 | 开立于 | 状态 | 阻塞/关闭于 | 证据 |\n"
        "|---|---|---|---|---|---|\n"
        + body
        + "\n## 二-bis、承接表\n\n| ID | 项 |\n|---|---|\n| W9-01 | x |\n\n"
        + "## 二、统计（按 §一 表格实际编号行重算）\n\n"
        + "| 状态 | 条数 | 条目 |\n|---|---|---|\n"
        + "| `CLOSED` | %d | x |\n" % closed
        + "| `CARRIED` | %d | x |\n" % carried
        + "| `OPEN` | %d | x |\n" % open_
        + "| **合计** | **%d** | x |\n\n" % total
        + "## 三、维护纪律\n\n1. 文本。\n"
    )


class VerifyLedgerStatsTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.dir = Path(self.tmp.name)

    def tearDown(self):
        self.tmp.cleanup()

    def _eval(self, text):
        p = self.dir / "ledger.md"
        p.write_text(text, encoding="utf-8", newline="\n")
        return LS.evaluate(str(p))

    def test_positive_counts_match_is_green(self):
        text = _ledger([("W1-01", "CLOSED"), ("W1-02", "CLOSED"),
                        ("W1-03", "OPEN")], 2, 0, 1, 3)
        rc, lines = self._eval(text)
        self.assertEqual(0, rc, "\n".join(lines))
        self.assertTrue(any(l.startswith("summary: rc=0") for l in lines), lines)

    def test_carried_status_is_counted(self):
        text = _ledger([("W1-01", "CLOSED"), ("W1-02", "CARRIED"),
                        ("W1-03", "OPEN"), ("W1-04", "OPEN")], 1, 1, 2, 4)
        rc, lines = self._eval(text)
        self.assertEqual(0, rc, "\n".join(lines))

    def test_status_mismatch_is_red_with_table_vs_real(self):
        # 复刻 W218 形态：§一 实数 CLOSED 2 / OPEN 1，§二 写 CLOSED 3 / OPEN 0。
        text = _ledger([("W1-01", "CLOSED"), ("W1-02", "CLOSED"),
                        ("W5-02", "OPEN")], 3, 0, 0, 3)
        rc, lines = self._eval(text)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("MISMATCH CLOSED: 表值 3 vs 实数 2" in l for l in lines), lines)
        self.assertTrue(any("MISMATCH OPEN: 表值 0 vs 实数 1" in l for l in lines), lines)

    def test_total_mismatch_is_red(self):
        text = _ledger([("W1-01", "CLOSED"), ("W1-02", "OPEN")], 1, 0, 1, 3)
        rc, lines = self._eval(text)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("MISMATCH 合计" in l for l in lines), lines)

    def test_missing_section_one_is_fault(self):
        text = _ledger([], 0, 0, 0, 0).replace("## 一、台账", "## 一、改名")
        rc, lines = self._eval(text)
        self.assertEqual(2, rc, "\n".join(lines))
        self.assertTrue(any(l.startswith("FAULT") for l in lines), lines)

    def test_missing_section_two_is_fault(self):
        text = _ledger([("W1-01", "CLOSED")], 1, 0, 0, 1).replace(
            "## 二、统计", "## 二、改标题")
        rc, lines = self._eval(text)
        self.assertEqual(2, rc, "\n".join(lines))
        self.assertTrue(any(l.startswith("FAULT") for l in lines), lines)

    def test_missing_stats_row_is_fault(self):
        text = _ledger([("W1-01", "CLOSED")], 1, 0, 0, 1).replace(
            "| `CARRIED` | 0 | x |\n", "")
        rc, lines = self._eval(text)
        self.assertEqual(2, rc, "\n".join(lines))
        self.assertTrue(any("CARRIED" in l and l.startswith("FAULT") for l in lines), lines)

    def test_zero_rows_is_fault(self):
        text = _ledger([], 0, 0, 0, 0)
        rc, lines = self._eval(text)
        self.assertEqual(2, rc, "\n".join(lines))
        self.assertTrue(any("0 行" in l and l.startswith("FAULT") for l in lines), lines)

    def test_invalid_status_value_is_fault(self):
        text = _ledger([("W1-01", "DONE")], 0, 0, 0, 1)
        rc, lines = self._eval(text)
        self.assertEqual(2, rc, "\n".join(lines))
        self.assertTrue(any("状态列非法" in l for l in lines), lines)

    def test_extra_pipes_in_evidence_cell_do_not_break_status_parse(self):
        # 历史行证据列含 `|`（7/9 列）——状态列仍按第 4 列取，不得误判格式。
        text = (
            "## 一、台账\n\n"
            "| ID | 项 | 开立于 | 状态 | 阻塞/关闭于 | 证据 |\n"
            "|---|---|---|---|---|---|\n"
            "| W3-05 | x | W3 | `CLOSED` | 关闭于 W7 | 证据 A | 证据 B |\n"
            "\n## 二、统计\n\n"
            "| 状态 | 条数 | 条目 |\n|---|---|---|\n"
            "| `CLOSED` | 1 | x |\n"
            "| `CARRIED` | 0 | x |\n"
            "| `OPEN` | 0 | x |\n"
            "| **合计** | **1** | x |\n"
        )
        rc, lines = self._eval(text)
        self.assertEqual(0, rc, "\n".join(lines))

    def test_cli_ledger_option(self):
        p = self.dir / "cli.md"
        p.write_text(_ledger([("W1-01", "OPEN")], 0, 0, 1, 1),
                     encoding="utf-8", newline="\n")
        buf = io.StringIO()
        with contextlib.redirect_stdout(buf):
            rc = LS.main(["--ledger", str(p)])
        self.assertEqual(0, rc, buf.getvalue())
        buf2 = io.StringIO()
        p.write_text(_ledger([("W1-01", "OPEN")], 1, 0, 0, 1),
                     encoding="utf-8", newline="\n")
        with contextlib.redirect_stdout(buf2):
            rc2 = LS.main(["--ledger", str(p)])
        self.assertEqual(1, rc2, buf2.getvalue())

    def test_missing_file_is_fault(self):
        rc, lines = LS.evaluate(str(self.dir / "no_such.md"))
        self.assertEqual(2, rc, "\n".join(lines))

    def test_real_ledger_parses_without_fault(self):
        """真实台账只验「形态可解析」（数字断言留给 §二 订正后由脚本自身跑）。"""
        lines = LS._read_lines(str(ROOT / "docs" / "06-deferred-ledger.md"))
        rows, fault = LS.parse_ledger_rows(lines)
        self.assertIsNone(fault)
        declared, fault2 = LS.parse_stats_table(lines)
        self.assertIsNone(fault2)
        counts, total = rows
        self.assertEqual(total, sum(counts.values()))
        self.assertGreater(total, 0)
        self.assertEqual({"CLOSED", "CARRIED", "OPEN", "合计"}, set(declared))


if __name__ == "__main__":
    unittest.main()
