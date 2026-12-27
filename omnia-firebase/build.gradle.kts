@file:Suppress("UnstableApiUsage")
@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform)
    alias(libs.plugins.dokka)
}

group = libs.versions.packageName.get()
version = libs.versions.versionName.get()

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())

    android {
        namespace = libs.versions.packageName.get() + ".firebase"
        compileSdk {
            version = release(libs.versions.targetAndroid.get().toInt()) {
                if (libs.versions.targetAndroidMinor.get().isNotEmpty()) {
                    minorApiLevel = libs.versions.targetAndroidMinor.get().toInt()
                }
            }
        }
        minSdk = libs.versions.minAndroid.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.valueOf("JVM_" + libs.versions.java.get()))
        }

        withHostTest {}
    }

    iosArm64()

    swiftPMDependencies {
        iosMinimumDeploymentTarget.set(libs.versions.minIOS.get())
        swiftPackage(
            url = "https://github.com/esn-cy/firebase-telemetry-swiftpm",
            version = libs.versions.ios.firebase.get(),
            products = listOf(
                "FirebaseCore",
                "FirebaseAnalytics",
                "FirebaseCrashlytics",
                "FirebasePerformance"
            )
        )
    }

    wasmJs {
        outputModuleName = "omnia-firebase"
        browser()
    }

    sourceSets {
        commonMain.dependencies {
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.analytics)
            implementation(libs.firebase.crashlytics.ndk)
            implementation(libs.firebase.perf)
        }
        iosMain.dependencies {
        }
        wasmJsMain.dependencies {
            npm("firebase", libs.versions.wasm.firebase.get())
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.mockk)
            implementation(libs.robolectric)
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
}
