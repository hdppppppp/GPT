import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // iOS 目标：需要在 Xcode 侧接入时，用 KMP 向导生成 iosApp 壳工程即可复用本模块
    listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            // Android 平台 HTTP 引擎（Ktor 3 必须显式指定引擎，否则启动即崩）
            implementation(libs.ktor.client.okhttp)
            // 热更新：整包更新 / 远程配置 / DEX 补丁下发（JitPack）
            implementation(libs.hotupdate)
        }
        iosMain.dependencies {
            // iOS 平台 HTTP 引擎
            implementation(libs.ktor.client.darwin)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            // COUI 2.x（ColorOS 17 风格，Compose Multiplatform：Android/iOS/桌面/Web 全支持）
            // 注：coui-blur 要求 minSdk 33 且当前未使用（材质模糊走不透明回退），故不引入
            implementation(libs.coui.ui)
            implementation(libs.coui.preference)
            implementation(libs.coui.icons)
        }
    }
}

// Compose Multiplatform 资源：生成 Res 类，双语字符串在 composeResources/values[-zh]/
compose {
    resources {
        packageOfResClass = "com.gis.app.resources"
    }
}

android {
    namespace = "com.gis.app"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()
    // SDK 次版本（COUI alpha20 要求 compile against 37.1）
    compileSdkMinor = libs.versions.androidCompileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "com.gis.app"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        // 版本号随 CI 每次构建自动递增（GITHUB_RUN_NUMBER），本地构建回退为 1.0.0 / 1
        val runNumber = System.getenv("GITHUB_RUN_NUMBER") ?: ""
        versionCode = (runNumber.toIntOrNull() ?: 1).coerceAtLeast(1)
        versionName = "1.0." + (runNumber.toIntOrNull()?.toString() ?: "0")
    }

    signingConfigs {
        create("release") {
            // 密钥由 GitHub Secrets 注入（CI）；本地无环境变量时 release 不签名
            val ksFile = System.getenv("KEYSTORE_FILE")
            val ksPass = System.getenv("KEYSTORE_PASSWORD")
            val ksAlias = System.getenv("KEY_ALIAS")
            val keyPass = System.getenv("KEY_PASSWORD")
            if (ksFile != null && ksPass != null && ksAlias != null && keyPass != null) {
                storeFile = file(ksFile)
                storePassword = ksPass
                keyAlias = ksAlias
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (System.getenv("KEYSTORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
