import org.jetbrains.dokka.gradle.DokkaExtension

// Top-level build file where you can add configuration options common to all subprojects/modules.
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.android.multiplatform) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.kotlin) apply false
    alias(libs.plugins.dokka)
}

val resolvedVersion: String = providers.gradleProperty("libVersion")
    .orElse(providers.environmentVariable("LIB_VERSION"))
    .map { it.removePrefix("v") }
    .orElse(libs.versions.versionName)
    .get()

dependencies {
    dokka(project(":omnia-core"))
    dokka(project(":omnia-auth"))
    dokka(project(":omnia-ui"))
    dokka(project(":omnia-camera"))
    dokka(project(":omnia-firebase"))
}

dokka {
    moduleName.set("Omnia KMP Library")
    dokkaPublications.html {
        outputDirectory.set(layout.projectDirectory.dir("docs/site/api"))
    }
    pluginsConfiguration.html {
        footerMessage.set("© 2026 ESN Cyprus")
        homepageLink.set("https://docs.esncy.org/omnia-kmp/")
        separateInheritedMembers.set(true)
        customAssets.from(layout.projectDirectory.file("docs/dokka/logo-icon.svg"))
        customStyleSheets.from(layout.projectDirectory.file("docs/dokka/omnia-dokka.css"))
        templatesDir.set(layout.projectDirectory.dir("docs/dokka/templates").asFile)
    }
}

subprojects {
    apply(plugin = "maven-publish")

    group = rootProject.libs.versions.packageName.get()
    version = resolvedVersion

    extensions.configure<PublishingExtension> {
        repositories {
            maven {
                name = "GitHubPackages"
                url = uri("https://maven.pkg.github.com/esn-cy/omnia-kmp")
                credentials {
                    username = providers.gradleProperty("gpr.user")
                        .orElse(providers.environmentVariable("GITHUB_ACTOR"))
                        .orNull
                    password = providers.gradleProperty("gpr.key")
                        .orElse(providers.environmentVariable("GITHUB_TOKEN"))
                        .orNull
                }
            }
        }

        publications.withType<MavenPublication>().configureEach {
            pom {
                name.set("Omnia KMP Library - ${project.name}")
                description.set("Shared Kotlin Multiplatform module (${project.name}) for Omnia apps.")
                url.set("https://docs.esncy.org/omnia-kmp/")
                scm {
                    url.set("https://github.com/esn-cy/omnia-kmp")
                    connection.set("scm:git:git://github.com/esn-cy/omnia-kmp.git")
                    developerConnection.set("scm:git:ssh://git@github.com/esn-cy/omnia-kmp.git")
                }
            }
        }
    }

    plugins.withId("org.jetbrains.dokka") {
        extensions.configure<DokkaExtension> {
            val moduleDoc = project.layout.projectDirectory.file("Module.md")
            dokkaSourceSets.configureEach {
                displayName.set(
                    when (name) {
                        "commonMain" -> "Common"
                        "mobileMain" -> "Mobile"
                        "androidMain" -> "Android"
                        "iosMain", "iosArm64Main" -> "iOS"
                        "wasmJsMain" -> "WASM"
                        else -> name
                    }
                )
                if (moduleDoc.asFile.exists()) {
                    includes.from(moduleDoc)
                }
                skipEmptyPackages.set(true)
                suppressGeneratedFiles.set(true)
                sourceLink {
                    localDirectory.set(rootProject.projectDir)
                    remoteUrl("https://github.com/esn-cy/omnia-kmp/blob/master")
                    remoteLineSuffix.set("#L")
                }
            }
            pluginsConfiguration.html {
                footerMessage.set("© 2026 ESN Cyprus")
                homepageLink.set("https://docs.esncy.org/omnia-kmp/")
                separateInheritedMembers.set(true)
                customAssets.from(rootProject.layout.projectDirectory.file("docs/dokka/logo-icon.svg"))
                customStyleSheets.from(rootProject.layout.projectDirectory.file("docs/dokka/omnia-dokka.css"))
                templatesDir.set(rootProject.layout.projectDirectory.dir("docs/dokka/templates").asFile)
            }
        }
    }
}
