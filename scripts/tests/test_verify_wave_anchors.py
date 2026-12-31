#!/usr/bin/env python3
"""W215 行为级用例：`scripts/verify-wave-anchors.py`（G10 锚句对账 + g2 sha 链）。

不依赖 Gradle；由 CI 既有 unit-tests step 在 Gradle 之前执行；EXPECTED_TESTS
只统计 Kotlin @Test，故本文件不改基线。

必红样本（对应 W214 审查「负控样本必须能报差异」）：
  1. 四载体任一 G10 值漂移 ⇒ rc=1；
  2. 已登记勘误（W212 48232 / W210 47848 形态）默认 NOTE 豁免 rc=0；
     --no-exempt 关闭豁免 ⇒ rc=1（负控：工具确实会报差异）；
  3. 缺载体（handoff / index / 台账锚句行）⇒ rc=2 fail-closed；
  4. 缺 g1 纸 ⇒ rc=2 fail-closed；
  5. g2 sha_before 与 head blob 的 sha256 不符 ⇒ rc=1；
  6. sha_mutated == sha_before（空转变异）/ restored_ok 非 True / RESULT 非 RED ⇒ rc=1；
  7. 缺 g2 纸（旧波形态）⇒ NOTE 跳过 rc=0；无 sha_before 字段的旧形态 g2 ⇒ NOTE 跳过。
"""

import importlib.util
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "verify-wave-anchors.py"
SPEC = importlib.util.spec_from_file_location("verify_wave_anchors_w215", MODULE_PATH)
RW = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(RW)

GIT_AVAILABLE = shutil.which("git") is not None


def _write(path: Path, text: str):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")


def _fixture(root: Path, wave: int = 99, g1: int = 48304, cap: int = 49999):
    """最小四载体 + g1 纸（值全对）。"""
    _write(root / ("evidence/raw/w%d/g1_guard_w%d.txt" % (wave, wave)),
           "      [G10] 全仓合计 %d/%d（各模块行数见上）\n" % (g1, cap))
    _write(root / ("evidence/raw/w%d/index.md" % wave),
           "| g1_guard_w%d.txt | arch-guard 全量输出（PASS；G10 26 模块 %d/%d） |\n"
           % (wave, g1, cap))
    _write(root / ("docs/handoff-20261231-wave%d.md" % wave),
           "- fulltest **1/0/0/0**；G10 **%d/%d**（余 1）；\n" % (g1, cap))
    _write(root / "docs/06-deferred-ledger.md",
           "### W%d 段（2026-12-31）\n"
           "> **判据**：fulltest **1/0/0/0**；G10 **%d/%d**（余 1）；\n"
           "> **机器对账锚句**：**%d/%d（26 模块）**；\n"
           "\n### W%d 段（2026-12-31）\n"
           "> **判据**：G10 **11111/49999**；\n" % (wave, g1, cap, g1, cap, wave - 1))


class G10AnchorTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        _fixture(self.root, 99, 48304, 49999)

    def tearDown(self):
        self.tmp.cleanup()

    def test_positive_all_anchors_match(self):
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(0, rc, "\n".join(lines))
        self.assertFalse(any(l.startswith(("FAULT", "MISMATCH")) for l in lines), lines)

    def test_anchor_mismatch_is_red(self):
        p = self.root / "evidence/raw/w99/index.md"
        p.write_text(p.read_text(encoding="utf-8").replace("48304/49999", "48000/49999"),
                     encoding="utf-8", newline="\n")
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("G10 锚句不符" in l for l in lines), lines)

    def test_errata_exempt_note_and_no_exempt_red(self):
        # 复刻 W212 形态：g1 真值 48241，四载体写 48232（已登记勘误）。
        self.tmp2 = tempfile.TemporaryDirectory()
        root = Path(self.tmp2.name)
        try:
            _fixture(root, 212, 48241, 49999)
            for rel in ("evidence/raw/w212/index.md", "docs/handoff-20261231-wave212.md",
                        "docs/06-deferred-ledger.md"):
                p = root / rel
                p.write_text(p.read_text(encoding="utf-8").replace("48241/49999",
                                                                   "48232/49999"),
                             encoding="utf-8", newline="\n")
            rc, lines = RW.evaluate(str(root), 212)
            self.assertEqual(0, rc, "\n".join(lines))
            self.assertTrue(any(l.startswith("NOTE errata-exempt") for l in lines), lines)
            rc2, lines2 = RW.evaluate(str(root), 212, no_exempt=True)
            self.assertEqual(1, rc2, "\n".join(lines2))
            self.assertTrue(any("G10 锚句不符" in l for l in lines2), lines2)
        finally:
            self.tmp2.cleanup()

    def test_missing_carrier_is_fault(self):
        (self.root / "docs/handoff-20261231-wave99.md").unlink()
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(2, rc, "\n".join(lines))
        self.assertTrue(any("载体缺失" in l for l in lines), lines)

    def test_missing_g1_is_fault(self):
        (self.root / "evidence/raw/w99/g1_guard_w99.txt").unlink()
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(2, rc, "\n".join(lines))

    def test_w203_w204_shape_without_g10_criterion_line_is_green(self):
        # W215 内审 P3-1 回归：W203/W204 台账判据行无 G10（只有锚句行）——
        # ledger-判据 是可选载体，缺失不得 fault，rc=0。
        self.tmp2 = tempfile.TemporaryDirectory()
        root = Path(self.tmp2.name)
        try:
            _fixture(root, 203, 49781, 49999)
            _write(root / "docs/06-deferred-ledger.md",
                   "### W203 段（2026-12-31）\n"
                   "> **判据**：+1（1654→1655），本波无独立变异；\n"
                   "> **机器对账锚句**：**49781/49999（26 模块）**；\n"
                   "\n### W202 段（2026-12-31）\n"
                   "> **判据**：G10 **11111/49999**；\n")
            rc, lines = RW.evaluate(str(root), 203)
            self.assertEqual(0, rc, "\n".join(lines))
            self.assertFalse(any(l.startswith("FAULT") for l in lines), lines)
        finally:
            self.tmp2.cleanup()

    def test_missing_ledger_anchor_line_is_still_fault(self):
        # 放宽的只是 ledger-判据（可选）；锚句行缺失仍须 fail-closed。
        ledger = self.root / "docs/06-deferred-ledger.md"
        ledger.write_text(
            "### W99 段（2026-12-31）\n"
            "> **判据**：fulltest **1/0/0/0**；G10 **48304/49999**（余 1）；\n"
            "\n### W98 段（2026-12-31）\n"
            "> **判据**：G10 **11111/49999**；\n",
            encoding="utf-8", newline="\n")
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(2, rc, "\n".join(lines))
        self.assertTrue(any("载体缺失：ledger-锚句" in l for l in lines), lines)

    def test_ledger_criterion_line_participates_when_present(self):
        # ledger-判据 存在且含 G10 ⇒ 仍照常参与断言（错值必红）。
        ledger = self.root / "docs/06-deferred-ledger.md"
        ledger.write_text(
            ledger.read_text(encoding="utf-8").replace(
                "G10 **48304/49999**", "G10 **48000/49999**"),
            encoding="utf-8", newline="\n")
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("ledger-判据" in l and "G10 锚句不符" in l for l in lines),
                        lines)

    def test_erratum_narrative_line_not_scanned(self):
        # 勘误叙述行（含 G10 勘误 + = **48241/49999**）不得被当成当波锚句。
        ledger = self.root / "docs/06-deferred-ledger.md"
        ledger.write_text(
            ledger.read_text(encoding="utf-8") +
            "> **勘误（W212 汇总面 G10 终值）**：终值以 g1_guard_w212.txt:43 为准 = "
            "**48241/49999（余 1758）**。\n",
            encoding="utf-8", newline="\n")
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(0, rc, "\n".join(lines))


