# Contributing

Thanks for taking an interest in PvP Practice Bot. Bug reports, focused improvements, and clear feature suggestions are welcome.

## Before changing code

1. Check the existing issues to see whether the problem or idea is already tracked.
2. For a large change, open an issue first so the scope can be discussed.
3. Keep changes focused. Avoid unrelated refactors in a bug-fix pull request.

## Development setup

- Minecraft Java Edition 1.21.11
- Fabric Loader 0.18.1 or newer
- Fabric API for Minecraft 1.21.11
- JDK 25 for the current Gradle build workflow

The Gradle project is in `pvpbot/`.

Build it with:

```bash
cd pvpbot
./gradlew build
```

On Windows:

```bat
cd pvpbot
gradlew.bat build
```

The project compiles for Java 21. The CI workflow uses JDK 25 to run the build.

## Code and testing expectations

- Preserve compatibility with Minecraft 1.21.11 unless a version upgrade is part of the change.
- Keep gameplay settings adjustable through the existing practice menu where appropriate.
- Avoid adding dependencies unless they are needed and justified.
- Do not commit generated build output, local Gradle caches, IDE files, or compiled JARs.
- Test gameplay changes in a Fabric singleplayer world. For server-related changes, test on a Fabric server as well.
- Include the steps to reproduce a bug and the expected versus actual behaviour in bug reports.

## Pull requests

A useful pull request should include:

- A concise explanation of the change and why it is needed.
- The related issue number, if one exists.
- A summary of tests performed and their results.
- Screenshots or a short recording for visible menu or gameplay changes, when practical.

Please keep pull requests respectful and focused. A pull request may be revised or declined if it introduces unrelated changes or breaks supported compatibility.
