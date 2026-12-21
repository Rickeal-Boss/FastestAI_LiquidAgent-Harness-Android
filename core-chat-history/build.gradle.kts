import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-chat-history — 对话页的**历史装配层**（手动压缩 + 气泡/history 双向映射 + 流缓冲）
//
// W107 结构专波从 :core-chat-state 拆出（G10 行数闸门：core-chat-state 1499/1500 余 1，
// 单文件 ChatViewModel.kt 500/500 顶格 ⇒ 拆分而非调大上限）。
// 拆出内容（`wc -l` 实跑，纯搬迁、零净增行）：
//   · ManualCompress.kt        238 行（compressBubbles / 头锚 + 砍中段 + 尾部机械摘要）
//   · ChatHistoryMapper.kt     134 行（气泡 → 线上 history / 线上消息 → 气泡）
//   · StreamFlushBuffer.kt      52 行（流式 delta 节流缓冲）
//   = 424 行；`core-chat-state` 1499 → 1075。
//
// 拆的是**行数**，不是上限：本模块 400|600（单文件 400 / 模块 600，与 :core-log 同档），
// `core-chat-state` 仍是 500|1500，`TOTAL_LINE_CAP 43500` 不动。包名保留 ⇒ 拆分开销 0 行。
//
// 包名**保留** `com.rickeal.liquidharness.feature.chat`（与 W95 拆 :core-chat-state、
// W87 拆 :core-log 同款）：拆的是构建边界，不是 API 面；namespace 与 package 允许不一致
// （namespace = ...feature.chat.history，先例见 core-chat-state）。
// 保留包名 ⇒ 下游 import 零改动，`ChatViewModel` / `ConversationOps` / `SessionFootprint`
// 三个调用点一行都不用改。
//
// 可见性（W107 放宽，最小集 6 处，均在本模块、被 :core-chat-state 消费）：
//   HEAD_ANCHOR_BUBBLES / ManualCompressOutcome / compressBubbles /
//   List<ChatBubble>.toHistoryMessages(compression) / List<ChatMessage>.toChatBubbles() /
//   StreamFlushBuffer。
// **保持 internal 的 2 处**：SUMMARY_TOKENS_RESERVE（全仓 0 外部引用）、
//   ChatBubble.toHistoryMessages()（仅本模块内 + 随迁测试）。`MANUAL_COMPRESS_NOOP` 早已 public。
//
// 依赖方向单向：:core-chat-state / :feature-chat → :core-chat-history（反向边由
// arch-guard FORBIDDEN_EDGES 钉住）。本模块只放纯函数与纯内存结构：
// 零 Android Context、零 ViewModel、零 IO（可在 JVM 单测里直接断言）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rickeal.liquidharness.feature.chat.history"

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
    // 公开签名直接暴露的类型：
    //   ChatMessage / Role / TokenEstimator ← :core-model
    //   ChatBubble / SessionCompression     ← :core-chat
    //   ContextCompressor / CutPolicy / HardBudgetShrinker ← :core-context
    api(project(":core-model"))
    api(project(":core-chat"))
    api(project(":core-context"))
    // DEFAULT_COMPRESS_TARGET_RATIO 只在函数体里用（manualCompressor()），不进签名。
    implementation(project(":core-kernel"))

    // W108（P3-4 作用域收窄）：main 三文件零 `kotlinx.coroutines` 引用，仅随迁测试
    // ManualCompressTest 用 `runBlocking`。从 implementation 收窄为 testImplementation
    // ⇒ Android coroutines 不进主运行时类路径，与本模块「零 Android / 可 JVM 直测」自述一致。
    // 保留已验证的 android alias（仓内无 `libs.kotlinx.coroutines.core` 使用先例，避免 alias 解析风险）。
    testImplementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
