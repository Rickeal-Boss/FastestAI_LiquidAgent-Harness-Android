import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :feature-settings — 设置页 + Agent 工具页 + 远程端点 CRUD
//
// 依赖一次给足（业务实现下一单不需要再改构建脚本）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.rickeal.liquidharness.feature.settings"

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

    // W203 拆分总案第二批：MCP/记忆子页域（McpServerEditScreen/McpServerListScreen/
    // MemoryScreen/ExtrasViewModel）迁 :core-settings-extras；SettingsRoute 消费三屏 + VM。
    // implementation：路由是唯一消费者，不对外暴露。
    implementation(project(":core-settings-extras"))

    // W187：SettingsViewModel 取消/刷新失败路径落 AgentLogStore warn 账（诊断，不落盘白名单）。
    implementation(project(":core-log"))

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
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.androidx.datastore.preferences)
}
