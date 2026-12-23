package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W168：CyberJoystickSwitch 的**布尔开关状态语义**源码钉。
 *
 * 真机坐实（W167 观察项根因）：开关实际开着（默认 true），uiautomator 树里
 * `checked="false"` 恒定——`clickable(role = Role.Switch)` 只给角色不给状态，
 * 可选的 stateDescription 默认为 null ⇒ TalkBack/uiautomator 都读不到开/关。
 * 修复 = joystickToggle 改走 `toggleable(value = checked)`：自带 Checked 布尔语义
 * （映射 AccessibilityNodeInfo.isChecked，与 GlassSwitch 同款），双击仍切换。
 *
 * 必红变异：toggleable 回退 clickable ⇒ 正控红；value = checked 改常量 ⇒ 形态断言红。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重排」；语义面由真机判据兜底
 * （修复后 uiautomator dump 须读到 checked=true/false 随实际状态翻转）。
 */
class CyberJoystickSemanticsTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。 */
    private fun readModuleSource(moduleDir: String, relative: String): String {
        val candidates = listOf(File("../$moduleDir/$relative"), File("$moduleDir/$relative"))
        return candidates.firstOrNull { it.isFile }?.readText() ?: ""
    }

    @Test
    fun joystickToggleExposesCheckedSemantics() {
        val text = readModuleSource("core-design", "src/main/java/com/rickeal/liquidharness/core/design/CyberJoystickGestures.kt")
        assertTrue(text.isNotEmpty(), "CyberJoystickGestures.kt 源码不可达——本钉子不得静默跳过")
        val fnIdx = text.indexOf("internal fun Modifier.joystickToggle(")
        assertTrue(fnIdx > 0, "joystickToggle 必须存在")
        val body = text.substring(fnIdx)
        // 正控：必须走 toggleable 且 value 来自 checked 参数（uiautomator/TalkBack 的状态来源）。
        assertTrue(
            body.contains(".toggleable(") && body.contains("value = checked,"),
            "joystickToggle 必须走 toggleable(value = checked)（无障碍树 checked 恒 false 的修复点）",
        )
        // 修复不得顺手破坏已有语义面：role 与 stateDescription 逻辑必须保留。
        assertTrue(body.contains("role = Role.Switch"), "Role.Switch 必须保留（toggleable 的 role 参数）")
        assertTrue(
            body.contains("if (stateLabel != null) stateDescription = stateLabel"),
            "stateDescription 逻辑必须保留（文案仍由调用方传，ⓓ 观察项不代裁）",
        )
        // 负控：无状态的 clickable 形态不得复活（那是 checked 恒 false 的根因）。
        assertTrue(!body.contains(".clickable("), "clickable(role = Role.Switch) 无状态形态不得复活")
    }
}
