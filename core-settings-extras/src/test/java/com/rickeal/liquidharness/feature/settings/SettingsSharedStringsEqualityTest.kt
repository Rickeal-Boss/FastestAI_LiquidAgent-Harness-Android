package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * W203 拆分：五个共享动作键（settings_back / settings_action_save / settings_action_test /
 * settings_action_delete / settings_action_cancel）在 :feature-settings 与
 * :core-settings-extras **同值双写**（两侧留守文件都消费；AGP 资源合并对跨模块同值键
 * 取一不报错，但值分叉时会静默取高优先级一侧 —— 本测试逐字比对两侧值，分叉必红）。
 *
 * 必红变异：改任一侧任一共享键的文案 ⇒ assertEquals 失败。
 */
class SettingsSharedStringsEqualityTest {

    private val sharedKeys = listOf(
        "settings_back",
        "settings_action_save",
        "settings_action_test",
        "settings_action_delete",
        "settings_action_cancel",
    )

    @Test
    fun sharedActionKeysAreIdenticalAcrossBothModules() {
        for (key in sharedKeys) {
            assertEquals(
                "共享键 $key 必须两侧同值（AGP 资源合并静默取一侧，分叉即语义漂移）",
                featureSettingsValue(key),
                extrasValue(key),
            )
        }
    }

    private fun featureSettingsValue(key: String): String =
        readStrings("feature-settings").first { it.first == key }.second

    private fun extrasValue(key: String): String =
        readStrings("core-settings-extras").first { it.first == key }.second

    private fun readStrings(module: String): List<Pair<String, String>> {
        val rel = "src/main/res/values/strings.xml"
        val candidates = listOf("$module/$rel", rel)
        val f = candidates.map { File(it) }.firstOrNull { it.isFile }
        ?: throw AssertionError("$module strings.xml 不可达（已试 $candidates）—— 本钉子不得静默跳过")
        val regex = Regex("""<string name="([^"]+)">(.*?)</string""", RegexOption.DOT_MATCHES_ALL)
        return regex.findAll(f.readText()).map { it.groupValues[1] to it.groupValues[2].trim() }.toList()
    }
}
