rootProject.name = "CloudstreamExtensions"

// Jeder Ordner mit einer build.gradle.kts wird automatisch als Extension gebaut.
// Ausgenommen sind Ordner, die mit "_" oder "." anfangen, und alles aus dieser Liste:
val deaktiviert = listOf<String>()

rootDir.listFiles().orEmpty()
    .filter { it.isDirectory && !it.name.startsWith("_") && !it.name.startsWith(".") }
    .filter { it.name !in deaktiviert && File(it, "build.gradle.kts").exists() }
    .forEach { include(it.name) }
