#!/usr/bin/env python3
"""W121（用户裁决 1 ①）：⑩ 执行来源认证 · 轻量形态的行为用例。

attest() 是纯对账核心（网络无关）—— 正控 + 七类负控（数字不符 / run 失败 /
step 跳过 / 未登记 / 缺汇总行 / head 漂移 / 无 run）。解析器另测：CI 日志时间戳
前缀不锚行首、登记表反引号容忍。
"""

import importlib.util
import shutil
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "attest-selftest.py"
SPEC = importlib.util.spec_from_file_location("attest_selftest_w121", MODULE_PATH)
AT = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(AT)

# W122 EmitCodeTreeValidationTests 需要 verify_spec_truth（--emit 校验）与仓库根。
VT_PATH = Path(__file__).resolve().parents[1] / "verify_spec_truth.py"
VT_SPEC = importlib.util.spec_from_file_location("verify_spec_truth_w121", VT_PATH)
VT = importlib.util.module_from_spec(VT_SPEC)
VT_SPEC.loader.exec_module(VT)
REPO_ROOT = str(Path(__file__).resolve().parents[2])

RUN = {"id": 48986133357, "status": "completed", "conclusion": "success",
       "head_sha": "75d143551913f524c379354d7ee9eeedc2893b05"}
JOBS = [{"id": 150671911508, "name": "Arch guard (29 guards + mutation selftest)",
         "conclusion": "success",
         "steps": [{"name": "Mutation selftest (守卫自证)", "conclusion": "success"}]}]
LOGS = "2026-12-12T14:41:06.3812224Z selftest: 52/52 PASS  （38s）\n"
PAPER = ("# g6\nwave = w120\nhead = 04c51d2ca03037f384f91ab56a2fa7384600a950\n"
         "commit = 75d143551913f524c379354d7ee9eeedc2893b05（主批交付树）\n"
         "note = selftest 52/52 PASS（1632s 独占串行）\n"
         "arch-guard-selftest: head = 04c51d2ca03037f384f91ab56a2fa7384600a950"
         "  at = 2026-12-12T13:51:26Z\n")
HEADS = {"75d143551913f524c379354d7ee9eeedc2893b05"}


