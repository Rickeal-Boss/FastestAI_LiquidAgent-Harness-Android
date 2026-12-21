#!/usr/bin/env python3
"""W116 行为级用例：number-reconcile.py 的退出码契约与输出定式。

覆盖（外审两源 P1：数字多载体并存）：
  1. 全一致 ⇒ rc=0；
  2. 目标值不在源集合 ⇒ rc=1 + 逐值 MISMATCH；
  3. 目标未命中（漏登，非 optional）⇒ rc=2；
  4. spec 缺失 / 无法解析 ⇒ rc=2；
  5. `--root` 生效（对拷贝树跑），target 路径逃逸 ⇒ rc=2；
  6. optional target 零命中 ⇒ SKIP 且 rc=0；
  7. `--wave latest` 选最大波号目录；
  8. 源自身多值 ⇒ WARN 但不阻断（T ⊆ S 仍成立）。
CLI 形态用 subprocess 真跑（判据脚本的入口本身就是契约的一部分）。
"""

import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "number-reconcile.py"


class NumberReconcileTests(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory(prefix="nr-w116-")
        self.addCleanup(self._tmp.cleanup)
        self.root = Path(self._tmp.name)

    def _write(self, rel, text):
        path = self.root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
        return path

    def _spec(self, wave=116, checks=None, raw_text=None):
        rel = "evidence/raw/w%d/numbers.json" % wave
        if raw_text is not None:
            return self._write(rel, raw_text)
        return self._write(rel, json.dumps(
            {"wave": "w%d" % wave, "checks": checks or []},
            ensure_ascii=False, indent=2))

    def _run(self, *args):
        return subprocess.run(
            [sys.executable, str(SCRIPT)] + list(args),
            capture_output=True, text=True, encoding="utf-8", errors="replace")

    def _base(self, source_text="scanned=1908\n", target_text="scanned=1908\n",
              optional=False, wave=116, expect_hits=1):
        self._write("evidence/raw/w%d/g7_secretgate_w%d.txt" % (wave, wave),
                    source_text)
        self._write("docs/w%d-dispatch.md" % wave, target_text)
        target = {"file": "docs/w%d-dispatch.md" % wave, "pattern": r"scanned=(\d+)",
                  "expect_hits": expect_hits}
        if optional:
            target["optional"] = True
        self._spec(wave=wave, checks=[{
            "key": "scanned",
            "source": "evidence/raw/w%d/g7_secretgate_w%d.txt" % (wave, wave),
            "pattern": r"scanned=(\d+)",
            "targets": [target],
        }])

    def test_consistent_tree_is_rc0(self):
        self._base()
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        last = result.stdout.strip().splitlines()[-1]
        self.assertEqual("summary: wave=w116 checks=1 targets=1 mismatches=0 faults=0 rc=0", last)

    def test_value_mismatch_is_rc1(self):
        self._base(target_text="scanned=1910\n")
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(1, result.returncode, result.stdout + result.stderr)
        self.assertIn("MISMATCH key=scanned file=docs/w116-dispatch.md got=1910 "
                      "expected∈{1908}", result.stdout)
        self.assertTrue(result.stdout.strip().splitlines()[-1].endswith("rc=1"),
                        result.stdout)

    def test_target_zero_hit_is_rc2(self):
        self._base(target_text="scanned 未登记\n")
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("目标未命中", result.stdout)

    def test_spec_missing_is_rc2(self):
        self._write("docs/w116-dispatch.md", "scanned=1908\n")
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("spec 文件缺失", result.stdout)

    def test_spec_broken_json_is_rc2(self):
        self._spec(raw_text="{ not json")
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("无法解析 JSON", result.stdout)

    def test_root_is_honoured_and_target_escape_is_rc2(self):
        # 逃逸目标即使内容一致也必须 rc=2（用 --root 前缀校验把住）。
        outside = Path(str(self.root) + "_outside.txt")
        outside.write_text("scanned=1908\n", encoding="utf-8")
        self.addCleanup(lambda: outside.unlink() if outside.exists() else None)
        self._base()
        rel_escape = "../" + outside.name
        self._write("evidence/raw/w116/g7_secretgate_w116.txt", "scanned=1908\n")
        self._spec(checks=[{
            "key": "scanned",
            "source": "evidence/raw/w116/g7_secretgate_w116.txt",
            "pattern": r"scanned=(\d+)",
            "targets": [{"file": rel_escape, "pattern": r"scanned=(\d+)",
                         "expect_hits": 1}],
        }])
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("目标路径非法或逃逸", result.stdout)

    def test_optional_target_zero_hit_is_skip_rc0(self):
        self._base(target_text="未提到该数字\n", optional=True)
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("SKIP  key=scanned", result.stdout)

    def test_wave_latest_resolves_max_dir(self):
        for wave in (115, 116):
            self._base(wave=wave)
        result = self._run("--wave", "latest", "--root", str(self.root))
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("summary: wave=w116 checks=1 targets=1 mismatches=0 faults=0 rc=0",
                      result.stdout)

    # W117 strict-source（外审 M14 堵口）：源异值 = 口径未收敛 ⇒ rc=2（旧版只 WARN 放行）。
    def test_source_multi_value_is_fault_under_strict_source(self):
        self._base(source_text="scanned=1908\nscanned=1910\n",
                   target_text="scanned=1908\n")
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("FAULT key=scanned 源命中多值（strict-source）：{1908,1910}",
                      result.stdout)

    # W117 正控：同值重复（note/summary 各一遍）去重后不算多值 ⇒ rc=0。
    def test_source_identical_repeat_is_not_multi_value(self):
        self._base(source_text="scanned=1908\nscanned=1908\n",
                   target_text="scanned=1908\n")
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn("FAULT", result.stdout)

    # W117 元组比对（外审 EXT-E 堵口）：只改百分比 ⇒ rc=1（旧版只比分子时放行）。
    def test_percent_only_mutation_is_caught_by_tuple(self):
        self._base(source_text="累计 35/119 = 29%\n", target_text="累计 35/119 = 99%\n")
        self._spec(checks=[{
            "key": "func_cum",
            "source": "evidence/raw/w116/g7_secretgate_w116.txt",
            "pattern": r"累计 (\d+)/(\d+) = (\d+)",
            "targets": [{"file": "docs/w116-dispatch.md",
                         "pattern": r"累计 (\d+)/(\d+) = (\d+)",
                         "expect_hits": 1}],
        }])
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(1, result.returncode, result.stdout + result.stderr)
        self.assertIn("got=35.119.99", result.stdout)

    # W117 覆盖锚（外审 M12 堵口）：--expect-checks 与 spec 不符 ⇒ rc=2。
    def test_expect_checks_mismatch_is_fault(self):
        self._base()
        result = self._run("--wave", "116", "--root", str(self.root),
                           "--expect-checks", "2")
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("checks 数 1 != --expect-checks 2", result.stdout)

    def test_expect_checks_match_passes(self):
        self._base()
        result = self._run("--wave", "116", "--root", str(self.root),
                           "--expect-checks", "1", "--expect-targets", "1")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_expect_targets_mismatch_is_fault(self):
        self._base()
        result = self._run("--wave", "116", "--root", str(self.root),
                           "--expect-targets", "5")
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("targets 总数 1 != --expect-targets 5", result.stdout)

    # W117 仓内自证：--selftest 六形态全过 ⇒ rc=0（外审可按纸复跑）。
    def test_selftest_flag_is_green(self):
        result = self._run("--selftest")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        # W118：六形态 → 八形态（增覆盖指纹正控 / 换靶必红负控）。
        # W119：八形态 → 九形态（增「收窄 pattern 必红」——pattern 已纳入指纹）。
        # W120：九形态 → 十形态（增「收窄+bump 漏改命中数必红」——命中数锚）。
        self.assertIn("selftest: 10/10 形态符合预期", result.stdout)

    # ---- W120 命中数锚（E-120-02 / 呈主理人 P1-2 堵口） ----

    def test_target_without_expect_hits_is_fault(self):
        self._base()
        self._spec(checks=[{
            "key": "scanned",
            "source": "evidence/raw/w116/g7_secretgate_w116.txt",
            "pattern": r"scanned=(\d+)",
            "targets": [{"file": "docs/w116-dispatch.md",
                         "pattern": r"scanned=(\d+)"}],
        }])
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("缺 `expect_hits`", result.stdout)

    def test_expect_hits_mismatch_is_fault(self):
        # 收窄 pattern（只命中正确值）+ 声明仍记宽口径命中数 2 ⇒ 实际 1 != 2 必红。
        self._write("evidence/raw/w116/g7_secretgate_w116.txt", "scanned=1908\n")
        self._write("docs/w116-dispatch.md",
                    "三路 0（scanned=1908）\nscanned=9999\n")
        self._spec(checks=[{
            "key": "scanned",
            "source": "evidence/raw/w116/g7_secretgate_w116.txt",
            "pattern": r"scanned=(\d+)",
            "targets": [{"file": "docs/w116-dispatch.md",
                         "pattern": r"三路 0（scanned=(\d+)）",
                         "expect_hits": 2}],
        }])
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(2, result.returncode, result.stdout + result.stderr)
        self.assertIn("目标命中数不符", result.stdout)
        self.assertIn("实际 1 != 声明 2", result.stdout)

    def test_expect_hits_match_passes(self):
        self._write("evidence/raw/w116/g7_secretgate_w116.txt", "scanned=1908\n")
        self._write("docs/w116-dispatch.md",
                    "三路 0（scanned=1908）\nscanned=9999\n")
        self._spec(checks=[{
            "key": "scanned",
            "source": "evidence/raw/w116/g7_secretgate_w116.txt",
            "pattern": r"scanned=(\d+)",
            "targets": [{"file": "docs/w116-dispatch.md",
                         "pattern": r"三路 0（scanned=(\d+)）",
                         "expect_hits": 1}],
        }])
        result = self._run("--wave", "116", "--root", str(self.root))
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_fingerprint_covers_expect_hits(self):
        # 命中数声明进指纹：同 file/pattern、不同 expect_hits ⇒ 指纹不同。
        import importlib.util
        spec = importlib.util.spec_from_file_location(
            "nr_w120", SCRIPT)
        nr = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(nr)
        check_a = {"key": "scanned", "pattern": r"scanned=(\d+)",
                   "targets": [{"file": "docs/w116-dispatch.md",
                                "pattern": r"scanned=(\d+)", "expect_hits": 1}]}
        check_b = {"key": "scanned", "pattern": r"scanned=(\d+)",
                   "targets": [{"file": "docs/w116-dispatch.md",
                                "pattern": r"scanned=(\d+)", "expect_hits": 2}]}
        self.assertNotEqual(nr._spec_fingerprint([check_a]),
                            nr._spec_fingerprint([check_b]))


if __name__ == "__main__":
    unittest.main(verbosity=2)
