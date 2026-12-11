package com.androidide.data

object TemplateGenerator {

    fun generate(meta: ProjectMeta): LinkedHashMap<String, String> {
        val pkgPath = meta.packageName.replace('.', '/')
        val files = LinkedHashMap<String, String>()
        when (meta.templateEnum) {
            Template.EMPTY -> emptyActivity(meta, pkgPath, files)
            Template.COMPOSE -> compose(meta, pkgPath, files)
            Template.LIBRARY -> library(meta, pkgPath, files)
            Template.WEB -> web(meta, files)
        }
        files[".github/workflows/androidide.yml"] = buildWorkflow()
        files["README.md"] = "# ${meta.name}\n\nDibuat dengan androidIDE (build via GitHub Actions).\n"
        return files
    }

    private fun emptyActivity(meta: ProjectMeta, pkgPath: String, files: LinkedHashMap<String, String>) {
        files["settings.gradle.kts"] = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "${meta.name}"
            include(":app")
        """.trimIndent()

        val kotlin = meta.languageEnum == Language.KOTLIN
        files["build.gradle.kts"] = buildString {
            appendLine("plugins {")
            appendLine("    id(\"com.android.application\") version \"8.5.2\" apply false")
            if (kotlin) appendLine("    id(\"org.jetbrains.kotlin.android\") version \"2.0.20\" apply false")
            appendLine("}")
        }

        files["gradle.properties"] = """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            android.nonTransitiveRClass=true
        """.trimIndent()

        files["app/build.gradle.kts"] = buildString {
            appendLine("plugins {")
            appendLine("    id(\"com.android.application\")")
            if (kotlin) appendLine("    id(\"org.jetbrains.kotlin.android\")")
            appendLine("}")
            appendLine()
            appendLine("android {")
            appendLine("    namespace = \"${meta.packageName}\"")
            appendLine("    compileSdk = 35")
            appendLine()
            appendLine("    defaultConfig {")
            appendLine("        applicationId = \"${meta.packageName}\"")
            appendLine("        minSdk = ${meta.minSdk}")
            appendLine("        targetSdk = 35")
            appendLine("        versionCode = 1")
            appendLine("        versionName = \"1.0\"")
            appendLine("    }")
            appendLine()
            appendLine("    compileOptions {")
            appendLine("        sourceCompatibility = JavaVersion.VERSION_17")
            appendLine("        targetCompatibility = JavaVersion.VERSION_17")
            appendLine("    }")
            if (kotlin) {
                appendLine("    kotlinOptions {")
                appendLine("        jvmTarget = \"17\"")
                appendLine("    }")
            }
            appendLine("}")
        }

        files["app/src/main/AndroidManifest.xml"] = """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application
                    android:icon="@android:drawable/sym_def_app_icon"
                    android:label="@string/app_name"
                    android:theme="@style/Theme.App">
                    <activity android:name=".MainActivity" android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
        """.trimIndent()

        files["app/src/main/res/layout/activity_main.xml"] = """
            <?xml version="1.0" encoding="utf-8"?>
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:gravity="center"
                android:orientation="vertical">

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Hello, World!"
                    android:textSize="28sp" />
            </LinearLayout>
        """.trimIndent()

        files["app/src/main/res/values/strings.xml"] = """
            <resources>
                <string name="app_name">${meta.name}</string>
            </resources>
        """.trimIndent()

        files["app/src/main/res/values/themes.xml"] = """
            <resources>
                <style name="Theme.App" parent="android:Theme.Material.Light.NoActionBar" />
            </resources>
        """.trimIndent()

        if (kotlin) {
            files["app/src/main/java/$pkgPath/MainActivity.kt"] = """
                package ${meta.packageName}

                import android.app.Activity
                import android.os.Bundle

                class MainActivity : Activity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContentView(R.layout.activity_main)
                    }
                }
            """.trimIndent()
        } else {
            files["app/src/main/java/$pkgPath/MainActivity.java"] = """
                package ${meta.packageName};

                import android.app.Activity;
                import android.os.Bundle;

                public class MainActivity extends Activity {
                    @Override
                    protected void onCreate(Bundle savedInstanceState) {
                        super.onCreate(savedInstanceState);
                        setContentView(R.layout.activity_main);
                    }
                }
            """.trimIndent()
        }
    }

    private fun compose(meta: ProjectMeta, pkgPath: String, files: LinkedHashMap<String, String>) {
        files["settings.gradle.kts"] = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "${meta.name}"
            include(":app")
        """.trimIndent()

        files["build.gradle.kts"] = """
            plugins {
                id("com.android.application") version "8.5.2" apply false
                id("org.jetbrains.kotlin.android") version "2.0.20" apply false
                id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
            }
        """.trimIndent()

        files["gradle.properties"] = """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            android.nonTransitiveRClass=true
        """.trimIndent()

        files["app/build.gradle.kts"] = """
            plugins {
                id("com.android.application")
                id("org.jetbrains.kotlin.android")
                id("org.jetbrains.kotlin.plugin.compose")
            }

            android {
                namespace = "${meta.packageName}"
                compileSdk = 35

                defaultConfig {
                    applicationId = "${meta.packageName}"
                    minSdk = ${meta.minSdk}
                    targetSdk = 35
                    versionCode = 1
                    versionName = "1.0"
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                kotlinOptions {
                    jvmTarget = "17"
                }
                buildFeatures {
                    compose = true
                }
            }

            dependencies {
                implementation(platform("androidx.compose:compose-bom:2024.09.03"))
                implementation("androidx.activity:activity-compose:1.9.2")
                implementation("androidx.compose.material3:material3")
            }
        """.trimIndent()

        files["app/src/main/AndroidManifest.xml"] = """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application
                    android:icon="@android:drawable/sym_def_app_icon"
                    android:label="@string/app_name"
                    android:theme="@android:style/Theme.Material.Light.NoActionBar">
                    <activity android:name=".MainActivity" android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
        """.trimIndent()

        files["app/src/main/res/values/strings.xml"] = """
            <resources>
                <string name="app_name">${meta.name}</string>
            </resources>
        """.trimIndent()

        files["app/src/main/java/$pkgPath/MainActivity.kt"] = """
            package ${meta.packageName}

            import android.os.Bundle
            import androidx.activity.ComponentActivity
            import androidx.activity.compose.setContent
            import androidx.compose.foundation.layout.Box
            import androidx.compose.foundation.layout.fillMaxSize
            import androidx.compose.material3.MaterialTheme
            import androidx.compose.material3.Surface
            import androidx.compose.material3.Text
            import androidx.compose.ui.Alignment
            import androidx.compose.ui.Modifier

            class MainActivity : ComponentActivity() {
                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    setContent {
                        MaterialTheme {
                            Surface(modifier = Modifier.fillMaxSize()) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "Hello, World!")
                                }
                            }
                        }
                    }
                }
            }
        """.trimIndent()
    }

    private fun library(meta: ProjectMeta, pkgPath: String, files: LinkedHashMap<String, String>) {
        val kotlin = meta.languageEnum == Language.KOTLIN
        files["settings.gradle.kts"] = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "${meta.name}"
            include(":app")
        """.trimIndent()

        files["build.gradle.kts"] = buildString {
            appendLine("plugins {")
            appendLine("    id(\"com.android.library\") version \"8.5.2\" apply false")
            if (kotlin) appendLine("    id(\"org.jetbrains.kotlin.android\") version \"2.0.20\" apply false")
            appendLine("}")
        }

        files["gradle.properties"] = """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            android.nonTransitiveRClass=true
        """.trimIndent()

        files["app/build.gradle.kts"] = buildString {
            appendLine("plugins {")
            appendLine("    id(\"com.android.library\")")
            if (kotlin) appendLine("    id(\"org.jetbrains.kotlin.android\")")
            appendLine("}")
            appendLine()
            appendLine("android {")
            appendLine("    namespace = \"${meta.packageName}\"")
            appendLine("    compileSdk = 35")
            appendLine()
            appendLine("    defaultConfig {")
            appendLine("        minSdk = ${meta.minSdk}")
            appendLine("        consumerProguardFiles(\"consumer-rules.pro\")")
            appendLine("    }")
            appendLine()
            appendLine("    compileOptions {")
            appendLine("        sourceCompatibility = JavaVersion.VERSION_17")
            appendLine("        targetCompatibility = JavaVersion.VERSION_17")
            appendLine("    }")
            if (kotlin) {
                appendLine("    kotlinOptions {")
                appendLine("        jvmTarget = \"17\"")
                appendLine("    }")
            }
            appendLine("}")
        }

        files["app/consumer-rules.pro"] = ""

        if (kotlin) {
            files["app/src/main/java/$pkgPath/HelloLib.kt"] = """
                package ${meta.packageName}

                class HelloLib {
                    fun greet(): String = "Hello, Library!"
                }
            """.trimIndent()
        } else {
            files["app/src/main/java/$pkgPath/HelloLib.java"] = """
                package ${meta.packageName};

                public class HelloLib {
                    public String greet() {
                        return "Hello, Library!";
                    }
                }
            """.trimIndent()
        }
    }

    private fun web(meta: ProjectMeta, files: LinkedHashMap<String, String>) {
        files["index.html"] = """
            <!DOCTYPE html>
            <html lang="id">
            <head>
                <meta charset="UTF-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                <title>${meta.name}</title>
                <link rel="stylesheet" href="style.css" />
            </head>
            <body>
                <main>
                    <h1>Hello, World!</h1>
                    <p>${meta.name}</p>
                    <button id="btn">Klik saya</button>
                    <p id="out"></p>
                </main>
                <script src="script.js"></script>
            </body>
            </html>
        """.trimIndent()

        files["style.css"] = """
            body {
                margin: 0;
                min-height: 100vh;
                display: grid;
                place-items: center;
                font-family: system-ui, sans-serif;
                background: #101216;
                color: #e6e6e6;
            }
            main { text-align: center; }
            button {
                padding: 10px 20px;
                border: none;
                border-radius: 8px;
                background: #4f8cff;
                color: white;
                font-size: 16px;
                cursor: pointer;
            }
        """.trimIndent()

        files["script.js"] = """
            const btn = document.getElementById('btn');
            const out = document.getElementById('out');
            let clicks = 0;
            btn.addEventListener('click', () => {
                clicks += 1;
                out.textContent = 'Ditekan ' + clicks + ' kali';
            });
        """.trimIndent()
    }

    private fun buildWorkflow(): String {
        val d = '$'
        return """
            name: AndroidIDE Build

            on:
              workflow_dispatch:
                inputs:
                  build_type:
                    description: "Jenis build"
                    required: true
                    default: debug
                    type: choice
                    options:
                      - debug
                      - release
                      - both
                      - aab
                      - console

            jobs:
              build:
                runs-on: ubuntu-latest
                steps:
                  - name: Checkout repository
                    uses: actions/checkout@v4

                  - name: Set up JDK 17
                    if: ${d}{{ hashFiles('**/build.gradle.kts') != '' }}
                    uses: actions/setup-java@v4
                    with:
                      distribution: temurin
                      java-version: '17'

                  - name: Set up Gradle
                    if: ${d}{{ hashFiles('**/build.gradle.kts') != '' }}
                    uses: gradle/actions/setup-gradle@v4
                    with:
                      gradle-version: '8.9'

                  - name: Run Gradle build
                    if: ${d}{{ hashFiles('**/build.gradle.kts') != '' }}
                    run: |
                      case "${d}{{ inputs.build_type }}" in
                        debug)   TASKS="assembleDebug" ;;
                        release) TASKS="assembleRelease" ;;
                        both)    TASKS="assembleDebug assembleRelease" ;;
                        aab)     TASKS="bundleDebug bundleRelease" ;;
                        console) TASKS="assembleDebug" ;;
                      esac
                      gradle ${d}TASKS --no-daemon --stacktrace

                  - name: Upload Android artifacts
                    if: ${d}{{ hashFiles('**/build.gradle.kts') != '' }}
                    uses: actions/upload-artifact@v4
                    with:
                      name: build-${d}{{ inputs.build_type }}
                      path: |
                        **/build/outputs/apk/**/*.apk
                        **/build/outputs/bundle/**/*.aab
                        **/build/outputs/aar/*.aar
                      if-no-files-found: warn

                  - name: Run Console (web)
                    if: ${d}{{ hashFiles('index.html') != '' }}
                    run: |
                      zip -r web-console.zip . -x ".git/*" ".github/*"
                      echo "=== Console: proyek web dipaketkan ==="

                  - name: Upload console artifact
                    if: ${d}{{ hashFiles('index.html') != '' }}
                    uses: actions/upload-artifact@v4
                    with:
                      name: web-console
                      path: web-console.zip
                      if-no-files-found: error
        """.trimIndent()
    }
}
