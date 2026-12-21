import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-design-liquid — Liquid Glass 渲染内核（liquid/ + motion/）
//
// W87 结构专波（C1）：从 :core-design 拆出。拆的是行数不是上限 ——
// liquid/ 33 文件 4079 行 + motion/ 3 文件 242 行 = 4321 行整体下沉，
// core-design 12600 → 8279（余 4321），本模块 600/4400（实占 4326 = 4321 + recordLayer 可见性放宽 5 行，余 74）。
// TOTAL_LINE_CAP 42500 一律不动（拆分不是扩容，W5 铁律 3）。
//
// ## 为什么单独成模块
//
// core-design 12600/12600 顶格（W75 起），任何新增 .kt 都先撞 G10。
// liquid/ 是纯渲染内核（RuntimeShader / 折射 / 阴影 / 阻尼拖拽），
// 不依赖任何业务符号（import 面只有 androidx + kotlin + java），
// 拆出后 core-design 只留 Glass 组件层（8279 行），两层各自有余量。
//
// ## 依赖方向（单向，不得成环）
//
// core-design → core-design-liquid（Glass 组件用 liquid 的 Backdrop / Highlight /
// Shadow / DampedDragAnimation 等渲染原语）。反向边由 G6 禁止边钉住：
// core-design-liquid 不认识任何业务模块、也不认识 core-design 本身。
//
// 包名刻意保持不变（com.rickeal.liquidharness.core.design.liquid / .motion）：
// 纯机械移动，app / core-overlay / feature-chat 的 import 一行都不用改。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.core.design.liquid"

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
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)

    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}