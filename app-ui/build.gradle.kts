import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :app-ui — 壳 UI 层（W216 从 :app 拆出）
//
// 为什么要单独成模块（而不是调大 :app 的 G10 上限）：
//   :app 行数触顶（W216 迁入 7 个 ui 文件 1140 行占了绝大多数），W203 拆分总案收口
//   五模块后 app 挂账；W216「app 命名裁决已定」按结构拆分执行——**拆的是行数不是上限**：
//   :app 上限 350/1600 一字不动，本模块 400/1400（实占行数以 arch-guard 实跑为准），TOTAL_LINE_CAP 49999 不动。
//
// 命名规则（W216 落档，见 docs/01-architecture.md §2.3）：
//   core-*  = 无 feature 依赖的纯层；feature-* = 业务页；app-* = 壳与壳的 UI；
//   本模块 = 壳 UI 层，依赖 feature-* 与 core-*，仅被 :app 消费（app-ui ↛ app）。
//
// 包名**保留** `com.rickeal.liquidharness.ui`（下游 import 零改动）；namespace 同名
// `com.rickeal.liquidharness.ui` ⇒ R 类落本模块包（4 个 ui 文件 R import 1:1 换）。
// 三个 :app 符号（shareUsage / shareDiagnostics / DiagnosticLogSink.isProbeLine）
// 仍留 :app（w55 写点自检与 LiquidHarnessApplication 钉住），经 ShellCallbacks 注入。
//
//   :app-ui → core-model / core-data / core-design / core-design-liquid / core-overlay /
//             core-diagnostics / feature-chat / feature-settings / feature-skills / feature-tools
//   :app → :app-ui（唯一消费者）
// 反向边由 G6 禁边钉住。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.ui"

    compileSdk {
        version = release(36)
    }

    defaultConfig {
        minSdk {
            version = release(31)
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":core-model"))
    api(project(":core-data"))
    api(project(":core-design"))
    implementation(project(":core-design-liquid"))
    // W70 覆盖层 UI（会话抽屉 / 页签导航条）；本模块是壳 UI，消费其公开组件。
    implementation(project(":core-overlay"))
    // W203 诊断域：AppNavHost 诊断入口消费 DiagnosticsScreen / DiagnosticsRoute。
    implementation(project(":core-diagnostics"))
    implementation(project(":feature-chat"))
    implementation(project(":feature-settings"))
    implementation(project(":feature-skills"))
    implementation(project(":feature-tools"))

    // 本模块自己也要声明 BOM：catalog 里的 compose 坐标不带版本。
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
