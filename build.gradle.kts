import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ktlint)
}

extensions.configure<KtlintExtension> {
    version.set("1.5.0")
    android.set(true)
    ignoreFailures.set(false)
    outputToConsole.set(true)
    filter {
        exclude("**/build/**")
        exclude("**/generated/**")
    }
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    extensions.configure<KtlintExtension> {
        version.set("1.5.0")
        android.set(true)
        ignoreFailures.set(false)
        outputToConsole.set(true)
        filter {
            exclude("**/build/**")
            exclude("**/generated/**")
        }
    }
}

val doBuild =
    tasks.register("do_build") {
        group = "build"
        description = "Build the Android release app and desktop release distribution."
        dependsOn(":androidApp:assembleRelease", ":composeApp:packageReleaseDistributionForCurrentOS")
    }

val doTest =
    tasks.register("do_test") {
        group = "verification"
        description = "Run Android unit tests and tests for every Kotlin Multiplatform target."
        dependsOn(":androidApp:test", ":composeApp:allTests")
        mustRunAfter(doBuild)
    }

val doLint =
    tasks.register("do_lint") {
        group = "verification"
        description = "Run strict ktlint checks and Android Lint."
        dependsOn(
            "ktlintCheck",
            ":composeApp:ktlintCheck",
            ":androidApp:ktlintCheck",
            ":androidApp:lint",
        )
        mustRunAfter(doTest)
    }

tasks.register("do_pr") {
    group = "verification"
    description = "Run do_build, do_test, and do_lint sequentially."
    dependsOn(doBuild, doTest, doLint)
}
