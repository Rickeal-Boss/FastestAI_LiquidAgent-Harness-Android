import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-design-interactive — 交互动效层（阻尼拖拽 + 交互高亮）
//
// W203 拆分总案第四批（用户 2026-12-29 字面批准执行）从 :core-design-liquid 拆出
// （G10 行数闸门：core-design-liquid 4500/4500 顶格 ⇒ 拆分而非调大上限）。
// 拆的是行数不是上限：core-design-liquid cap 600/4500 一字不动（4500 → 3483 实占）；
// 本模块 600/1300（实占 1017 + 测试，余 283；单文件最大 DampedDragAnimation 493 < 600）。
//
// 选 interactive/ 的理由：三文件**零 com.rickeal import**（只依赖 androidx/kotlinx），
// core-design-liquid 内**无其他文件 import interactive**（反向零引用），消费方 =
// core-design（Glass* 组件 16 文件）+ core-overlay（AppNavigationBars）——依赖图最干净。
// motion/（242 行）留守：体量小，且 CircularReveal 被 core-design 测试引用。
//
// 包名**保留** `core.design.liquid.interactive`（W95/W107/W203 同款）：下游 import 零
// 改动。namespace 同包名（零资源零 R import）。
//
//   :core-design → :core-design-interactive（Glass 组件消费拖拽/高亮）
//   :core-overlay → :core-design-interactive（AppNavigationBars）
//   本模块**零 project 依赖**（照 :core-design-liquid「零业务零 project 依赖」charter）
// 反向边由 G6 禁边钉住（全禁）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.core.design.liquid.interactive"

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
    // 零 project 依赖：渲染原语的「交互动效」层只认识 androidx / kotlinx。
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
