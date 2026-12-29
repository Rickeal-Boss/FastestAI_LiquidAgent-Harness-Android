package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W203 拆分：五个共享动作键（settings_back / settings_action_save / settings_action_test /
 * settings_action_delete / settings_action_cancel）在 :feature-settings 与
 * :core-settings-extras **同值双写**（两侧留守文件都消费；AGP 资源合并对跨模块同值键
 * 取一不报错，但值分叉时会静默取高优先级一侧 —— 本测试逐字比对两侧值，分叉必红）。
 *
 * W205 订正（报告2 P3-1）：readStrings 的候选顺序改为 `../$module/$rel` 在前（照
 * GlassTintCallSitesTest 既有口径）—— 旧形态 `listOf("$module/$rel", rel)` 的第二候选
 * `rel` 相对**本模块**目录解析，feature-settings 侧会误读 core-settings-extras 的文件
 * ⇒ 两侧解析到同一文件，「等值」退化成自比，分叉不红。本波加 canonicalPath 自检钉住。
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
        val featureFile = stringsFile("feature-settings")
        val extrasFile = stringsFile("core-settings-extras")
        // W205 订正自检：两侧必须解析到**不同**的文件 —— 同文件 = 单侧自比（旧缺陷形态），
        // 分叉永不红。canonicalPath 不同 = 真双侧比对，钉子才承重。
        assertTrue(
            "两侧必须解析到不同文件（同文件 = 自比空转）：feature=${featureFile.canonicalPath} extras=${extrasFile.canonicalPath}",
            featureFile.canonicalPath != extrasFile.canonicalPath,
        )
        for (key in sharedKeys) {
            assertEquals(
                "共享键 $key 必须两侧同值（AGP 资源合并静默取一侧，分叉即语义漂移）",
                readStrings(featureFile).first { it.first == key }.second,
                readStrings(extrasFile).first { it.first == key }.second,
            )
        }
    }

    private fun stringsFile(module: String): File {
        val rel = "src/main/res/values/strings.xml"
        val candidates = listOf("../$module/$rel", "$module/$rel")
        return candidates.map { File(it) }.firstOrNull { it.isFile }
            ?: throw AssertionError("$module strings.xml 不可达（已试 $candidates）—— 本钉子不得静默跳过")
    }

    private fun readStrings(f: File): List<Pair<String, String>> {
        val regex = Regex("""<string name="([^"]+)">(.*?)</string""", RegexOption.DOT_MATCHES_ALL)
        return regex.findAll(f.readText()).map { it.groupValues[1] to it.groupValues[2].trim() }.toList()
    }
}
