import com.android.build.api.dsl.LibraryExtension
import com.lagradost.cloudstream3.gradle.CloudstreamExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

buildscript {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
    // Die drei Versionen passen zusammen. Nicht einzeln hochziehen.
    dependencies {
        classpath("com.android.tools.build:gradle:9.1.1")
        classpath("com.github.recloudstream:gradle:81b1d424d2")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.20")
    }
}

// ───── Hier anpassen ─────
val autor = "Ben"
// ─────────────────────────

allprojects {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

fun Project.cloudstream(configuration: CloudstreamExtension.() -> Unit) =
    extensions.getByName<CloudstreamExtension>("cloudstream").configuration()

fun Project.android(configuration: LibraryExtension.() -> Unit) =
    extensions.getByName<LibraryExtension>("android").configuration()

subprojects {
    apply(plugin = "com.android.library")
    apply(plugin = "com.lagradost.cloudstream3.gradle")

    cloudstream {
        // Auf GitHub wird der Repo-Name automatisch eingesetzt
        setRepo(System.getenv("GITHUB_REPOSITORY") ?: "user/repo")
        authors = listOf(autor)
    }

    android {
        namespace = "de.eigene.${project.name.lowercase()}"
        compileSdk = 36

        defaultConfig {
            minSdk = 21
        }

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_11
            targetCompatibility = JavaVersion.VERSION_11
        }
    }

    tasks.withType<KotlinJvmCompile> {
        compilerOptions {
            // Cloudstream selbst ist mit Java 11 gebaut, 1.8 wirft Inline-Fehler
            jvmTarget.set(JvmTarget.JVM_11)
            freeCompilerArgs.addAll(
                "-Xno-call-assertions",
                "-Xno-param-assertions",
                "-Xno-receiver-assertions",
                "-Xannotation-default-target=param-property"
            )
        }
    }

    dependencies {
        val cloudstream by configurations
        val implementation by configurations

        // Alle Klassen der Cloudstream-App
        cloudstream("com.lagradost:cloudstream3:pre-release")

        // Landen nicht in der .cs3, die App bringt sie schon mit.
        // Andere Bibliotheken funktionieren zur Laufzeit deshalb nicht einfach so.
        implementation(kotlin("stdlib"))
        implementation("com.github.Blatzar:NiceHttp:0.4.18")   // HTTP
        implementation("org.jsoup:jsoup:1.22.1")               // HTML
        implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.13.1") // JSON
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    }
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
