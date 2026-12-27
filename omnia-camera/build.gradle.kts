@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.kotlin)
    alias(libs.plugins.dokka)
}

group = libs.versions.packageName.get()
version = libs.versions.versionName.get()

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())

    android {
        namespace = libs.versions.packageName.get() + ".camera"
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

        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    iosArm64()

    swiftPMDependencies {
        iosMinimumDeploymentTarget.set(libs.versions.minIOS.get())
        swiftPackage(
            url = "https://github.com/esn-cy/mlkit-barcode-swiftpm",
            version = libs.versions.ios.mlkit.get(),
            products = listOf("MLKitBarcodeScanning"),
        )
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            api(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.runtime.compose)
        }
        androidMain.dependencies {
            implementation(libs.activity.compose)
            implementation(libs.camera.core)
            implementation(libs.camera.camera2)
            implementation(libs.camera.lifecycle)
            implementation(libs.camera.view)
            implementation(libs.barcode.scanning)
        }
        iosMain.dependencies {
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.mockk)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(libs.compose.ui.test)
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
}
