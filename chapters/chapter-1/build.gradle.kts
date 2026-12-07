import java.util.zip.ZipFile

val resourceDirectory = layout.projectDirectory.dir("src/main/resources")
val gameResources = listOf(
    "tbl/0.dat",
    "tbl/1.dat",
    "ico_big1.gif",
    "ico_small1.gif",
    "ico_tiny1.gif"
)

tasks.register("importResources") {
    group = "build setup"
    description = "Import chapter 1 resources from its original JAR and packed save seed."
    doLast {
        val jarPath = providers.gradleProperty("gameJar").orNull
            ?: error("The original JAR is missing. Supply -PgameJar=<path>.")
        val savePath = providers.gradleProperty("saveSeed").orNull
            ?: error("The initial save is missing. Supply -PsaveSeed=<path>.")
        val gameJar = rootProject.file(jarPath)
        val saveSeed = rootProject.file(savePath)
        check(gameJar.isFile) { "The original JAR was not found. Check -PgameJar." }
        check(saveSeed.isFile) { "The initial save was not found. Check -PsaveSeed." }

        ZipFile(gameJar).use { archive ->
            for (name in gameResources) {
                check(archive.getEntry(name) != null) {
                    "The JAR is missing $name. Supply the original chapter 1 JAR."
                }
            }
            for (name in gameResources) {
                val destination = resourceDirectory.file(name).asFile
                destination.parentFile.mkdirs()
                archive.getInputStream(archive.getEntry(name)).use { input ->
                    destination.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
        saveSeed.copyTo(resourceDirectory.file("initial-save.sp").asFile, overwrite = true)
    }
}

tasks.register("checkResources") {
    group = "verification"
    description = "Check that chapter 1's local game resources are present."
    doLast {
        for (name in gameResources + listOf("initial-save.sp", "chapter.properties")) {
            check(resourceDirectory.file(name).asFile.isFile) {
                "Chapter 1 is missing $name. Run :chapters:chapter-1:importResources as described in README.md."
            }
        }
    }
}
