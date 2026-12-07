# Professor Layton and the Mansion of the Deathly Mirror

Recovered Java source with a desktop launcher.
The original Japanese text and game behavior are preserved.

The game uses openDoJa for the original phone graphics, input, audio and
storage APIs.

## Requirements

- JDK 25. Set `JAVA_HOME` to its installation directory.
- Internet access for the first Gradle and openDoJa downloads.
- The original chapter 1 JAR and its accompanying packed `.sp` save seed
  to run the game. 

The Gradle Wrapper pins Gradle 9.2.1. The build downloads openDoJa 0.2.5
and verifies its SHA-256 checksum. Java sources and bytecode target Java 17.
The desktop runtime uses the newer JDK.

## Build

From this directory in PowerShell:

```powershell
.\gradlew.bat build
```

This compiles every included chapter and the desktop launcher. Compilation
Generated files go into each module's `build/` directory.
On macOS or Linux use `sh ./gradlew build`. 

## Supply the game resources

Paths may be absolute or relative to this project directory:

```powershell
.\gradlew.bat :chapters:chapter-1:importResources `
    "-PgameJar=C:\path\to\chapter-1\bin\Professor_Layton_and_the_Mansion_of_the_Deathly_Mirror.jar" `
    "-PsaveSeed=C:\path\to\chapter-1\sp\Professor_Layton_and_the_Mansion_of_the_Deathly_Mirror.sp"
```

The task copies only `tbl/0.dat`, `tbl/1.dat` and the three chapter icons
from the JAR. It copies the packed save seed as `initial-save.sp`.
These files stay under `chapters/chapter-1/src/main/resources/` and are
ignored by Git. 

The prepared local project already has these resources. A fresh clone
needs the import step. The game reads the packed `tbl` archive directly.

## Run and debug

```powershell
.\gradlew.bat run
.\gradlew.bat run -Pchapter=1
```

Both commands run chapter 1. Only the selected chapter is placed on the
desktop runtime classpath. Selecting a chapter not included yet reports
an error. Each chapter keeps its own save in `saves/chapter-N.sp`.
The launcher creates that file from the seed on the first run.
Subsequent runs preserve the player's save. `clean` does not delete saves.

If you use IntelliJ, open this directory as a Gradle project. Select JDK 25 as the
project SDK and Gradle JVM, then run `build` once to fetch openDoJa.
Create a Gradle run configuration with `:desktop:run -Pchapter=1`.
For source debugging, run:

```powershell
.\gradlew.bat :desktop:run -Pchapter=1 --debug-jvm
```

The game waits for a debugger on localhost port 5005. Attach an IntelliJ
Remote JVM Debug configuration to that port. Breakpoints can be set in
both the desktop launcher and the chapter sources.

`desktop/vm-options.json` preserves the Japanese default charset and the
execution settings used to check the recovered code.

