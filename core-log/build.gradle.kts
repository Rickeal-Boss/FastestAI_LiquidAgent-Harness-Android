import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-log — 进程内诊断日志的环形缓冲（AgentLogStore）
//
// W87 结构专波（C2）：从 :core-kernel 拆出。core-kernel 449/450 触顶（余 1），
// 本模块只留 policy/AgentPolicy.kt（242 行）⇒ 上限 450 不动、余 208。
// 拆出的 AgentLogStore.kt 207 行 + 单测整体下沉，新模块上限 400/600
// （实占 207 + 测试，余量由拆出实占行 + 真实余量给出）。
// TOTAL_LINE_CAP 42500 一律不动（拆分不是扩容，W5 铁律 3）。
//
// ## 依赖方向（单向，不得成环）
//
// core-log → core-model（SecretRedactor 脱敏正则复用，不写第二份）。
// 反向边由 G6 禁止边钉住：core-log ↛ 任何其它模块。
//
// 包名刻意保持不变（com.rickeal.liquidharness.core.agent.log）：
// 纯机械移动，23 个 main 引用方 + 8 个 test 引用方的 import 一行都不用改。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rickeal.liquidharness.core.log"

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
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":core-model"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
