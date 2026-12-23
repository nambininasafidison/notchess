import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.junit)
}

tasks.test {
    // Integration tests with a real Stockfish (see tools/build-stockfish.sh --host).
    // Without the binary, they are skipped.
    val stockfishDir = rootProject.layout.projectDirectory.dir("build/stockfish-host")
    systemProperty("stockfish.dir", stockfishDir.asFile.absolutePath)
    // The analysis step of tools/calibrate_game_rating.py, when asked for.
    for (name in listOf("gameRating.games", "gameRating.out", "gameRating.workers")) {
        System.getProperty(name)?.let { systemProperty(name, it) }
    }
    if (System.getProperty("gameRating.games") != null) outputs.upToDateWhen { false }
    testLogging {
        events("skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// The patch to a new APK from any of the old ones, for the app's updates (see
// tools/publish-release.sh), with absolute paths:
// ./gradlew :core:apkPatch -Pold=/older.apk:/old.apk -Pnew=/new.apk -Ppatch=/out.patch
tasks.register<JavaExec>("apkPatch") {
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("app.notchess.core.update.ApkPatchToolKt")
    maxHeapSize = "1g"
    val files = listOf("old", "new", "patch").map { providers.gradleProperty(it) }
    argumentProviders.add(CommandLineArgumentProvider { files.map { it.get() } })
}
