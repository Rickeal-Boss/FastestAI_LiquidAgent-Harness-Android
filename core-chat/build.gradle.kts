import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-chat — 对话页的**纯状态层**（UI 状态 + 事件归约）
//
// W66 从 :feature-chat 拆出（G10 行数闸门：feature-chat 触顶 4000 ⇒ 拆分而非调大上限）。
// 只放「纯 Kotlin + Compose @Immutable 注解」的类型与纯函数归约器：
// 零 Android Context、零 ViewModel、零 UI 组件 —— 这样才能被 JVM 单测直接断言。
//
// 依赖方向单向：core-model / core-agent → core-chat → feature-chat。
// 严禁反向（见 arch-guard.sh 的 FORBIDDEN_EDGES）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.core.chat"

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
    // W95：EventReducer 用 loop 的 TRUNCATED_KIND（原经 :core-agent 传递可见）。
    // loop/ 拆出 :core-agent-loop 后显式声明；方向单向 core-chat → core-agent-loop → core-agent。
    implementation(project(":core-agent-loop"))

    // 本模块唯一的 Compose 依赖：`@Immutable` 注解（androidx.compose.runtime）。
    // BOM 必须在本模块自己声明一次：catalog 坐标不带版本，不能指望上游传递。
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.runtime)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
