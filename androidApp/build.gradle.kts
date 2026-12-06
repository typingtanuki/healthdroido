import com.android.build.api.dsl.ApplicationExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlin.compose)
}
description = "Health and wellness dashboard for user-authorized Health Connect records and optional on-device activity tracking."

extensions.configure<ApplicationExtension> {
    namespace = "com.github.typingtanuki.healthdroido.androidApp"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.github.typingtanuki.healthdroido"
        minSdk {
            version = release(26)
        }
        targetSdk {
            version = release(37)
        }
        versionCode = 1
        versionName = "1.0.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(libs.activity.compose)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.org.json)
    testImplementation(libs.zxing.core)
}
