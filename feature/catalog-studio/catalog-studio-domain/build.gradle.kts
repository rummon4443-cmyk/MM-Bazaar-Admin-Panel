plugins { id("org.jetbrains.kotlin.jvm") }
kotlin { jvmToolchain(17) }
dependencies {
    api(project(":core:model"))
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}
