import org.jetbrains.dokka.gradle.DokkaExtension

// Top-level build file where you can add configuration options common to all subprojects/modules.
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.android.multiplatform) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.kotlin) apply false
    alias(libs.plugins.dokka)
    alias(libs.plugins.kover)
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

    kover(project(":omnia-core"))
    kover(project(":omnia-auth"))
    kover(project(":omnia-ui"))
    kover(project(":omnia-camera"))
    kover(project(":omnia-firebase"))
}

kover {
    reports {
        total {
            html {
                title = "Omnia KMP Library"
                htmlDir = layout.projectDirectory.dir("docs/site/coverage")
            }
        }
        filters {
            excludes {
                packages("org.esncy.omnia.library.ui.resources")
                classes(
                    "*ComposableSingletons*",
                    "*Preview*",
                    "org.esncy.omnia.library.ui.testing.*",
                )
                annotatedBy(
                    "org.esncy.omnia.library.ui.testing.OmniaPreview",
                    "androidx.compose.ui.tooling.preview.Preview",
                )
            }
        }
    }
}

tasks.matching { it.name == "koverHtmlReport" }.configureEach {
    val coverageDir = layout.projectDirectory.dir("docs/site/coverage")
    val dokkaDefaultsCss = layout.projectDirectory.file("docs/kover/dokka-defaults.css")
    val customCssFile = layout.projectDirectory.file("docs/kover/omnia-kover.css")
    val themeToggleIcon = layout.projectDirectory.file("docs/kover/theme-toggle.svg")
    val logoFile = layout.projectDirectory.file("docs/dokka/logo-icon.svg")

    inputs.files(dokkaDefaultsCss, customCssFile, themeToggleIcon, logoFile)

    doLast {
        val rootDir = coverageDir.asFile
        if (!rootDir.exists()) return@doLast

        val cssDir = File(rootDir, "css")
        if (cssDir.exists()) {
            if (dokkaDefaultsCss.asFile.exists()) {
                dokkaDefaultsCss.asFile.copyTo(File(cssDir, "dokka-defaults.css"), overwrite = true)
            }
            if (customCssFile.asFile.exists()) {
                customCssFile.asFile.copyTo(File(cssDir, "coverage.css"), overwrite = true)
            }
        }

        val imgDir = File(rootDir, "img").apply { mkdirs() }
        if (logoFile.asFile.exists()) {
            logoFile.asFile.copyTo(File(imgDir, "logo-icon.svg"), overwrite = true)
        }
        if (themeToggleIcon.asFile.exists()) {
            themeToggleIcon.asFile.copyTo(File(imgDir, "theme-toggle.svg"), overwrite = true)
        }

        // Sync dark mode with Dokka's "dokka-dark-mode" localStorage key
        val themeInitScript = """
            <script>
              (function() {
                var storage = localStorage.getItem("dokka-dark-mode");
                if (storage == null) {
                  var osDarkMode = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
                  if (osDarkMode === true) {
                    document.documentElement.classList.add("theme-dark");
                  }
                } else {
                  if (JSON.parse(storage) === true) {
                    document.documentElement.classList.add("theme-dark");
                  }
                }
              })();
            </script>
        """.trimIndent()

        val themeToggleScript = """
            <script>
              (function() {
                var btn = document.getElementById('theme-toggle-button');
                if (!btn) return;
                btn.addEventListener('click', function() {
                  var isDark = document.documentElement.classList.toggle('theme-dark');
                  localStorage.setItem('dokka-dark-mode', JSON.stringify(isDark));
                });
              })();
            </script>
        """.trimIndent()

        rootDir.walkTopDown().filter { it.isFile && it.extension == "html" }.forEach { htmlFile ->
            val relPath = htmlFile.relativeTo(rootDir).path.replace(File.separatorChar, '/')
            val depth = relPath.count { it == '/' }
            val pathToRoot = "../".repeat(depth)

            val faviconAndTheme = """
                <link href="${pathToRoot}img/logo-icon.svg" rel="icon" type="image/svg+xml">
                $themeInitScript
            """.trimIndent()

            val headerHtml = """
                <header class="navigation theme-dark" id="navigation-wrapper" role="banner">
                  <a class="library-name--link" href="${pathToRoot}index.html" tabindex="1">
                    Omnia KMP Library
                  </a>
                  <div class="library-version" id="library-version">
                    Coverage
                  </div>
                  <div class="navigation-controls">
                    <a class="omnia-topnav__link" id="homepage-link" href="https://docs.esncy.org/omnia-kmp/">
                      <span class="material-symbols-outlined omnia-topnav__icon" aria-hidden="true">menu_book</span>
                      <span>Docs</span>
                    </a>
                    <a class="omnia-topnav__link" href="https://docs.esncy.org/omnia-kmp/api/">
                      <span class="material-symbols-outlined omnia-topnav__icon" aria-hidden="true">api</span>
                      <span>API</span>
                    </a>
                    <a class="omnia-topnav__link" href="https://github.com/esn-cy/omnia-kmp" target="_blank" rel="noopener noreferrer">
                      <span class="material-symbols-outlined omnia-topnav__icon" aria-hidden="true">code</span>
                      <span>GitHub</span>
                    </a>
                    <button class="navigation-controls--btn navigation-controls--btn_theme" id="theme-toggle-button" type="button">
                      Switch theme
                    </button>
                  </div>
                </header>
            """.trimIndent()

            var content = htmlFile.readText()
            if (!content.contains("id=\"navigation-wrapper\"")) {
                content = content.replace("</head>", "$faviconAndTheme\n</head>")
                content = content.replace("<body>", "<body>\n$headerHtml")
                content = content.replace(
                    "<div class=\"footer\">",
                    "</div>\n<div class=\"footer\"><div class=\"footer--container\"><span>© 2026 ESN Cyprus</span><span>"
                )
                content = content.replace(
                    "</div>\n</body>",
                    "</span></div></div>\n$themeToggleScript\n</body>"
                )
                content = content.replace(
                    "</div>\n\n<div class=\"footer\">",
                    "</div>\n<div class=\"footer\">"
                )
                htmlFile.writeText(content)
            }
        }
    }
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

tasks.matching { it.name == "wasmRootPackageJson" }.configureEach {
    doLast {
        val pkgFile = layout.buildDirectory.file("wasm/package.json").get().asFile
        if (pkgFile.exists()) {
            pkgFile.writeText(
                pkgFile.readText().replace(
                    """"name": "${rootProject.name}"""",
                    """"name": "omnia-kmp-library""""
                )
            )
        }
    }
}

subprojects {
    apply(plugin = "maven-publish")
    apply(plugin = "org.jetbrains.kotlinx.kover")

    configurations.configureEach {
        resolutionStrategy {
            // objenesis 3.4 ships a malformed META-INF/INDEX.LIST that triggers InvalidJarIndexError on JDK 11 + Robolectric
            force("org.objenesis:objenesis:3.6")
        }
    }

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
