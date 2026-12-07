import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

plugins {
    base
}

val runtimeJar = layout.projectDirectory.file("lib/opendoja-0.2.5.jar")
val runtimeSha256 = "62a358576670fe5e63ff24cbfde1786accd2a4494ba2767e1ab97bbd57b12eb2"
val runtimeUrl = "https://github.com/GrenderG/openDoJa/releases/download/v0.2.5/opendoja-release.jar"

fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(65536)
        var count = input.read(buffer)
        while (count != -1) {
            digest.update(buffer, 0, count)
            count = input.read(buffer)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

val prepareRuntime by tasks.registering {
    group = "build setup"
    description = "Download and verify the pinned openDoJa runtime."
    outputs.file(runtimeJar)
    outputs.upToDateWhen {
        runtimeJar.asFile.isFile && sha256(runtimeJar.asFile) == runtimeSha256
    }
    doLast {
        val destination = runtimeJar.asFile
        if (destination.exists()) {
            check(sha256(destination) == runtimeSha256) {
                "The openDoJa checksum does not match. Remove lib/opendoja-0.2.5.jar and retry."
            }
        } else {
            destination.parentFile.mkdirs()
            val temporary = Files.createTempFile(destination.parentFile.toPath(), "opendoja-", ".part")
            try {
                val connection = URI(runtimeUrl).toURL().openConnection()
                connection.connectTimeout = 30000
                connection.readTimeout = 120000
                connection.getInputStream().use { input ->
                    Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING)
                }
                check(sha256(temporary.toFile()) == runtimeSha256) {
                    "The downloaded openDoJa checksum does not match. Retry the download."
                }
                Files.move(temporary, destination.toPath())
            } finally {
                Files.deleteIfExists(temporary)
            }
        }
    }
}

subprojects {
    if (path == ":desktop" || name.startsWith("chapter-")) {
        apply(plugin = "java")
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        dependencies {
            add("implementation", files(runtimeJar).builtBy(prepareRuntime))
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(17)
            options.encoding = "UTF-8"
            options.isDebug = true
            options.debugOptions.debugLevel = "source,lines,vars"
        }
        val moduleBuild = tasks.named("build")
        val moduleClean = tasks.named("clean")
        rootProject.tasks.named("build") {
            dependsOn(moduleBuild)
        }
        rootProject.tasks.named("clean") {
            dependsOn(moduleClean)
        }
    }
}

tasks.register("run") {
    group = "application"
    description = "Run the selected chapter (default: 1)."
    dependsOn(":desktop:run")
}
