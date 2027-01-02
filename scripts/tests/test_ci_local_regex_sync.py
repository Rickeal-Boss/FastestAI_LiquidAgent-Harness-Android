#!/usr/bin/env python3
"""W223 行为级用例：CI 内联正则 ↔ 本地 w46 正则「逐字同源」机器对账。

背景：`.github/workflows/secret-scan.yml` 的 3b-ext 步骤内联了一份路径形态正则拷贝
（PATH_RE / DBLSEP_RE / UNC_RE / MNT_RE / USR_RE / POSIX_RE / GEN_RE / HOST_RE 及
H1 / HV1 / HV2），本地 `scripts/w46-local-secret-gate.sh` 另有同一组定义。
W221→W222 曾漂移一次（CI 侧缺 POSIX_RE 段），单靠注释「同口径」挡不住再犯。

W223 审查补面：同一份双拷贝还包括 -F 字面族（S1 / P1 / P2 / BS / U1 / U2 / U3 / U4 /
M1）与反斜杠工作区字面 W1（w46:54-65 ↔ secret-scan.yml:99-107/188），一并纳管；
「同步」的射程以本清单为准（其余注释/说明文字不在比对面）。

判据：按**行首赋值形态**（允许缩进）`VAR=...` 抽取目标变量，去掉缩进与行尾
shell 注释后整行（含变量名与引号风格）逐字相等；任一侧缺失 / 重复 / 差一个字符 ⇒ 红。
本文件不依赖 Gradle，EXPECTED_TESTS 只统计 Kotlin @Test，故本条不改变 Kotlin 基线。
"""
import re
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
CI_WORKFLOW = REPO_ROOT / ".github" / "workflows" / "secret-scan.yml"
LOCAL_GATE = REPO_ROOT / "scripts" / "w46-local-secret-gate.sh"

# 八条路径形态正则（六段 + 两个拼装体）+ hostname 分段拼装三件套 +
# -F 字面族 9 件（S1/P1/P2/BS/U1/U2/U3/U4/M1）+ 反斜杠工作区字面 W1。
REQUIRED_VARS = (
    "PATH_RE",
    "DBLSEP_RE",
    "UNC_RE",
    "MNT_RE",
    "USR_RE",
    "POSIX_RE",
    "GEN_RE",
    "HOST_RE",
    "H1",
    "HV1",
    "HV2",
    "S1",
    "P1",
    "P2",
    "BS",
    "U1",
    "U2",
    "U3",
    "U4",
    "M1",
    "W1",
)

_ASSIGN_PREFIX_RE = re.compile(r"^[ \t]*([A-Za-z_][A-Za-z0-9_]*)=")


def _strip_shell_comment(line):
    """去掉引号外的行尾 shell 注释（`#` 位于行首或空白之后），并 rstrip 空白。

    值内部的 `#`（引号内）与 `foo#bar` 形不截断；只剥行尾注释。
    """
    quote = None
    i = 0
    n = len(line)
    while i < n:
        ch = line[i]
        if quote is None:
            if ch in "'\"":
                quote = ch
            elif ch == "\\":
                i += 2
                continue
            elif ch == "#" and (i == 0 or line[i - 1] in " \t"):
                return line[:i].rstrip()
        elif quote == "'":
            if ch == "'":
                quote = None
        else:  # double quote
            if ch == "\\":
                i += 2
                continue
            if ch == '"':
                quote = None
        i += 1
    return line.rstrip()


def extract_target_assignments(text, names=REQUIRED_VARS):
    """按行首赋值形态抽取目标变量，返回 {name: [(lineno, normalized_line), ...]}。

    normalized_line = 去缩进后的整行（含变量名），行尾 shell 注释与尾空白已剥除。
    """
    wanted = set(names)
    found = {name: [] for name in names}
    for lineno, raw in enumerate(text.splitlines(), 1):
        m = _ASSIGN_PREFIX_RE.match(raw)
        if not m:
            continue
        name = m.group(1)
        if name not in wanted:
            continue
        normalized = _strip_shell_comment(raw.lstrip(" \t"))
        found[name].append((lineno, normalized))
    return found