class AttestCoreTests(unittest.TestCase):
    def test_positive_control_passes(self):
        self.assertEqual([], AT.attest(RUN, JOBS, LOGS, PAPER, HEADS, RUN["head_sha"]))

    def test_summary_number_mismatch_is_fault(self):
        faults = AT.attest(RUN, JOBS, "selftest: 51/52 PASS", PAPER, HEADS,
                           RUN["head_sha"])
        self.assertTrue(any("不一致" in f for f in faults), faults)

    def test_run_failure_is_fault(self):
        faults = AT.attest(dict(RUN, conclusion="failure"), JOBS, LOGS, PAPER,
                           HEADS, RUN["head_sha"])
        self.assertTrue(any("conclusion=failure" in f for f in faults), faults)

    def test_mutation_step_skipped_is_fault(self):
        bad_jobs = [{"id": 1, "name": "Arch guard", "conclusion": "success",
                     "steps": [{"name": "Mutation selftest (守卫自证)",
                                "conclusion": "skipped"}]}]
        faults = AT.attest(RUN, bad_jobs, LOGS, PAPER, HEADS, RUN["head_sha"])
        self.assertTrue(any("Mutation selftest step conclusion=skipped" in f
                            for f in faults), faults)

    def test_unregistered_code_tree_is_fault(self):
        faults = AT.attest(RUN, JOBS, LOGS, PAPER, set(), RUN["head_sha"])
        self.assertTrue(any("登记表" in f for f in faults), faults)

    def test_missing_summary_line_is_fault(self):
        faults = AT.attest(RUN, JOBS, "no summary here", PAPER, HEADS,
                           RUN["head_sha"])
        self.assertTrue(any("缺 `selftest:" in f for f in faults), faults)

    def test_head_sha_drift_is_fault(self):
        faults = AT.attest(RUN, JOBS, LOGS, PAPER, HEADS, "a" * 40)
        self.assertTrue(any("head_sha=" in f for f in faults), faults)

    def test_missing_run_is_fault(self):
        faults = AT.attest(None, JOBS, LOGS, PAPER, HEADS, "a" * 40)
        self.assertTrue(any("无 Build run" in f for f in faults), faults)

    def test_arch_guard_job_missing_is_fault(self):
        faults = AT.attest(RUN, [{"id": 2, "name": "Lint", "conclusion": "success",
                                  "steps": []}], LOGS, PAPER, HEADS,
                           RUN["head_sha"])
        self.assertTrue(any("无 Arch guard job" in f for f in faults), faults)

    def test_paper_commit_drift_is_fault(self):
        # 纸 commit 行 != index code_tree ⇒ 纸树脱钩必红（用户裁决 1「纸内嵌执行头对账」）。
        bad = PAPER.replace("75d143551913f524c379354d7ee9eeedc2893b05", "c" * 40)
        faults = AT.attest(RUN, JOBS, LOGS, bad, HEADS, RUN["head_sha"])
        self.assertTrue(any("纸树脱钩" in f for f in faults), faults)

    def test_paper_missing_commit_line_is_fault(self):
        bad = "\n".join(ln for ln in PAPER.splitlines()
                        if not ln.startswith("commit = ")) + "\n"
        faults = AT.attest(RUN, JOBS, LOGS, bad, HEADS, RUN["head_sha"])
        self.assertTrue(any("缺 `commit" in f for f in faults), faults)

    def test_paper_embedded_head_outside_domain_is_fault(self):
        # 内嵌执行头既不等于纸 head 也不等于纸 commit ⇒ ⑯-b 同义复算失败必红。
        bad = PAPER.replace(
            "arch-guard-selftest: head = 04c51d2ca03037f384f91ab56a2fa7384600a950",
            "arch-guard-selftest: head = " + "d" * 40)
        faults = AT.attest(RUN, JOBS, LOGS, bad, HEADS, RUN["head_sha"])
        self.assertTrue(any("内嵌执行头" in f for f in faults), faults)

    def test_paper_missing_embedded_head_is_fault(self):
        bad = "\n".join(ln for ln in PAPER.splitlines()
                        if not ln.startswith("arch-guard-selftest:")) + "\n"
        faults = AT.attest(RUN, JOBS, LOGS, bad, HEADS, RUN["head_sha"])
        self.assertTrue(any("缺内嵌执行头" in f for f in faults), faults)


class ParseTests(unittest.TestCase):
    def test_log_summary_with_timestamp_prefix(self):
        # CI 日志行首是 ISO 时间戳前缀 —— 锚 `^` 会恒 miss（实测后修）。
        self.assertEqual((52, 52), AT.parse_selftest_summary(LOGS))

    def test_log_summary_missing(self):
        self.assertIsNone(AT.parse_selftest_summary("nothing here"))

    def test_paper_summary(self):
        self.assertEqual((52, 52), AT.parse_paper_selftest(PAPER))

    def test_registry_row_with_backticks(self):
        # w105 §五 排版带反引号：| `48986133357` | Build | `75d1435…` |
        text = ("| run id | 类型 | head | 说明 |\n"
                "|---|---|---|---|\n"
                "| `48986133357` | Build | `75d143551913f524c379354d7ee9eeedc2893b05`"
                " | W120 主批 tip |\n"
                "| `48986133354` | Secret scan | `75d143551913f524c379354d7ee9eeedc2893b05`"
                " | 同上 |\n")
        heads = AT.parse_registry_heads(text)
        self.assertEqual({"75d143551913f524c379354d7ee9eeedc2893b05"}, heads)

    def test_registry_row_without_backticks(self):
        # g0 证据纸形态（无反引号）同判。
        text = "| 48969215141 | Build       | 04c51d2ca03037f384f91ab56a2fa7384600a950 | tip |\n"
        self.assertEqual({"04c51d2ca03037f384f91ab56a2fa7384600a950"},
                         AT.parse_registry_heads(text))

    def test_index_code_tree_pending(self):
        self.assertIsNone(AT.parse_index_code_tree("# index\ncode_tree = pending\n"))
        self.assertEqual(
            "75d143551913f524c379354d7ee9eeedc2893b05",
            AT.parse_index_code_tree("# index\ncode_tree = 75d143551913f524c379354d7ee9eeedc2893b05\n"))


def _listing(*runs):
    return {"workflow_runs": list(runs)}


def _build_run(run_id, created="2026-12-12T21:48:00Z"):
    return {"id": run_id, "name": "Build", "created_at": created}


