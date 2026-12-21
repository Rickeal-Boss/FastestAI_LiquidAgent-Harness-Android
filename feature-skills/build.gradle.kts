import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :feature-skills — 技能管理页 + 新建技能（W101 从 :feature-settings 拆出）
//
// 为什么要单独成模块（而不是调大 :feature-settings 的 G10 上限）：
//   :feature-settings 在 W100 后 3497/3500（余 3），批 F 的「新建技能」表单
//   （约 80 行）没有行位。G10 的纪律是「触顶 ⇒ 拆分，不是调大上限」
//   （docs/01-architecture.md §二），故把技能页整页迁出，模块上限 600。
//
// ⚠️ 依赖边界（本模块的**硬约束**，改之前先看 G6）：
//   只允许 → :core-model / :core-data / :core-design
//   与 :feature-settings 同口径（本模块需要 AppContainer 的 skills / skillWriter）。
//   feature ↛ feature：不得依赖 :feature-settings / :feature-chat / :feature-tools。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.rickeal.liquidharness.feature.skills"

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
}
