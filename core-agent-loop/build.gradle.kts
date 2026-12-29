import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-agent-loop — 运行编排层（TurnLoop / GenerationRound / 上下文预算 / 自愈门面）
//
// W95 结构专波从 :core-agent 拆出（G10 行数闸门：core-agent 6495/6500 余 5 ⇒ 拆分而非调大上限）。
// 拆出内容是 core-agent/loop/（17 文件）+ AgentRunner / AgentRunnerCancel；AgentRequest 留 core-agent（prompt 组装引用，避免回环）
// —— 后者是 loop 的公开门面，跟 loop 同模块才能保持依赖单向：
//   :core-agent-loop → :core-agent（端口/工具契约/prompt/approval）
// 反向边（core-agent → core-agent-loop）是回环，编译期即红，由 G6 禁边钉住。
//
// 包名**保留** `core.agent` / `core.agent.loop`（与 W87 拆 :core-log 保留 `core.agent.log`
// 同款）：包名是 API 面，Gradle 模块是构建边界，两者不强制同名；保留包名让下游
// import 零改动，拆分只搬文件不改调用方。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rickeal.liquidharness.core.agent.loop"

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
    // 端口与工具契约在 :core-agent；本模块只做编排，不实现工具、不认识 HTTP。
    api(project(":core-agent"))
    api(project(":core-model"))
    api(project(":core-kernel"))
    api(project(":core-context"))
    implementation(project(":core-log"))
    // W203 拆分：run 载体 + 工具执行管线（TurnContext/RunState/ToolCallExecutor/
    // ToolApprovalFlow/ToolResultCommit）迁 :core-agent-run；本模块（TurnLoop/
    // GenerationRound/AgentRunner）消费它。implementation：不对外暴露管线类型。
    implementation(project(":core-agent-run"))

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