@unittest.skipUnless(GIT_AVAILABLE, "git 不可用（Windows 裸 cmd 环境）；CI 与 PortableGit 环境必跑")
class G2ShaChainTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        _fixture(self.root, 99, 48304, 49999)
        self.file_rel = "core-model/src/main/java/Foo.kt"
        f = self.root / self.file_rel
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_text("class Foo\n", encoding="utf-8", newline="\n")
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        subprocess.run(["git", "add", self.file_rel], cwd=self.root, check=True)
        subprocess.run(["git", "-c", "user.email=t@t", "-c", "user.name=t",
                        "commit", "-q", "-m", "w99"], cwd=self.root, check=True)
        out = subprocess.run(["git", "rev-parse", "HEAD"], cwd=self.root,
                             capture_output=True, text=True, check=True)
        self.head = out.stdout.strip()
        import hashlib
        self.sha_before = hashlib.sha256(f.read_bytes()).hexdigest()

    def tearDown(self):
        self.tmp.cleanup()

    def _write_g2(self, sha_before=None, sha_mutated=None, restored_ok=True,
                  result="RED"):
        body = (
            "W99 g2\nwave = w99\nhead = %s\n============\n\n"
            "[m1] 变异\n"
            "  file=%s\n"
            "  sha_before=%s sha_mutated=%s restored_ok=%s\n"
            "  cmd=localbuild.sh :core-model:test rc=1\n"
            "  RESULT=%s\n"
            % (self.head, self.file_rel,
               sha_before or self.sha_before,
               sha_mutated or ("f" * 16),
               "True" if restored_ok else "False", result)
        )
        _write(self.root / "evidence/raw/w99/g2_mutations_w99.txt", body)

    def test_g2_sha_chain_green(self):
        self._write_g2()
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(0, rc, "\n".join(lines))

    def test_g2_sha_mismatch_is_red(self):
        self._write_g2(sha_before="0" * 64)
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("sha_before 与 head" in l for l in lines), lines)

    def test_g2_mutated_equals_before_is_red(self):
        self._write_g2(sha_mutated=self.sha_before)
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(1, rc, "\n".join(lines))
        self.assertTrue(any("sha_mutated == sha_before" in l for l in lines), lines)

    def test_g2_restored_not_true_is_red(self):
        self._write_g2(restored_ok=False)
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(1, rc, "\n".join(lines))

    def test_g2_result_not_red_is_red(self):
        self._write_g2(result="GREEN")
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(1, rc, "\n".join(lines))

    def test_no_g2_paper_is_note(self):
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(0, rc, "\n".join(lines))
        self.assertTrue(any("无 g2 变异纸" in l for l in lines), lines)

    def test_legacy_g2_format_is_note(self):
        _write(self.root / "evidence/raw/w99/g2_mutations_w99.txt",
               "W99 变异必红\nm1 foo → :core-model:test rc=1 RED\n")
        rc, lines = RW.evaluate(str(self.root), 99)
        self.assertEqual(0, rc, "\n".join(lines))
        self.assertTrue(any("非结构化旧形态" in l for l in lines), lines)


if __name__ == "__main__":
    unittest.main()
