import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-settings-extras — 设置「附加域」子页（MCP 管理 + 记忆页 + ExtrasViewModel）
//
// W203 拆分总案第二批（用户 2026-12-29 字面批准执行）从 :feature-settings 拆出
// （G10 行数闸门：feature-settings 3500/3500 顶格 ⇒ 拆分而非调大上限）。
// 拆的是行数不是上限：feature-settings cap 500/3500 一字不动（3500 → 2298 实占）；
// 本模块 500/1500（实占 1206 = 1202 搬入 + 4 行 R import，余 294；单文件最大 379 < 500）。
//
// 选「Extras 域」而非端点域的理由：端点屏与 SettingsViewModel 强耦合（EndpointOps 留
// core-data、SettingsViewModel 留守），而本域四文件对留守符号零代码引用（W101「技能页 +
// VM + Graph 整域迁出」同型）。
//
// 包名**保留** `feature.settings`（W95/W107/W203-P0 拆分同款）：包名是 API 面，Gradle
// 模块是构建边界；保留包名让下游 import 零改动。namespace 另取
// `...feature.settings.extras`（资源 R 类落此包，迁入文件补 1 行 R import，见各文件）。
//
//   :feature-settings → :core-settings-extras（SettingsRoute 消费三屏 + VM）
//   :core-settings-extras → :core-model / :core-data / :core-design（api）+ :core-log /
//   :core-mcp（implementation：ExtrasViewModel 显式 import McpServerConfig，照 W24
//   编译期依赖显式声明纪律从传递依赖升为显式）
// 反向边由 G6 禁边钉住。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.feature.settings.extras"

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
    implementation(project(":core-log"))
    implementation(project(":core-mcp"))

    // Compose 面照 core-overlay 模板：BOM 自声明一次（catalog 坐标不带版本）。
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
