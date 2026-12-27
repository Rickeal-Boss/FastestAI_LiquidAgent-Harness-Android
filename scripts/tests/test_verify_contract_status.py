#!/usr/bin/env python3
"""W194 行为级用例：`docs/03-contracts.md` §五「现役状态」列机读对账。

不依赖 Gradle：本文件是 `scripts/verify_contract_status.py` 的行为测试，由 CI 既有
unit-tests step 在 Gradle 之前执行；EXPECTED_TESTS 只统计 Kotlin @Test，故本条不改基线。

必红样本（W194 实测，见 evidence/raw/w194/g2_mutations_w194.txt）：
  1. 把 ✅ 行状态列的符号改成一个不存在的名字 ⇒ rc=1（存在性判据必红）；
  2. 把 ⛔ 行机制列换成生产里真实存在的符号 ⇒ rc=1（零引用判据必红）；
  3. 删一行表数据（行数 31）⇒ rc=2（格式故障，不得当通过）；
  4. 把某行状态列改成非法标记 ⇒ rc=2；
  5. 给未登记基线的 ⛔ 行去掉机制符号 ⇒ rc=1（防新增 ⛔ 行免疫检查）。
"""

import importlib.util
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "verify_contract_status.py"
SPEC = importlib.util.spec_from_file_location("verify_contract_status_w194", MODULE_PATH)
CS = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CS)

ROOT = Path(__file__).resolve().parents[2]
DOC = ROOT / CS.CONTRACTS_REL


def real_pair():
    return DOC.read_text(encoding="utf-8"), CS.load_main_sources(ROOT)


class RealRepoTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.text, cls.sources = real_pair()

    def test_real_matrix_passes(self):
        rc, lines = CS.evaluate(self.text, self.sources)
        self.assertEqual(0, rc, "\n".join(lines))
        self.assertTrue(any("rows=32" in line for line in lines), lines)

    def test_ok_row_missing_symbol_is_red(self):
        mutated = self.text.replace(
            "✅ 已实装（`ToolArgsValidator`）", "✅ 已实装（`ToolArgsValidatorW194Ghost`）", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, lines = CS.evaluate(mutated, self.sources)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("ToolArgsValidatorW194Ghost" in line for line in lines), lines)

    def test_dead_row_with_real_symbol_is_red(self):
        mutated = self.text.replace(
            "| 25 | `TextToolProtocol` |", "| 25 | `ToolArgsValidator` |", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, lines = CS.evaluate(mutated, self.sources)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("有引用" in line for line in lines), lines)

    def test_dropped_row_is_format_fault(self):
        lines = self.text.splitlines()
        idx = next(i for i, line in enumerate(lines) if line.startswith("| 32 |"))
        mutated = "\n".join(lines[:idx] + lines[idx + 1:])
        rc, out = CS.evaluate(mutated, self.sources)
        self.assertEqual(2, rc, "\n".join(out))

    def test_invalid_status_mark_is_format_fault(self):
        mutated = self.text.replace("| 2 | `ToolArgsValidator` | 原样搬 | 模型产出参数与 spec 不符 | 参数合法时零日志 | 单测（4 类坏参数） | ✅ 已实装", "| 2 | `ToolArgsValidator` | 原样搬 | 模型产出参数与 spec 不符 | 参数合法时零日志 | 单测（4 类坏参数） | ⚠ 已实装", 1)
        self.assertNotEqual(self.text, mutated)
        rc, out = CS.evaluate(mutated, self.sources)
        self.assertEqual(2, rc, "\n".join(out))

    def test_unregistered_symbol_less_dead_row_is_red(self):
        mutated = self.text.replace("| 25 | `TextToolProtocol` |", "| 25 | TextToolProtocol |", 1)
        self.assertNotEqual(self.text, mutated)
        rc, out = CS.evaluate(mutated, self.sources)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("UNVERIFIABLE_BASELINE" in line for line in out), out)


class StripAndTokenTests(unittest.TestCase):
    def test_comment_and_string_are_stripped_but_code_kept(self):
        src = 'val a = 1 // FooBar\n/* BlockSym /* nested */ */\nval b = "StrSym"\nval c = """raw Sym"""\nfun RealFun() {}'
        out = CS.strip_kotlin_comments_and_strings(src)
        for gone in ("FooBar", "BlockSym", "nested", "StrSym", "raw Sym"):
            self.assertNotIn(gone, out)
        self.assertIn("RealFun", out)
        self.assertIn("val a = 1", out)

    def test_symbol_only_in_comment_does_not_exist(self):
        sources = {"m/src/main/A.kt": "// GhostSym\n/* AlsoGhost */\nfun ForReal() {}\n"}
        doc = DOC.read_text(encoding="utf-8")
        mutated = doc.replace(
            "✅ 已实装（`ToolArgsValidator`）", "✅ 已实装（`GhostSym`）", 1
        )
        rc, out = CS.evaluate(mutated, sources)
        self.assertEqual(1, rc, "\n".join(out))

    def test_dead_symbol_in_comment_is_not_a_reference(self):
        sources = {
            "m/src/main/A.kt": "// TextToolProtocol mentioned only in comment\nfun ForReal() {}\n"
        }
        doc = DOC.read_text(encoding="utf-8")
        rc, out = CS.evaluate(doc, sources)
        # 其它 ✅ 行在精简源集里全不存在 ⇒ 仍红；但行 25 的失败不应出现「有引用」
        self.assertEqual(1, rc)
        self.assertFalse(any("行 25" in line for line in out), "\n".join(out))


if __name__ == "__main__":
    unittest.main()
