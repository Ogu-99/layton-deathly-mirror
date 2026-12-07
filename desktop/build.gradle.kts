import groovy.json.JsonSlurper

plugins {
    application
}

val chapter = providers.gradleProperty("chapter").getOrElse("1")
require(chapter in (1..6).map(Int::toString)) {
    "The chapter must be a number from 1 to 6. Use -Pchapter=1."
}
val chapterProject = rootProject.findProject(":chapters:chapter-$chapter")
    ?: error("Chapter $chapter is not included yet. Use -Pchapter=1.")
val vmOptions = JsonSlurper().parse(file("vm-options.json")) as List<*>

dependencies {
    runtimeOnly(project(chapterProject.path))
}

application {
    mainClass.set("layton.desktop.Main")
    applicationDefaultJvmArgs = vmOptions.map { it as String }
}

tasks.named<JavaExec>("run") {
    dependsOn("${chapterProject.path}:checkResources")
    workingDir = rootProject.projectDir
}
