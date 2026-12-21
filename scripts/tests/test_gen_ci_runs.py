#!/usr/bin/env python3
"""`gen-ci-runs.py` 的判据用例（W93 新增）。

钉三件事：

1. **窗口不足判据**（W93 呈主理人线 P2-1）：`total_count` 大于取回条数且本波
   命中 0 条时，rc 必须是 1（判据未行使），且错误文案要能区分「窗口不足」与
   「确实没 run」—— 混成一个数字就等于把「没看见」写成「没有」。
2. **抬头的「生成时刻 vs 最新 run」差值**（W93 第四份外审 D4）：
   `newest_run_at` / `age_seconds` 必须可区分「尚未生成」与「漏取」。
3. **抬头不得自命中**：`exclude_current_run = yes` 只写形态不写具体 run 数字
   （W92 首跑实摔：抬头写数字被 `--check-runs` 的 `RUN_ID_RE` 当成未登记 run）。
"""
import importlib.util
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "gen-ci-runs.py"
SPEC = importlib.util.spec_from_file_location("gen_ci_runs_w93", MODULE_PATH)
GCR = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(GCR)


def payload(runs, total):
    return {"total_count": total, "workflow_runs": runs}


class WindowStateTests(unittest.TestCase):
    def test_enough(self):
        fetched, total, enough = GCR.window_state(payload([{"id": 1}], 1), 100)
        self.assertEqual((1, 1, True), (fetched, total, enough))

    def test_not_enough(self):
        # 取回 100 条、全量 364 条 ⇒ 窗口外提交没被看过
        fetched, total, enough = GCR.window_state(payload([{}] * 100, 364), 100)
        self.assertEqual((100, 364, False), (fetched, total, enough))


class RenderTests(unittest.TestCase):
    def test_age_seconds_positive(self):
        age = GCR._age_seconds("2026-12-05T06:00:00Z", "2026-12-05T06:10:00Z")
        self.assertEqual(600, age)

    def test_age_seconds_unknown(self):
        self.assertEqual(-1, GCR._age_seconds("", "2026-12-05T06:10:00Z"))
        self.assertEqual(-1, GCR._age_seconds("not-a-date", "2026-12-05T06:10:00Z"))

    def test_header_shape_and_no_run_digits(self):
        runs = [{"id": 47490000001, "name": "Build", "status": "completed",
                 "conclusion": "success", "event": "push",
                 "head_sha": "a" * 40, "created_at": "2026-12-05T06:00:00Z"}]
        text = GCR.render(runs, ["a" * 40], 364, "", "2026-12-05T06:10:00Z", True)
        self.assertIn("exclude_current_run = yes", text)
        self.assertIn("newest_run_at = 2026-12-05T06:00:00Z（age_seconds=600", text)
        self.assertIn("api_window_enough = yes", text)
        # 抬头行不得出现具体 run 数字（首行到「本文件条数」之前）
        header = text.split("本文件条数")[0]
        self.assertNotIn("47490000001", header)

    def test_window_false_rendered(self):
        text = GCR.render([], ["a" * 40], 364, "", "2026-12-05T06:10:00Z", False)
        self.assertIn("api_window_enough = no", text)


class MainExitCodeTests(unittest.TestCase):
    """端到端跑脚本本体（--stdin-json 离线模式），钉 rc 与文案。"""

    def _run(self, data, sha):
        with tempfile.TemporaryDirectory(prefix="gcr-w93-") as tmp:
            pf = Path(tmp) / "p.json"
            pf.write_text(json.dumps(data), encoding="utf-8")
            out = Path(tmp) / "o.txt"
            r = subprocess.run(
                [sys.executable, str(MODULE_PATH), "--stdin-json", str(pf),
                 "--sha", sha, "--out", str(out)],
                capture_output=True, text=True)
            # 必须在这里读：临时目录退出即删（W93 实摔：外面读会 FileNotFound）。
            text = out.read_text(encoding="utf-8") if out.exists() else ""
            return r, text

    def test_no_match_within_window_is_red(self):
        # 窗口够用但本波 head 无 run ⇒ rc=1（判据未行使）
        r, _ = self._run(payload([{"id": 1, "head_sha": "b" * 40,
                                   "created_at": "2026-12-05T06:00:00Z"}], 1),
                         "a" * 40)
        self.assertEqual(1, r.returncode)
        self.assertIn("未匹配到任何 run", r.stderr)

    def test_no_match_and_window_short_is_red_with_distinct_text(self):
        # 窗口不足 ⇒ 也给 rc=1，但文案必须说「窗口不足」，不得混同
        r, _ = self._run(payload([{"id": 1, "head_sha": "b" * 40,
                                   "created_at": "2026-12-05T06:00:00Z"}] * 100, 364),
                         "a" * 40)
        self.assertEqual(1, r.returncode)
        self.assertIn("API 窗口不足", r.stderr)

    def test_match_green(self):
        r, text = self._run(payload([{"id": 47490000002, "name": "Build",
                                      "status": "completed", "conclusion": "success",
                                      "event": "push", "head_sha": "a" * 40,
                                      "created_at": "2026-12-05T06:00:00Z"}], 1),
                            "a" * 40)
        self.assertEqual(0, r.returncode)
        self.assertIn("47490000002", text)


if __name__ == "__main__":
    unittest.main()