class SelectRunTests(unittest.TestCase):
    """W122（W121 外审 P2-1 修复）：main() 的 run 选择路径 —— 单提交波 NOTE
    分支在「排除当前 run」之前判定，必须真实可达；两阶段波正常排除当前 run。"""

    def test_single_commit_wave_current_run_is_note(self):
        # 单提交波：code_tree 的唯一 Build run 就是当前 run ⇒ NOTE（不是假红）。
        verdict, run = AT.select_run(_listing(_build_run(49030460066)), "49030460066")
        self.assertEqual("note", verdict)
        self.assertIsNone(run)

    def test_newest_current_run_two_builds_is_note(self):
        # 同 head 两条 Build（单提交波 + 重跑）：最新的就是当前 run ⇒ NOTE。
        old = _build_run(49011111111, "2026-12-12T20:00:00Z")
        cur = _build_run(49030460066, "2026-12-12T21:48:00Z")
        verdict, run = AT.select_run(_listing(old, cur), "49030460066")
        self.assertEqual("note", verdict)

    def test_two_stage_wave_excludes_current_and_picks_latest(self):
        # 两阶段波：当前 run 是收尾批（head 不同不在此列）；同 head 列表里
        # 排除当前 run 后取最新 ⇒ 选中的是主批 run。
        older = _build_run(49011111111, "2026-12-12T20:00:00Z")
        newer = _build_run(49029885835, "2026-12-12T21:42:10Z")
        verdict, run = AT.select_run(_listing(older, newer), "49030460066")
        self.assertEqual("run", verdict)
        self.assertEqual(49029885835, run["id"])

    def test_no_build_run_after_exclusion_is_none(self):
        # 只有当前 run 一条 Build 且被排除（current_run_id 不匹配任何 run id，
        # 例如列表里全是 Secret scan / 其它 head 的 run）⇒ none（fail-closed 由 attest 判）。
        verdict, run = AT.select_run(
            _listing({"id": 49030460039, "name": "Secret scan",
                      "created_at": "2026-12-12T21:48:00Z"}), "49030460066")
        self.assertEqual("none", verdict)
        self.assertIsNone(run)

    def test_non_build_workflows_ignored(self):
        # Secret scan 等非 Build workflow 不参与选择。
        secret = {"id": 49030460039, "name": "Secret scan",
                  "created_at": "2026-12-12T21:48:00Z"}
        build = _build_run(49029885835, "2026-12-12T21:42:10Z")
        verdict, run = AT.select_run(_listing(secret, build), "")
        self.assertEqual("run", verdict)
        self.assertEqual(49029885835, run["id"])


class EmitCodeTreeValidationTests(unittest.TestCase):
    """W122（W121 外审 P3-1 收口）：--emit --code-tree 必须 40hex，短 sha 拒绝。"""

    def test_short_sha_rejected(self):
        rc = VT.main(["--wave", "121", "--emit", "--code-tree", "f167ba35c995",
                      "--root", REPO_ROOT])
        self.assertEqual(2, rc)

    def test_full_sha_accepted(self):
        # W161：历史 w121 证据目录已删除；用 tmp 合成最小 emit 树（index + numbers + build.yml）
        # 保住 40hex 接受语义，不依赖历史文件常驻。
        tmp = Path(tempfile.mkdtemp(prefix="vt-w121-"))
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        wave = tmp / "evidence" / "raw" / "w121"
        wave.mkdir(parents=True)
        (wave / "index.md").write_text(
            "base = " + "a" * 40 + "\ncode_tree = pending\n"
            "final_evidence_tree = " + "b" * 40 + "\n"
            "prev_final_evidence_tree = " + "c" * 40 + "\n",
            encoding="utf-8",
        )
        (wave / "numbers.json").write_text("{}\n", encoding="utf-8")
        (tmp / ".github" / "workflows").mkdir(parents=True)
        shutil.copyfile(
            Path(REPO_ROOT) / ".github" / "workflows" / "build.yml",
            tmp / ".github" / "workflows" / "build.yml",
        )
        rc = VT.main(["--wave", "121", "--emit",
                      "--code-tree", RUN["head_sha"], "--root", str(tmp)])
        self.assertEqual(0, rc)


if __name__ == "__main__":
    unittest.main(verbosity=2)
