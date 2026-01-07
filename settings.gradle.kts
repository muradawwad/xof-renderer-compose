import java.io.File
pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "xof-renderer-compose"

// Optional composite builds (if siblings exist)
val parent = settingsDir.parentFile
listOf(
    "xof-engine-spec",
    "xof-engine-runtime",
    "xof-engine-analytics"
).forEach { n ->
    val f = File(parent, n)
    if (f.exists()) includeBuild(f)
}
