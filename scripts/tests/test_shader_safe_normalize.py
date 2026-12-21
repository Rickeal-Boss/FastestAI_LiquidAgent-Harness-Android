#!/usr/bin/env python3
"""W75 行为用例：AGSL 零向量 normalize 守卫（W24-01 余项四件）。

背景：AGSL 的 normalize(0 向量) 返回 NaN，不是 0。可达点：
  1. gradSdRoundedRect 角点 cornerCoord=(0,0)；
  2. 画布正中心 centeredCoord=(0,0)，且 0*NaN=NaN 即使 depthEffect=0
     也污染外层 grad ⇒ refractedCoord=NaN ⇒ 黑斑（W24-01 原始缺陷残余路径）。
入口 lensApplyPlan 只挡 minDimension<=0 / 参数非正，挡不住 Size(w,1) 正控样本。

判据形态（如实声明判别力边界）：
  - AGSL 是字符串常量，JVM 无法执行其语义 ⇒ 本测试钉**源码形态**：
    helper 带 epsilon guard + 四个着色器内无裸 normalize 调用。
  - 文本形态抓不到「helper 被改成恒等返回 v」这类语义无效化 —— 由真机
    shader 探针（折射带 vs 纯 blur 像素差异）与四态数值判据兜底，不冒充行为级。

必红变异（见 evidence/raw/w75/mutation_shader_epsilon_w75.txt）：
  m1 删 safeNormalize helper 的 epsilon guard（改恒等返回）⇒ helper 用例红；
  m2 任一 AGSL 调用点回退裸 normalize ⇒ 无裸调用用例红。
"""

import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
# W87 结构专波（C1）：liquid/ 拆出为 :core-design-liquid ⇒ 测试路径随之迁移。
SHADERS = ROOT / "core-design-liquid" / "src" / "main" / "java" / "com" / "rickeal" / "liquidharness" / "core" / "design" / "liquid" / "Shaders.kt"


def shader_source() -> str:
    src = SHADERS.read_text(encoding="utf-8")
    if not src:
        raise AssertionError("Shaders.kt 不可读 —— 判据必须能读到源码，不得静默跳过")
    return src


def code_lines(src: str):
    """剔除 Kotlin 行注释与文档注释内的文本形态，只留实际 AGSL 字符串行。"""
    out = []
    in_block = False
    for line in src.splitlines():
        s = line.strip()
        if in_block:
            if s.endswith("*/"):
                in_block = False
            continue
        if s.startswith("/*") or s.startswith("*"):
            if not s.endswith("*/"):
                in_block = True
            continue
        if s.startswith("//"):
            continue
        out.append(line)
    return out


class ShaderSafeNormalizeTests(unittest.TestCase):
    def test_helper_has_epsilon_guard(self):
        """helper 必须存在且是零向量 guard，不是恒等返回（m1 必红）。"""
        src = shader_source()
        self.assertIn("float2 safeNormalize(float2 v)", src, "缺 safeNormalize helper —— 零向量 NaN 未修")
        self.assertIn("length(v) < 1e-6", src, "epsilon guard 缺失 —— m1 变异应判红")
        self.assertIn("float2(0.0)", src, "零向量必须降级为无方向，不能返回 NaN")
        self.assertIn(": normalize(v)", src, "非零向量必须保留原方向（不引入可见畸变）")

    def test_no_bare_normalize_in_agsl_code(self):
        """AGSL 字符串内除 helper 定义外不得有裸 normalize 调用（m2 必红）。"""
        bare = []
        for line in code_lines(shader_source()):
            # 负向后顾：safeNormalize( 不计入；helper 定义行只有一处 normalize(
            for m in re.finditer(r"(?<!safe)normalize\(", line):
                bare.append(line.strip())
        self.assertEqual(
            1, len(bare),
            f"AGSL 内裸 normalize 调用应为 1（仅 helper 定义），实得 {len(bare)}: {bare} —— m2 变异应判红",
        )

    def test_success_path_logs_once_for_device_evidence(self):
        """W24-01 触发信号③：成功路径必须有一次性的设备侧可观测事件（m3 必红）。"""
        lens = (ROOT / "core-design-liquid" / "src" / "main" / "java" / "com" / "rickeal" /
                "liquidharness" / "core" / "design" / "liquid" / "effects" / "Lens.kt")
        src = lens.read_text(encoding="utf-8")
        self.assertIn("AtomicBoolean", src, "一次性探针缺失 —— 逐帧日志会刷屏，device 取证不可用")
        self.assertIn("refractionActiveLogged.compareAndSet(false, true)", src,
                      "compareAndSet 守卫缺失 —— 探针会每帧打日志")
        self.assertIn("lens refraction active", src, "成功路径探针日志缺失 —— 触发信号③无设备侧证据")
        self.assertIn("renderEffect.applyRuntimeShader", src, "探针必须在 shader 应用之后（现场渲染）")

    def test_all_four_shaders_embed_sdf_prefix(self):
        """四个着色器必须共享 $RoundedRectSDF，否则 helper 只对部分着色器生效。"""
        src = shader_source()
        for name in (
            "RoundedRectRefractionShader",
            "RoundedRectRefractionWithDispersionShader",
            "DefaultHighlightShader",
            "AmbientHighlightShader",
        ):
            self.assertIn(name, src, f"缺着色器 {name}")
        self.assertGreaterEqual(
            src.count("$RoundedRectSDF"), 4,
            "四个着色器都应嵌入 $RoundedRectSDF —— 少一个则该着色器无 epsilon 守卫",
        )


if __name__ == "__main__":
    unittest.main(verbosity=2)
