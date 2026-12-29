import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-design — Liquid Glass 设计系统（tokens / 颜色 / 动效 / 组件）
//
// 纯 Compose 模块：不依赖任何 project，这样 @Preview 不需要构造领域对象，
// 且 ModelDescriptor 变更不会触发 UI 全量重编译。
//
// 依赖用 api：feature 模块要能直接使用 core-design 暴露的 Compose 类型
// （Theme / Modifier 扩展 / 组件签名里出现 Material3 类型）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.core.design"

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
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    // GlassImageThumb 用 androidx.core.net.toUri（Uri → File），旧仓同款依赖。
    implementation(libs.androidx.core.ktx)

    // W87 结构专波（C1）：liquid/ + motion/ 下沉为 :core-design-liquid（4321 行），
    // 本模块 18 个 Glass 组件 import liquid 渲染原语 ⇒ api 传递（feature 模块经
    // core-design 仍可见 liquid 符号，app / core-overlay 的 import 零改动）。
    // 反向边由 G6 禁止边钉住：core-design-liquid ↛ core-design / 任何业务模块。
    api(project(":core-design-liquid"))
    // W203 拆分总案第四批：interactive/（阻尼拖拽 + 交互高亮）迁 :core-design-interactive
    //（Glass* 组件消费；零 project 依赖的交互动效层）。implementation：签名不泄漏。
    implementation(project(":core-design-interactive"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