def compare_assignments(ci_text, local_text, names=REQUIRED_VARS):
    """比对 CI 侧与本地侧同名赋值行，返回 {name: [problem, ...]}（空列表 = 同步）。"""
    ci_found = extract_target_assignments(ci_text, names)
    local_found = extract_target_assignments(local_text, names)
    report = {}
    for name in names:
        problems = []
        ci_hits = ci_found[name]
        local_hits = local_found[name]
        if not ci_hits:
            problems.append("CI side (secret-scan.yml) missing assignment: %s" % name)
        elif len(ci_hits) > 1:
            problems.append(
                "CI side (secret-scan.yml) defines %s %d times at lines %s"
                % (name, len(ci_hits), [ln for ln, _ in ci_hits])
            )
        if not local_hits:
            problems.append(
                "local side (w46-local-secret-gate.sh) missing assignment: %s" % name
            )
        elif len(local_hits) > 1:
            problems.append(
                "local side (w46-local-secret-gate.sh) defines %s %d times at lines %s"
                % (name, len(local_hits), [ln for ln, _ in local_hits])
            )
        if len(ci_hits) == 1 and len(local_hits) == 1:
            ci_ln, ci_line = ci_hits[0]
            lo_ln, lo_line = local_hits[0]
            if ci_line != lo_line:
                problems.append(
                    "mismatch for %s (CI L%d vs local L%d):\n  CI   : %r\n  local: %r"
                    % (name, ci_ln, lo_ln, ci_line, lo_line)
                )
        report[name] = problems
    return report


class CiLocalRegexSyncTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.ci_text = CI_WORKFLOW.read_text(encoding="utf-8")
        cls.local_text = LOCAL_GATE.read_text(encoding="utf-8")

    def test_required_vars_count_is_pinned_to_21(self):
        """W224：条数钉——REQUIRED_VARS 实算 21 条（8 正则 + 3 拼装 + 9 个 -F 字面 + W1）。

        W223 三处文档/提交信息宣称「24 条」而实算 21 条（外审 P2-1）。清单增删必须同步改这里，
        让条数宣称有机器对账、不再靠手算。
        """
        self.assertEqual(21, len(REQUIRED_VARS))

    def test_ci_local_assignments_verbatim_identical(self):
        """全量逐变量对账：两侧对应赋值行去缩进/去行尾注释后必须逐字相等。"""
        report = compare_assignments(self.ci_text, self.local_text)
        for name in REQUIRED_VARS:
            with self.subTest(var=name):
                self.assertEqual([], report[name], "\n".join(report[name]))

    def test_extractor_matches_indented_line_and_strips_comment(self):
        text = "          PATH_RE='abc'   # trailing note\n"
        found = extract_target_assignments(text, ("PATH_RE",))
        self.assertEqual([(1, "PATH_RE='abc'")], found["PATH_RE"])

    def test_extractor_keeps_hash_inside_quotes(self):
        text = "VAR1='a#b'  # real comment\n"
        found = extract_target_assignments(text, ("VAR1",))
        self.assertEqual([(1, "VAR1='a#b'")], found["VAR1"])

    def test_extractor_ignores_comments_and_midline_mentions(self):
        text = (
            "# PATH_RE='comment'\n"
            "echo PATH_RE='inline'\n"
            "local X=1\n"
        )
        found = extract_target_assignments(text, ("PATH_RE", "X"))
        self.assertEqual({"PATH_RE": [], "X": []}, found)

    def test_one_char_drift_on_ci_copy_is_red(self):
        """负控：把 CI 侧拷贝的任一条正则改一个字符 ⇒ 必报 mismatch（纯函数层，不改仓内文件）。"""
        ci_found = extract_target_assignments(self.ci_text)
        local_found = extract_target_assignments(self.local_text)
        ci_lines = {}
        local_lines = {}
        for name in REQUIRED_VARS:
            self.assertEqual(1, len(ci_found[name]), "CI side count: %s" % name)
            self.assertEqual(1, len(local_found[name]), "local side count: %s" % name)
            ci_lines[name] = ci_found[name][0][1]
            local_lines[name] = local_found[name][0][1]
        mutated = dict(ci_lines)
        target = mutated["POSIX_RE"]
        self.assertGreater(len(target), 8)
        mutated["POSIX_RE"] = target[:-1] + ("X" if target[-1] != "X" else "Y")
        self.assertNotEqual(ci_lines["POSIX_RE"], mutated["POSIX_RE"])
        report = compare_assignments(
            "\n".join(mutated[n] for n in REQUIRED_VARS) + "\n",
            "\n".join(local_lines[n] for n in REQUIRED_VARS) + "\n",
        )
        self.assertTrue(report["POSIX_RE"], "改一个字符后必须判红")
        for name in REQUIRED_VARS:
            if name == "POSIX_RE":
                continue
            with self.subTest(var=name):
                self.assertEqual([], report[name])

    def test_missing_on_one_side_is_red(self):
        report = compare_assignments("", "PATH_RE='x'\n", names=("PATH_RE",))
        self.assertTrue(report["PATH_RE"])

    def test_duplicate_definition_is_red(self):
        ci_text = "PATH_RE='x'\n  PATH_RE='x'\n"
        report = compare_assignments(ci_text, "PATH_RE='x'\n", names=("PATH_RE",))
        self.assertTrue(
            any("2 times" in p for p in report["PATH_RE"]), report["PATH_RE"]
        )


if __name__ == "__main__":
    unittest.main()
