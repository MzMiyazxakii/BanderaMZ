# BanderaMZ

A Minecraft 1.20.1 mod for Minecraft Forge.

## Requirements
- Java 17 (JDK)
- Gradle 8.1.1 (the included Gradle Wrapper downloads it automatically)

## Build

```bash
./gradlew build
```

On Windows:

```bat
gradlew.bat build
```

The built mod jar is placed in `build/libs/`.

## Development
Import this repository as a Gradle project in IntelliJ IDEA. Use the `runClient` Gradle task to launch a development client.

Mod id: `banderamz`

## Personal protection commands

The mod registers these owner-only commands (owner nickname: `MiYaZakii__`):

- `/bmz pvp off` — disable player-versus-player damage (default).
- `/bmz pvp on` — enable player-versus-player damage.
- `/bmz lockdown on` — block the configured administrative/cheat command list for everyone except the owner (default).
- `/bmz lockdown off` — disable that command restriction.
- `/bmz status` — show current protection settings.

Protection settings currently reset to their secure defaults when the game/server restarts. Enforcement runs on the logical server; every player who should receive these protections must join a server running this mod.
