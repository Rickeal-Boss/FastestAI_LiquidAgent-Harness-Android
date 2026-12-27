#!/usr/bin/env python3
"""W194/W195 行为级用例：`docs/03-contracts.md` §五「现役状态」列机读对账。

不依赖 Gradle：本文件是 `scripts/verify_contract_status.py` 的行为测试，由 CI 既有
unit-tests step 在 Gradle 之前执行；W195 起 `secret-scan.yml` 另有独立 step（覆盖纯
docs 提交，Build 的 paths-ignore 跳过时也对账）；EXPECTED_TESTS 只统计 Kotlin @Test，
故本条不改基线。

必红样本（W194 实测 / W195 加固）：
  1. 把 ✅ 行状态列的符号改成一个不存在的名字 ⇒ rc=1（存在性判据必红）；
  2. 把 ⛔ 行机制列换成生产里真实存在的符号 ⇒ rc=1（零引用判据必红）；
  2b. 把 ⛔ 行机制列换成生产里不存在的虚构符号 ⇒ rc=1（W195 登记判据必红，堵虚构免疫）；
  3. 删一行表数据（行数 31）⇒ rc=2（格式故障，不得当通过）；
  4. 把某行状态列改成非法标记 ⇒ rc=2；
  5. 给未登记基线的 ⛔ 行去掉机制符号 ⇒ rc=1（防新增 ⛔ 行免疫检查）；
  6. #19 例外语义文案改回「已实装」⇒ rc=1（W195 SEMANTIC_EXCEPTION_BASELINE 必红）；
  7. 文件名式 token 只在注释里出现、生产字面量抹除 ⇒ rc=1（W195 FILENAME 分支必红）。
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


def real_triple():
    return (
        DOC.read_text(encoding="utf-8"),
        CS.load_main_sources(ROOT),
        CS.load_registration_docs(ROOT),
    )


class RealRepoTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.text, cls.sources, cls.docs = real_triple()

    def test_real_matrix_passes(self):
        rc, lines = CS.evaluate(self.text, self.sources, self.docs)
        self.assertEqual(0, rc, "\n".join(lines))
        self.assertTrue(any("rows=32" in line for line in lines), lines)

    def test_ok_row_missing_symbol_is_red(self):
        mutated = self.text.replace(
            "✅ 已实装（`ToolArgsValidator`）", "✅ 已实装（`ToolArgsValidatorW194Ghost`）", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, lines = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("ToolArgsValidatorW194Ghost" in line for line in lines), lines)

    def test_dead_row_with_real_symbol_is_red(self):
        mutated = self.text.replace(
            "| 25 | `TextToolProtocol` |", "| 25 | `ToolArgsValidator` |", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, lines = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("有引用" in line for line in lines), lines)

    def test_ghost_dead_mechanism_symbol_is_red(self):
        mutated = self.text.replace(
            "| 25 | `TextToolProtocol` |", "| 25 | `TextToolProtocolGhost` |", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, lines = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(
            any("行 25" in line and "未在契约表外历史文档登记" in line for line in lines),
            lines,
        )

    def test_status_mark_flip_is_red(self):
        lines = self.text.splitlines()
        idx = next(i for i, line in enumerate(lines) if line.startswith("| 23 |"))
        cells = lines[idx].split("|")
        self.assertTrue(cells[7].strip().startswith("⛔"))
        cells[7] = cells[7].replace("⛔", "✅", 1)
        mutated = "\n".join(lines[:idx] + ["|".join(cells)] + lines[idx + 1:])
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("行 23" in line and "状态标记被改动" in line for line in out), out)

    def test_registered_but_wrong_dead_mechanism_is_red(self):
        mutated = self.text.replace(
            "| 25 | `TextToolProtocol` |", "| 25 | `ConversationCache` |", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(
            any("行 25" in line and "DEAD_MECHANISM_BASELINE" in line for line in out), out
        )

    def test_dropped_row_is_format_fault(self):
        lines = self.text.splitlines()
        idx = next(i for i, line in enumerate(lines) if line.startswith("| 32 |"))
        mutated = "\n".join(lines[:idx] + lines[idx + 1:])
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(2, rc, "\n".join(out))

    def test_invalid_status_mark_is_format_fault(self):
        mutated = self.text.replace("| 2 | `ToolArgsValidator` | 原样搬 | 模型产出参数与 spec 不符 | 参数合法时零日志 | 单测（4 类坏参数） | ✅ 已实装", "| 2 | `ToolArgsValidator` | 原样搬 | 模型产出参数与 spec 不符 | 参数合法时零日志 | 单测（4 类坏参数） | ⚠ 已实装", 1)
        self.assertNotEqual(self.text, mutated)
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(2, rc, "\n".join(out))

    def test_unregistered_symbol_less_dead_row_is_red(self):
        mutated = self.text.replace("| 25 | `TextToolProtocol` |", "| 25 | TextToolProtocol |", 1)
        self.assertNotEqual(self.text, mutated)
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("UNVERIFIABLE_BASELINE" in line for line in out), out)

    def test_semantic_exception_baseline_missing_is_red(self):
        lines = self.text.splitlines()
        idx = next(i for i, line in enumerate(lines) if line.startswith("| 19 |"))
        cells = lines[idx].split("|")
        cells[7] = " ✅ 已实装（`FreezeClock`） "
        mutated = "\n".join(lines[:idx] + ["|".join(cells)] + lines[idx + 1:])
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("行 19" in line and "例外语义缺失" in line for line in out), out)

    def test_semantic_exception_forbidden_phrase_is_red(self):
        lines = self.text.splitlines()
        idx = next(i for i, line in enumerate(lines) if line.startswith("| 19 |"))
        cells = lines[idx].split("|")
        cells[7] = cells[7].rstrip() + " 已实装 "
        mutated = "\n".join(lines[:idx] + ["|".join(cells)] + lines[idx + 1:])
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("行 19" in line and "禁用短语" in line for line in out), out)

    def test_filename_token_in_comment_only_is_red(self):
        mutated_sources = dict(self.sources)
        target = next(k for k in mutated_sources if k.endswith("/PlanFileStore.kt"))
        mutated_sources[target] = mutated_sources[target].replace('"plan.json"', '"plan.txt"')
        self.assertNotEqual(self.sources[target], mutated_sources[target])
        # 其它文件的 KDoc/注释里仍有 plan.json 字样；它们不能冒充生产字面量。
        self.assertTrue(any("plan.json" in src for src in mutated_sources.values()))
        rc, out = CS.evaluate(self.text, mutated_sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("行 22" in line and "文件名式" in line for line in out), out)

    # ---- W196（P2-1）：✅/♻ 侧符号集基线 / 机制列基线 / checked_symbols 断言值 ----

    def test_live_status_token_swap_to_real_symbol_is_red(self):
        # #2 状态列换成另一个「生产里真实存在」的符号 —— 修前 rc=0（W195 P2-1 实证 E1）。
        mutated = self.text.replace(
            "✅ 已实装（`ToolArgsValidator`）", "✅ 已实装（`ToolSpec`）", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("行 2" in line and "LIVE_STATUS_TOKEN_BASELINE" in line for line in out), out)

    def test_live_status_token_drop_is_red(self):
        # #1 状态列删掉一个反引号符号（5→4）—— 修前只影响报告值、rc=0（实证 E2）。
        lines = self.text.splitlines()
        idx = next(i for i, line in enumerate(lines) if line.startswith("| 1 |"))
        cells = lines[idx].split("|")
        cells[7] = cells[7].replace("`EffectAwareTool` 在 ", "在 ", 1)
        self.assertNotEqual(lines[idx], "|".join(cells))
        mutated = "\n".join(lines[:idx] + ["|".join(cells)] + lines[idx + 1:])
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("LIVE_STATUS_TOKEN_BASELINE" in line or "checked_symbols" in line for line in out), out)

    def test_mechanism_column_edit_is_red(self):
        # #2 机制列 ToolArgsValidator → ToolSpec（状态列不动）—— 修前 rc=0（实证 E3）。
        mutated = self.text.replace(
            "| 2 | `ToolArgsValidator` | 原样搬 |", "| 2 | `ToolSpec` | 原样搬 |", 1
        )
        self.assertNotEqual(self.text, mutated)
        rc, out = CS.evaluate(mutated, self.sources, self.docs)
        self.assertEqual(1, rc, "\n".join(out))
        self.assertTrue(any("行 2" in line and "MECHANISM_BASELINE" in line for line in out), out)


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
        doc, _, docs = real_triple()
        mutated = doc.replace(
            "✅ 已实装（`ToolArgsValidator`）", "✅ 已实装（`GhostSym`）", 1
        )
        rc, out = CS.evaluate(mutated, sources, docs)
        self.assertEqual(1, rc, "\n".join(out))

    def test_dead_symbol_in_comment_is_not_a_reference(self):
        sources = {
            "m/src/main/A.kt": "// TextToolProtocol mentioned only in comment\nfun ForReal() {}\n"
        }
        doc, _, docs = real_triple()
        rc, out = CS.evaluate(doc, sources, docs)
        # 其它 ✅ 行在精简源集里全不存在 ⇒ 仍红；但行 25 的失败不应出现「有引用」
        self.assertEqual(1, rc)
        self.assertFalse(any("行 25" in line for line in out), "\n".join(out))

    def test_comment_strip_preserves_string_literals(self):
        src = 'val f = "plan.json" // plan.txt\n/* "plan.json" */\nval g = "/* keep */"\n'
        out = CS.strip_kotlin_comments(src)
        self.assertEqual(1, out.count("plan.json"), out)
        self.assertNotIn("plan.txt", out)
        self.assertIn("/* keep */", out)


if __name__ == "__main__":
    unittest.main()
