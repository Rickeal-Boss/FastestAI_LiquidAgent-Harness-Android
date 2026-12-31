import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// =============================================================================
// :app — 壳：Application / MainActivity / NavHost / DI 组装
//
// 签名契约（CI 席约定，release.yml 经环境变量注入，本地可回退 -P）：
//   KEYSTORE_FILE / KEYSTORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD（环境变量，优先）
//   或 signing.storeFile / signing.storePassword / signing.keyAlias / signing.keyPassword（-P 兜底）
//   四者齐备才创建 release signingConfig；否则 release 退回 debug 签名 ——
//   保证无密钥时 assembleRelease 也能跑通（构建不许失败）。
//   凭据走环境变量而非 -P，避免口令出现在进程命令行 / Gradle 输出 / 失败报告 artifact。
// =============================================================================

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.rickeal.liquidharness"

    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.rickeal.liquidharness"
        minSdk {
            version = release(31)
        }
        targetSdk {
            version = release(36)
        }
        versionCode = 15
        versionName = "1.0.14"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // ---------------------------------------------------------------------
    // 签名：secrets 缺失时静默退回 debug 签名（构建不许失败）
    // ---------------------------------------------------------------------
    signingConfigs {
        // 环境变量优先（CI，口令不进命令行），本地 -P 兜底（开发机手动签名）。
        val storeFilePath = (providers.environmentVariable("KEYSTORE_FILE").orNull
            ?: project.findProperty("signing.storeFile"))?.toString()
        val storePasswordValue = (providers.environmentVariable("KEYSTORE_PASSWORD").orNull
            ?: project.findProperty("signing.storePassword"))?.toString()
        val keyAliasValue = (providers.environmentVariable("KEY_ALIAS").orNull
            ?: project.findProperty("signing.keyAlias"))?.toString()
        val keyPasswordValue = (providers.environmentVariable("KEY_PASSWORD").orNull
            ?: project.findProperty("signing.keyPassword"))?.toString()

        val hasSigning = !storeFilePath.isNullOrBlank() &&
            storePasswordValue != null &&
            keyAliasValue != null &&
            keyPasswordValue != null

        if (hasSigning) {
            create("release") {
                storeFile = file(storeFilePath!!)
                storePassword = storePasswordValue
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
                // ⚠️ 只写 enableV3Signing，**不要**加 enableV2Signing（旧仓 CI 实测）：
                //   AGP 9 按「minSdk 需要的最低方案」选签名方案，不是叠加 ——
                //   开启 v3 会取代 v2（写了 enableV2Signing 也是 v2=false）。
                //   minSdk 31 的设备全部支持 v3（Android 9 / API 28 引入），v3-only 合法，
                //   且相对 v2 多了密钥轮换（key rotation）能力。
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // 无密钥 -> findByName 返回 null -> 退回 debug 签名，构建不会失败
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // ---------------------------------------------------------------------
    // Lint（AGP 自带 Android Lint，不引入 detekt / ktlint）
    //
    // baseline 已存在（当前为空 `<issues>`，无冻结项）。W77 起 abortOnError=true：
    // Lint job 的 success 才代表「新增 error 为零」，不再是只出报告的软信号。
    // ⛔ 不要手工从 lint-results XML 合成 baseline —— 路径形态与 id 匹配规则由 lint 决定。
    // ---------------------------------------------------------------------
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        checkDependencies = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // W216：壳 UI 层（AppNavHost / AppNavigation / AppScaffold / ChatRoute / HarnessApp /
    // TabDockHost / TiltTransition）从 app 拆出为 :app-ui（app 1600/1600 顶格）。
    // 方向单向：:app → :app-ui；壳 UI 回调经 ShellCallbacks 注入（app-ui ↛ app）。
    implementation(project(":app-ui"))
    // 全部 feature（业务实现落在 feature 模块；app 只做壳与 DI 组装）
    implementation(project(":feature-chat"))
    // W203 拆分总案第三批：AppNavHost 诊断入口消费 :core-diagnostics。
    implementation(project(":core-diagnostics"))
    implementation(project(":feature-settings"))
    // W4 从 :feature-settings 拆出（G10 行数闸门：设置模块触顶 3000 ⇒ 拆分而非调大上限）
    implementation(project(":feature-tools"))
    // W101 从 :feature-settings 拆出（3497/3500 触顶；技能页 + 新建技能表单）
    implementation(project(":feature-skills"))
    // W70 从 :app 拆出覆盖层 UI 为 :core-overlay（会话抽屉 / 页签导航条）。
    // 只能声明在这里：G6 钉死「其他模块一律 ↛ core-overlay」，app 是唯一消费者。
    implementation(project(":core-overlay"))
    // W71（外审 P2-1）：app 直接 import core.design.*（TabSpec / Glass* 等），
    // 显式声明 :core-design 依赖——不再依赖 core-overlay 的 api 传递；
    // 若 core-overlay 改 api→implementation 或再拆分，app 不会隐性编译红。
    implementation(project(":core-design"))

    // W87 结构专波（C2）：DiagnosticLogSink 静态调用 AgentLogStore（已拆出为 :core-log）。
    implementation(project(":core-log"))

    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.material3)
    // 外壳的页签 / 抽屉 / 顶栏图标用 material-icons-extended（旧仓同一依赖）。
    // 不放进 core-design 的 api：设计系统的公开签名不暴露 ImageVector，图标是使用方的事。
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // JVM 单测（src/test/java，AGP 默认源集）
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
