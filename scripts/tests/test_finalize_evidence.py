#!/usr/bin/env python3
"""W208 行为级用例：证据链收口一体化脚本 scripts/finalize-evidence.sh。

背景（W202 外审 P2）：「回填 aux/index 后忘重算 MANIFEST」同型 slip 连发两次 → CI
真红；finalize-evidence.sh 把 gen-manifest + verify-manifests 钉成一条命令。
本文件是该包装脚本的行为测试（参数闸 / 管道传播 / slip 修复正控），由 CI 既有
unit-tests step 在 Gradle 之前执行。EXPECTED_TESTS 只统计 Kotlin @Test，故本条
不影响该基线。

夹具 = 临时树整链实跑：拷入 gen-manifest.py / verify-manifests.py /
finalize-evidence.sh 三件 + 写两个桩（w46-local-secret-gate.sh：W220 起第 3 步
为 fail-closed 3b-ext 复扫；verify-wave-anchors.py：W222 起第 4 步锚句对账——
真门依赖 git 与全树/台账，夹具只钉管道行为）+ 合成 evidence/raw/w<N>/ 单个探针
证据件 + 最小 build.yml（verify-manifests 无 flag 全仓模式的 ⑫ 钉波判据需要
CURRENT_WAVE）。不触碰真实 evidence/ 与真实 git 树。

必红样本（变异提示，改动后至少一条用例必红）：
  1. 删参数数字闸（非数字直接透传）⇒ UsageTests 两条必红；
  2. `|| exit $?` 改 `|| true` ⇒ gen 失败传播用例必红；
  3. 末行 OK 字样改写 / 删 gen 步骤 ⇒ happy path 与 slip 修复用例必红；
  4. 删 step 3 的 `bash "$GATE" || exit $?` 传播 ⇒ 3b-ext 失败传播用例必红；
  5. 删 step 3 的 GATE 存在性检查 ⇒ 缺脚本用例必红；
  6. 删 step 4 的 `python3 "$ANCHORS" || exit $?` 传播 ⇒ 锚句失败传播用例必红（W222）；
  7. 删 step 4 的 ANCHORS 存在性检查 ⇒ 缺锚句脚本用例必红（W222）。
"""

import hashlib
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

SCRIPTS = Path(__file__).resolve().parents[1]  # scripts/

COPIED = ("gen-manifest.py", "verify-manifests.py", "finalize-evidence.sh")
BASH_MISSING = shutil.which("bash") is None


class FinalizeEvidenceFixture(unittest.TestCase):
    """临时树夹具：三件脚本 + 两个桩 + 一个探针证据件 + 最小 build.yml。"""

    WAVE = 208

    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="fe-w208-"))
        (self.root / "scripts").mkdir()
        for name in COPIED:
            shutil.copy2(SCRIPTS / name, self.root / "scripts" / name)
        # W220：finalize 第 3 步 = 3b-ext 复扫（fail-closed）。真门依赖 git 与全仓
        # 扫描，夹具只钉「被调用 / rc 传播 / 缺脚本判 2」这三条管道行为。
        self.gate = self.root / "scripts" / "w46-local-secret-gate.sh"
        self.gate.write_text("#!/usr/bin/env bash\nexit 0\n", encoding="utf-8")
        # W222：finalize 第 4 步 = 波次锚句对账（fail-closed）。真门依赖 git 历史
        # 与台账，夹具同上只钉管道行为。
        self.anchors = self.root / "scripts" / "verify-wave-anchors.py"
        self.anchors.write_text("#!/usr/bin/env python3\n", encoding="utf-8")
        wave_dir = self.root / "evidence" / "raw" / ("w%d" % self.WAVE)
        wave_dir.mkdir(parents=True)
        self.probe = wave_dir / ("aux_gates_w%d.txt" % self.WAVE)
        self.probe.write_bytes(b"probe\n")
        workflows = self.root / ".github" / "workflows"
        workflows.mkdir(parents=True)
        (workflows / "build.yml").write_text(
            "# minimal fixture: verify-manifests ⑫ 钉波判据的 CURRENT_WAVE 来源\n"
            "CURRENT_WAVE: '%d'\n" % self.WAVE,
            encoding="utf-8",
        )

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def run_script(self, *args):
        return subprocess.run(
            ["bash", "scripts/finalize-evidence.sh", *args],
            cwd=str(self.root), capture_output=True, text=True, timeout=120)

    def manifest_path(self):
        return (self.root / "evidence" / "raw" / ("w%d" % self.WAVE)
                / ("MANIFEST_w%d.txt" % self.WAVE))


@unittest.skipIf(BASH_MISSING, "bash 不可用（Windows 裸 cmd 环境）；CI 与 PortableGit bash 环境必跑")
class UsageTests(FinalizeEvidenceFixture):
    def test_missing_arg_prints_usage_exit_2(self):
        r = self.run_script()
        self.assertEqual(2, r.returncode)
        self.assertIn("usage:", r.stderr)
        self.assertNotIn("finalize-evidence:", r.stdout)

    def test_non_numeric_arg_prints_usage_exit_2(self):
        r = self.run_script("abc")
        self.assertEqual(2, r.returncode)
        self.assertIn("usage:", r.stderr)
        self.assertNotIn("finalize-evidence:", r.stdout)


