import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :feature-chat — 对话页 + 参数面板 + 多模态输入
//
// 依赖一次给足（业务实现下一单不需要再改构建脚本）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.rickeal.liquidharness.feature.chat"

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
    api(project(":core-agent"))
    api(project(":core-data"))
    api(project(":core-design"))
    // W66：状态层（ChatUiState / EventReducer）已拆到 :core-chat。
    // 用 api 而不是 implementation：:app 经 :feature-chat 传递可见这些公开类型。
    api(project(":core-chat"))
    // W95：运行状态层（ChatViewModel / ConversationOps 等）拆到 :core-chat-state。
    // UI 组件直接构造 / 观察 ChatViewModel ⇒ api 传递可见。
    api(project(":core-chat-state"))

    // W87 结构专波（C2）：ConversationOps 静态调用 AgentLogStore（已拆出为 :core-log）。
    implementation(project(":core-log"))
    // W107：ChatErrorPanel.kt 用 MANUAL_COMPRESS_NOOP（随手动压缩下沉到 :core-chat-history）。
    // 本仓纪律：用到的符号由用它的模块显式声明（W95 的 :core-log 同款）。
    implementation(project(":core-chat-history"))
    // W203 拆分总案第三批：诊断域（DiagnosticsScreen/ToolTraceGroup）迁 :core-diagnostics；
    // ChatMessageList/ChatBubble 消费轨迹卡。implementation：不对外暴露。
    implementation(project(":core-diagnostics"))

    // 本模块自己也要声明 BOM：catalog 里的 compose 坐标不带版本，
    // 不能只依赖 core-design 的 api platform 传递（可读性与隔离性都更好）。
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
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
