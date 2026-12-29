import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-diagnostics — 会话诊断域（诊断页 + 工具轨迹卡）
//
// W203 拆分总案第三批（用户 2026-12-29 字面批准执行）从 :feature-chat 拆出
// （G10 行数闸门：feature-chat 3520/3520 顶格 ⇒ 拆分而非调大上限）。
// 拆的是行数不是上限：feature-chat cap 500/3520 一字不动（3520 → 2881 实占）；
// 本模块 500/900（实占 640 = 639 搬入 + 1 行 R import，余 260；单文件最大 351 < 500）。
//
// 消费方：DiagnosticsScreen ← app/AppNavHost（诊断入口）；ToolTraceGroup 的
// ChatTraceGroupCard / ChatToolCard / rememberTraceRenderItems / ToolTraceOrGroup ←
// feature-chat 的 ChatMessageList / ChatBubble（消息列表渲染工具轨迹）。
// ModelEndpointSheet / PlanProgress / ChatContextMeter 留守——前者是端点切换 UX 属
// 会话主体，后两者由 ChatScreen 内联消费。
//
// 包名**保留** `feature.chat`（W95/W107/W203 同款）；namespace 另取
// `...feature.chat.diagnostics`（R 类落新包：DiagnosticsScreen 的显式 R import 1:1 换，
// ToolTraceGroup 补 1 行）。
//
//   :feature-chat → :core-diagnostics（ChatMessageList/ChatBubble 消费轨迹卡）
//   :app → :core-diagnostics（AppNavHost 诊断入口）
//   :core-diagnostics → :core-model / :core-data / :core-chat / :core-design
// 反向边由 G6 禁边钉住。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.feature.chat.diagnostics"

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
    api(project(":core-chat"))
    api(project(":core-design"))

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
