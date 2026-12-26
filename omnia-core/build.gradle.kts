import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dokka)
}

group = libs.versions.packageName.get()
version = libs.versions.versionName.get()

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())

    android {
        namespace = libs.versions.packageName.get() + ".core"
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
    }

    iosArm64()

    wasmJs {
        outputModuleName = "omnia-core"
        browser()
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        val mobileMain = create("mobileMain") {
            dependsOn(commonMain.get())
        }

        commonMain.dependencies {
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            api(libs.lifecycle.viewmodel)
        }
        mobileMain.dependencies {
            implementation(libs.datastore.preferences)
        }
        androidMain {
            dependsOn(mobileMain)
            dependencies {
                implementation(libs.ktor.client.android)
                implementation(libs.app.update)
                implementation(libs.play.services.coroutines)
            }
        }
        iosMain {
            dependsOn(mobileMain)
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
            implementation(libs.js.browser)
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
}
