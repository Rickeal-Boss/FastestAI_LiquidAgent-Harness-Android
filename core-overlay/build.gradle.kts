import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :core-overlay — 覆盖层 UI（会话抽屉 / 页签导航条）
//
// W70 从 :app 拆出（G10 行数闸门：app 1597/1600 触顶 ⇒ 结构腾行，拆分而非调大上限）。
// 只放「挂在壳层之上的覆盖层组件」：不认识导航、不认识 AppContainer、不认识
// TopDestination —— 文案与图标由调用方注入（TabSpec / String / 回调），
// 唯一自带的资源是抽屉自身的 strings（core-overlay 自己的 R，不碰 :app 的 R）。
//
// 依赖方向单向：:core-design → :core-overlay → :app。严禁反向与横跳
// （arch-guard.sh FORBIDDEN_EDGES：core-overlay 只许依赖 :core-design；
// 其他模块一律 ↛ core-overlay，app 除外 —— 它是唯一消费者）。
// TOTAL_LINE_CAP 42500 一律不动（W70 拆分不是扩容）。
// =============================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rickeal.liquidharness.core.overlay"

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
    api(project(":core-design"))
    // W203 拆分总案第四批：AppNavigationBars 消费阻尼拖拽动画（interactive 层）。
    // W24 显式声明纪律：现经 core-design api 传递可见，显式化为本边。
    implementation(project(":core-design-interactive"))

    // Compose 面与 core-design 现状同款：BOM 必须自声明一次（catalog 坐标不带版本，
    // 不能指望上游传递）；ui / foundation / material3 直接可用（组件签名里出现 M3 类型）。
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)

    // Icons.Filled.Add（会话抽屉）名义上住在 material-icons-core；本仓 catalog 只有
    // icons-extended 条目（W70 白名单不动 libs.versions.toml），extended ⊇ core，
    // 与 core-design / :app 同款声明。⚠️ 用 implementation 不用 api：图标是实现细节。
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
