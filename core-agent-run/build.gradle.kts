import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-agent-run — run 载体 + 工具执行管线（TurnContext / RunState /
// ToolCallExecutor / ToolApprovalFlow / ToolResultCommit）
//
// W203 结构专波（拆分总案第一批，用户 2026-12-29 字面批准）从 :core-agent-loop 拆出
// （G10 行数闸门：core-agent-loop 3100/3100 顶格 ⇒ 拆分而非调大上限）。
// 拆的是行数不是上限：core-agent-loop cap 400/3100 一字不动（3100 → 1889 实占）；
// 本模块 400/1500（实占 1215 = 1211 搬入 + rollbackTerminalEmission KDoc +5 − RunState
// 头部压缩 2 + 包名保留 0，余 286；单文件最大 RunState 399 < 400）。
//
// 包名**保留** `core.agent.loop`（W95/W107 拆分同款）：包名是 API 面，Gradle 模块是构建
// 边界；保留包名让下游 import 零改动，拆分只搬文件不改调用方。
//
//   :core-agent-loop → :core-agent-run（TurnLoop 消费工具管线）
//   :core-agent-run  → :core-agent（端口/工具契约/approval/policy）、:core-model、
//                      :core-kernel（AgentPolicy）、:core-log（AgentLogStore）
// 反向边由 G6 禁边钉住。测试面：ToolResultCommitTest 用 core-context 的
// sanitizeForProvider ⇒ testImplementation :core-context（生产代码零 context 依赖）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rickeal.liquidharness.core.agent.run"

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
    api(project(":core-agent"))
    api(project(":core-model"))
    api(project(":core-kernel"))
    implementation(project(":core-log"))
    testImplementation(project(":core-context"))

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
