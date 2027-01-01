#!/usr/bin/env python3
"""W219 行为级用例：`scripts/check-row-annotations.sh` 的 `--latest` 取**最大波号**
（W218 终态复审 P3-A）。

背景：台账段序 = 「W21→W147 升序块 + W218→W148 降序前插块」，物理最后一段 = W148
≠ 最新 W218；修前 `--latest` 取物理末段（`tail -1`）⇒ 语义反转（现跑得 W148 且 RED）。

必红样本：把 `--latest` 取法改回 `tail -1`（物理末段）⇒ 本文件乱序段用例必红。

不依赖 Gradle；由 CI 既有 unit-tests step 在 Gradle 之前执行；EXPECTED_TESTS 只统计
Kotlin @Test，故本文件不改基线。
"""

import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "scripts" / "check-row-annotations.sh"


def _find_bash():
    for cand in (os.environ.get("BASH"), shutil.which("bash"),
                 "/bin/bash", "/usr/bin/bash"):
        if cand and os.path.isfile(cand):
            return cand
    git = shutil.which("git")
    if git:
        base = Path(git).resolve().parent.parent
        for rel in ("bin/bash.exe", "bin/bash", "usr/bin/bash.exe"):
            p = base / rel
            if p.is_file():
                return str(p)
    return None


BASH = _find_bash()

# 常驻载体校验依赖仓根 docs/w95-dispatch.md（含 W9-08 / W5-02 字面 + 结案语义锚）
# 与台账内两行在册；临时台账须带上这两行（行内不含被测波号注记）。
STANDING_ROWS = (
    "| ID | 项 | 开立于 | 状态 | 阻塞/关闭于 | 证据 |\n"
    "|---|---|---|---|---|---|\n"
    "| W9-08 | standing | W9 | `OPEN` | - | - |\n"
    "| W5-02 | standing | W5 | `OPEN` | - | - |\n"
)


@unittest.skipUnless(BASH, "bash 不可用（无 PortableGit 且非 POSIX shell）")
class RowAnnotationsLatestTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.dir = Path(self.tmp.name)

    def tearDown(self):
        self.tmp.cleanup()

    def _run(self, args, ledger_text, name="ledger.md"):
        ledger = self.dir / name
        ledger.write_text(ledger_text, encoding="utf-8", newline="\n")
        proc = subprocess.run(
            [BASH, "scripts/check-row-annotations.sh"] + args
            + ["--ledger", ledger.as_posix()],
            cwd=str(ROOT), capture_output=True, text=True, encoding="utf-8",
            errors="replace")
        return proc.returncode, proc.stdout + proc.stderr

    def test_latest_picks_max_wave_not_physical_last(self):
        """① 乱序段（W218 在前、W148 在后）⇒ --latest 取 W218（不是物理末段 W148）。"""
        ledger = (
            STANDING_ROWS
            + "\n### W218 段（2027-01-01）\n> 本段无行级 ID（纯裁决段）\n"
            + "\n### W148 段（2026-12-21）\n> 本段无行级 ID（纯裁决段）\n"
        )
        rc, out = self._run(["--latest"], ledger)
        self.assertEqual(0, rc, out)
        self.assertIn("--latest ⇒ W218", out)
        self.assertNotIn("--latest ⇒ W148", out)

    def test_latest_single_section(self):
        """② 单段 ⇒ 取该段。"""
        ledger = (
            STANDING_ROWS
            + "\n### W77 段（2026-11-15）\n> 本段无行级 ID（纯裁决段）\n"
        )
        rc, out = self._run(["--latest"], ledger)
        self.assertEqual(0, rc, out)
        self.assertIn("--latest ⇒ W77", out)

    def test_latest_zero_sections_is_fault(self):
        """③ 零段 ⇒ rc=2 FAULT（不得当通过）。"""
        rc, out = self._run(["--latest"], STANDING_ROWS)
        self.assertEqual(2, rc, out)
        self.assertIn("FAULT", out)

    def test_explicit_wave_path_unchanged(self):
        """④ 显式波号路径不受影响（乱序段仍在，显式 148 照常走段内 ID 覆盖校验）。"""
        ledger = (
            STANDING_ROWS
            + "| W24-01 | x | W24 | `OPEN` | - | 行内 W148 留痕 |\n"
            + "\n### W218 段（2027-01-01）\n> 本段无行级 ID（纯裁决段）\n"
            + "\n### W148 段（2026-12-21）\n> 段内提及 W24-01 行级留痕\n"
        )
        rc, out = self._run(["148"], ledger)
        self.assertEqual(0, rc, out)
        self.assertNotIn("--latest", out)
        self.assertIn("W148 段提及 1 个 ID", out)

    def test_explicit_wave_missing_annotation_is_red(self):
        """④ 负控：显式波号下段内 ID 行内无本波注记 ⇒ rc=1（原判据未被弱化）。"""
        ledger = (
            STANDING_ROWS
            + "| W24-01 | x | W24 | `OPEN` | - | 行内无本波注记 |\n"
            + "\n### W148 段（2026-12-21）\n> 段内提及 W24-01 行级留痕\n"
        )
        rc, out = self._run(["148"], ledger)
        self.assertEqual(1, rc, out)
        self.assertIn("RED row-annotations", out)


if __name__ == "__main__":
    unittest.main()
