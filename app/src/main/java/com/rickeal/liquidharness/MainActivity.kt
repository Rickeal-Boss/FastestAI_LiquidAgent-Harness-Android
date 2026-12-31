package com.rickeal.liquidharness

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.rickeal.liquidharness.core.design.GlassBackdropBlurOverride
import com.rickeal.liquidharness.core.design.GlassConfig
import com.rickeal.liquidharness.core.design.GlassMaterialPreset
import com.rickeal.liquidharness.core.design.GlassPresetOverride
import com.rickeal.liquidharness.core.design.LiquidAgentTheme
import com.rickeal.liquidharness.ui.HarnessApp
import com.rickeal.liquidharness.ui.ShellCallbacks
import kotlinx.coroutines.flow.first

/**
 * 唯一 Activity。只做四件事：edge-to-edge、取容器、挂主题、挂导航壳。业务页面全部在
 * `feature-*` 模块里，`:app` 不承载任何业务逻辑（旧仓 `LiquidAgentApp.kt` 长到 1342 行的教训）。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as LiquidHarnessApplication).container
        // W216：app-ui ↛ app（G6 单向）⇒ 三个 :app 符号经 ShellCallbacks 注入壳 UI。
        val callbacks = ShellCallbacks(
            shareUsage = ::shareUsage,
            shareDiagnostics = ::shareDiagnostics,
            isProbeLine = DiagnosticLogSink::isProbeLine,
        )
        setContent {
            val darkTheme = isSystemInDarkTheme()
            // 玻璃渲染开关：读 core-design 的进程级覆盖值；W167 起设置页有「背景模糊」开关（DataStore 持久），
            // 启动读回灌 override（与下方 glassPreset 同款双写语义）。
            val glassConfig = GlassConfig(enableBackdropBlur = GlassBackdropBlurOverride.enabled)
            // W126 批D：启动读回玻璃质感预设档（DataStore 单一真值源）灌进程 override。首帧在协程读盘前
            // 是 BALANCED（= W125 标定值），读盘后切到持久档——与 GlassBackdropBlurOverride 的
            // 「进程内有效」语义同款，代价如实登记。
            LaunchedEffect(Unit) {
                GlassPresetOverride.apply(
                    GlassMaterialPreset.fromStorage(container.settings.glassPreset.first()),
                )
                GlassBackdropBlurOverride.setBlurEnabled(container.settings.enableBackdropBlur.first())
            }
            LiquidAgentTheme(darkTheme = darkTheme, glassConfig = glassConfig) {
                SyncSystemBarIcons(darkTheme = darkTheme)
                HarnessApp(container, callbacks)
            }
        }
    }
}

/**
 * 浅色主题下把状态栏 / 导航栏图标切成深色。项目走了 edge-to-edge（`setDecorFitsSystemWindows(false)`），
 * 系统不会再自动反色，只能自己在 [darkTheme] 变化时同步一次，否则浅色壁纸上的白图标几乎看不见。
 * 抽屉开合的覆盖见 LiquidDrawerShell（W131：开抽屉切浅色图标）。
 */
@Composable
private fun SyncSystemBarIcons(darkTheme: Boolean) {
    val view = LocalView.current
    LaunchedEffect(darkTheme) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}
