import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-chat-state — 对话页的**运行状态层**（ChatViewModel + 会话操作/压缩/历史映射）
//
// W95 结构专波从 :feature-chat 拆出（G10 行数闸门：feature-chat 3517/3520 余 3 ⇒ 拆分而非调大上限）。
// 与 W66 的 :core-chat 分工：
//   · :core-chat       = 纯状态模型与事件归约（无 ViewModel、无 Android Context）；
//   · :core-chat-state = 运行编排状态（ViewModel + ConversationOps + 手动压缩 + 历史映射），
//     依赖 :core-data（AppContainer）与 :core-agent-loop（AgentRunner 门面）。
// 依赖方向单向：core-chat / core-data / core-agent-loop → core-chat-state → feature-chat。
//
// 包名**保留** `feature.chat`：拆的是构建边界，不是 API 面；UI 侧 import 零改动。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rickeal.liquidharness.feature.chat.state"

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
    api(project(":core-chat"))
    api(project(":core-data"))
    api(project(":core-agent"))
    api(project(":core-agent-loop"))
    // W107：手动压缩 / 历史映射 / 流缓冲下沉为 :core-chat-history（本模块 1499/1500 触顶）。
    // 用 implementation 而非 api：新模块的类型**不进**本模块公开签名（`flushBuffer` 是
    // private，`ManualCompressOutcome` 无外部显式引用）；包名保留 feature.chat ⇒
    // 本模块三个调用文件 import 零改动。方向单向 core-chat-state → core-chat-history
    // （反向边由 G6 禁边钉住）。测试源集无需再声明一次 —— implementation 已进本模块
    // test 编译面（core-context 同款先例）。
    implementation(project(":core-chat-history"))
    implementation(project(":core-log"))

    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