@unittest.skipIf(BASH_MISSING, "bash 不可用（Windows 裸 cmd 环境）；CI 与 PortableGit bash 环境必跑")
class PipelineTests(FinalizeEvidenceFixture):
    def test_happy_path_last_line_is_ok_and_manifest_regenerated(self):
        r = self.run_script(str(self.WAVE))
        self.assertEqual(0, r.returncode, r.stdout + r.stderr)
        self.assertEqual(
            "finalize-evidence: wave=%d OK" % self.WAVE,
            r.stdout.strip().splitlines()[-1])
        self.assertTrue(self.manifest_path().is_file(),
                        "gen 步骤必须落地 MANIFEST_w%d.txt" % self.WAVE)

    def test_gen_failure_propagates_without_ok_line(self):
        # evidence/raw/w999 不存在 ⇒ gen-manifest rc=2，包装脚本必须原样传播、
        # 不打印 OK 行（fail-closed，不吞不绕）。
        r = self.run_script("999")
        self.assertEqual(2, r.returncode)
        self.assertNotIn("finalize-evidence: wave=999 OK", r.stdout)

    def test_verify_failure_propagates_without_ok_line(self):
        # W210（外审 B-P3-2）：第二步 verify-manifests 失败必须原样传播退出码、
        # 不打印 OK 行。造一个与当前波无关的坏清单：gen-manifest 只重写本波清单，
        # w207 的错哈希留在树上 ⇒ verify 全仓复算 rc=1 ⇒ 包装脚本必须非 0 退出。
        bad_wave = self.root / "evidence" / "raw" / "w207"
        bad_wave.mkdir(parents=True)
        (bad_wave / "aux_gates_w207.txt").write_bytes(b"probe-207\n")
        wrong = hashlib.sha256(b"something-else\n").hexdigest()
        (bad_wave / "MANIFEST_w207.txt").write_text(
            "# 1 件全列\n%s  9  evidence/raw/w207/aux_gates_w207.txt\n" % wrong,
            encoding="utf-8")
        r = self.run_script(str(self.WAVE))
        self.assertNotEqual(0, r.returncode, r.stdout + r.stderr)
        self.assertNotIn("finalize-evidence: wave=%d OK" % self.WAVE, r.stdout)

    def test_stale_manifest_repaired_by_single_command(self):
        # slip 场景正控（W202 P2 同型）：先按旧内容生成清单，再「回填」探针文件但
        # 忘重算 ⇒ 清单里是旧哈希；跑一条 finalize-evidence 必须同时补上
        # gen + verify 并转绿，清单哈希与新内容一致。
        stale = hashlib.sha256(b"probe\n").hexdigest()
        self.manifest_path().write_text(
            "# 1 件全列\n"
            "%s  6  evidence/raw/w%d/aux_gates_w%d.txt\n"
            % (stale, self.WAVE, self.WAVE),
            encoding="utf-8")
        self.probe.write_bytes(b"probe-v2\n")
        r = self.run_script(str(self.WAVE))
        self.assertEqual(0, r.returncode, r.stdout + r.stderr)
        self.assertIn(hashlib.sha256(b"probe-v2\n").hexdigest(),
                      self.manifest_path().read_text(encoding="utf-8"))
        self.assertEqual(
            "finalize-evidence: wave=%d OK" % self.WAVE,
            r.stdout.strip().splitlines()[-1])

    def test_gate_failure_propagates_without_ok_line(self):
        # W220：第 3 步 3b-ext 复扫失败必须原样传播退出码、不打印 OK 行。
        self.gate.write_text("#!/usr/bin/env bash\nexit 1\n", encoding="utf-8")
        r = self.run_script(str(self.WAVE))
        self.assertEqual(1, r.returncode, r.stdout + r.stderr)
        self.assertNotIn("finalize-evidence: wave=%d OK" % self.WAVE, r.stdout)

    def test_missing_gate_is_fault_exit_2(self):
        # W220：缺 3b-ext 复扫脚本 ⇒ fail-closed（rc=2 + FAULT 提示），不得静默绿。
        self.gate.unlink()
        r = self.run_script(str(self.WAVE))
        self.assertEqual(2, r.returncode, r.stdout + r.stderr)
        self.assertIn("FAULT:", r.stderr)
        self.assertNotIn("finalize-evidence: wave=%d OK" % self.WAVE, r.stdout)

    def test_anchors_failure_propagates_without_ok_line(self):
        # W222（ⓓ-②）：第 4 步锚句对账失败必须原样传播退出码、不打印 OK 行。
        self.anchors.write_text(
            "#!/usr/bin/env python3\nimport sys\nsys.exit(1)\n", encoding="utf-8")
        r = self.run_script(str(self.WAVE))
        self.assertEqual(1, r.returncode, r.stdout + r.stderr)
        self.assertNotIn("finalize-evidence: wave=%d OK" % self.WAVE, r.stdout)

    def test_missing_anchors_is_fault_exit_2(self):
        # W222（ⓓ-②）：缺锚句对账脚本 ⇒ fail-closed（rc=2 + FAULT 提示），不得静默绿。
        self.anchors.unlink()
        r = self.run_script(str(self.WAVE))
        self.assertEqual(2, r.returncode, r.stdout + r.stderr)
        self.assertIn("FAULT:", r.stderr)
        self.assertNotIn("finalize-evidence: wave=%d OK" % self.WAVE, r.stdout)


if __name__ == "__main__":
    unittest.main()
