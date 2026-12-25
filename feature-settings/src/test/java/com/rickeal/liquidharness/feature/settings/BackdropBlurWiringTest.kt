package com.rickeal.liquidharness.feature.settings

import com.rickeal.liquidharness.core.data.SettingsRepository
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W167：背景模糊总闸的**接线形态**判据（WallpaperWiringTest 同款「写对了但没接上会静默失效」）。
 *
 * `GlassConfig.enableBackdropBlur` 是全 App 最贵的渲染开销总闸，`GlassBackdropBlurOverride`
 * 的 KDoc 自 W1 起声明「必须有一个用户能关掉它的入口」但入口一直没建。本波补齐全链：
 * 设置页开关（外观卡）→ ViewModel 双写（DataStore 持久 + 进程 override 即时）→
 * `:app` 启动读回灌 override。三处任一断链 = 开关静默失效，本测逐处钉死。
 *
 * ⚠️ W136 P2-1 先例：veil 的 `frozen = !isScrollInProgress` 同款「静止不重录」思路
 * 实测零收益 + 静止期冻旧帧，已回退并有负控钉（WallpaperWiringTest）——本波不做
 * veil 冻结，只做用户开关，勿混淆。
 */
class BackdropBlurWiringTest {

    private fun readSource(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过")
        return source!!
    }

    private fun appSource(relative: String): String =
        readSource("../app/$relative", "app/$relative")

    private fun settingsSource(relative: String): String =
        readSource(relative, "feature-settings/$relative")

    private fun dataSource(relative: String): String =
        readSource(
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/$relative",
            "core-data/src/main/java/com/rickeal/liquidharness/core/data/$relative",
        )

    @Test
    fun appearanceCardRendersBackdropBlurSwitch() {
        val source = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt")
        val cardIdx = source.indexOf("private fun AppearanceCard(")
        assertTrue(cardIdx > 0, "AppearanceCard 必须存在")
        val switchIdx = source.indexOf("R.string.settings_backdrop_blur", cardIdx)
        assertTrue(switchIdx > cardIdx, "外观卡必须渲染「背景模糊」开关行（settings_backdrop_blur）")
        val joystickIdx = source.indexOf("CyberJoystickSwitch(", switchIdx)
        assertTrue(joystickIdx > switchIdx, "开关行必须用 CyberJoystickSwitch（与诊断采集同款控件）")
        val checkedIdx = source.indexOf("checked = backdropBlur", joystickIdx)
        assertTrue(checkedIdx > joystickIdx, "开关 checked 必须绑定 backdropBlur 参数（受控组件）")
        // 参数必须真的进 AppearanceCard（签名 + 调用点双钉，防「参数声明了没传」）。
        assertTrue(
            source.contains("backdropBlur: Boolean,"), "AppearanceCard 签名必须声明 backdropBlur",
        )
        assertTrue(
            source.contains("backdropBlur = enableBackdropBlur"),
            "SettingsScreen 必须把 enableBackdropBlur 传进 AppearanceCard",
        )
        assertTrue(
            source.contains("onSetBackdropBlur = onSetBackdropBlur"),
            "SettingsScreen 必须把 onSetBackdropBlur 回调传进 AppearanceCard",
        )
    }

    @Test
    fun backdropBlurWiredFromDataStoreToOverride() {
        // 默认值：与 GlassConfig.enableBackdropBlur 默认（true）同源——关闸是用户显式动作。
        assertEquals(
            true, SettingsRepository.DEFAULT_ENABLE_BACKDROP_BLUR,
            "默认必须 true（现役观感零回归；关闸是显式动作）",
        )
        val repo = dataSource("SettingsRepository.kt")
        assertTrue(repo.contains("KEY_ENABLE_BACKDROP_BLUR"), "Repository 必须有持久化键")
        assertTrue(
            repo.contains("suspend fun setEnableBackdropBlur"), "Repository 必须有写入口",
        )
        // Route：直采 DataStore（单一真值源）+ 回调指向 ViewModel。
        val route = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt")
        assertTrue(
            route.contains("container.settings.enableBackdropBlur.collectAsStateWithLifecycle"),
            "Route 必须直采 DataStore 的 enableBackdropBlur",
        )
        assertTrue(
            route.contains("onSetBackdropBlur = viewModel::setEnableBackdropBlur"),
            "Route 回调必须指向 ViewModel.setEnableBackdropBlur",
        )
        // ViewModel：双写（DataStore 持久 + 进程 override 即时生效），顺序 = 先盘后 override。
        val vm = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsViewModel.kt")
        val funIdx = vm.indexOf("fun setEnableBackdropBlur(enabled: Boolean)")
        assertTrue(funIdx > 0, "ViewModel 必须有 setEnableBackdropBlur")
        val writeIdx = vm.indexOf("container.settings.setEnableBackdropBlur(enabled)", funIdx)
        assertTrue(writeIdx > funIdx, "必须先写 DataStore（持久真值源）")
        val overrideIdx = vm.indexOf("GlassBackdropBlurOverride.setBlurEnabled(enabled)", writeIdx)
        assertTrue(overrideIdx > writeIdx, "必须再写进程 override（即时生效，与 setGlassPreset 同款双写）")
        // :app：启动读回灌 override（否则重启后开关回 true，持久语义断链）。
        val main = appSource("src/main/java/com/rickeal/liquidharness/MainActivity.kt")
        assertTrue(
            main.contains("GlassBackdropBlurOverride.setBlurEnabled(container.settings.enableBackdropBlur.first())"),
            "MainActivity 启动必须读 DataStore 回灌 override（与 glassPreset 同款）",
        )
    
        val screen = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt")
        assertTrue(screen.contains("var veilBudgetOk by remember { mutableStateOf(false) }"))
        assertTrue(screen.contains("val veilOn = LocalGlassConfig.current.enableBackdropBlur && veilBudgetOk"))
        assertTrue(screen.contains("it.width > 0 && it.height > 0"))
        assertFalse(screen.contains("mutableStateOf(IntSize.Zero)"))
    }
}
