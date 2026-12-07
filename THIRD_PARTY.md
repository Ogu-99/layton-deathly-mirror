# Sources and third-party components

## Recovered game

Professor Layton and the Mansion of the Deathly Mirror is a LEVEL-5 game.
The chapter metadata names LEVEL-5 as the content provider. The recovered
source preserves the original Japanese strings and resource identifiers.
Recovered descriptive names are inferred names, not original symbols.

No blanket license is assigned to the recovered game code or assets by
this project. Dependency licenses apply to their respective components.
Original binary game resources and saves are not included in Git.

## openDoJa 0.2.5

The desktop host and phone API implementation come from
[openDoJa](https://github.com/GrenderG/openDoJa/tree/v0.2.5).
The unmodified runtime is downloaded from the
[v0.2.5 release](https://github.com/GrenderG/openDoJa/releases/tag/v0.2.5).
Its license is GPL-3.0. Consult the upstream source for its license and
the notices for dependencies included in its release JAR.

Download URL:
<https://github.com/GrenderG/openDoJa/releases/download/v0.2.5/opendoja-release.jar>

SHA-256:

```text
62a358576670fe5e63ff24cbfde1786accd2a4494ba2767e1ab97bbd57b12eb2
```

The downloaded file is stored as `lib/opendoja-0.2.5.jar` and ignored by
Git. A local copy with a different checksum is rejected.

## Gradle Wrapper 9.2.1

The unmodified `gradlew`, `gradlew.bat` and `gradle-wrapper.jar` files come
from the [Gradle v9.2.1 source](https://github.com/gradle/gradle/tree/v9.2.1).
Gradle's Apache-2.0 license is retained in
[licenses/gradle-LICENSE.txt](licenses/gradle-LICENSE.txt).
The scripts retain their upstream copyright and license headers.
The distribution's [NOTICE](licenses/gradle-NOTICE.txt) is also retained.

Wrapper JAR SHA-256:

```text
423cb469ccc0ecc31f0e4e1c309976198ccb734cdcbb7029d4bda0f18f57e8d9
```

The wrapper properties pin and verify the Gradle binary distribution.
Published checksums are available from the
[Gradle release checksums](https://gradle.org/release-checksums/).
The downloaded distribution retains its own licenses and notices.
