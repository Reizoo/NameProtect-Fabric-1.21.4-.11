# NameProtect

Client-side Fabric mod that filters and rewrites player nicknames in chat,
the player list (Tab), nameplates above heads, and scoreboard team
decorations. Built for **Minecraft 1.16.5 through 1.21.11**.

Pure client-side. Server sees nothing — runs only on your client.

## Features

- **Nickname filtering** — replaces matching player names in chat, tab
  list, nameplates above heads, and team-colored displays.
- **Chat replacement** — applies rules to all incoming chat messages.
- **Custom rules** — define any number of `word → replacement` pairs.
- **Case-insensitive matching** — rule `noob` matches `NOOB`, `Noob`,
  `nOoB`.
- **Unicode support** — works with non-ASCII names (Cyrillic, etc.).
- **Live config** — rules persist in JSON, reload without restart.
- **Zero server impact** — pure client-side mixins, no packets sent.

## Commands

All commands run client-side under `/nameprotect`:

| Command | Action |
|---------|--------|
| `/nameprotect set <word> <replacement>` | Add or update a rule (`<replacement>` is greedy). |
| `/nameprotect remove <word>` | Delete a rule. |
| `/nameprotect list` | Show all active rules. |
| `/nameprotect reload` | Reload config from disk. |
| `/nameprotect clear` | Remove all rules. |

## Example

```
/nameprotect set Notch SteveTheLegend
/nameprotect set badword ***
```

After this, any occurrence of `Notch` in chat or above heads renders as
`SteveTheLegend`, and `badword` becomes `***`.

## Config

Rules stored at `.minecraft/config/nameprotect.json`:

```json
{
  "notch": "SteveTheLegend",
  "badword": "***"
}
```

Edit this file directly, then run `/nameprotect reload`.

## Supported versions

One jar per Minecraft version. All published as release assets.

| Era | Versions | Java | Notes |
|-----|----------|------|-------|
| Legacy | 1.16.5 | 8 | fabric-api v1 commands, `LiteralText`, `java.util.logging`. |
| Legacy | 1.17, 1.17.1 | 16 | fabric-api v1 commands, `LiteralText`. |
| Legacy | 1.18, 1.18.1, 1.18.2 | 17 | fabric-api v1 commands, `LiteralText`. |
| Transitional | 1.19 | 17 | Single-arg `ChatHud.addMessage(Text)` (no `MessageSignatureData` yet). |
| Modern | 1.19.1, 1.19.2, 1.19.3, 1.19.4 | 17 | fabric-api v2 commands, `Text.literal`. |
| Modern | 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4 | 17 | |
| Modern | 1.20.5, 1.20.6 | 21 | |
| Modern | 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8 | 21 | |
| Record-profile | 1.21.9, 1.21.10, 1.21.11 | 21 | `GameProfile` became a record; mixins use `profile.name()`. |

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft
   version.
2. Drop **Fabric API** for that MC version into `mods/`.
3. Drop the matching `nameprotect-mc<version>-1.0.0.jar` from the latest
   release into `mods/`.
4. Launch and use `/nameprotect` in-game.

## Building

The project ships a 30-version build matrix.

### One-off build

```powershell
$env:JAVA_HOME = "<path to JDK 21>"
# Set values from versions/<mc>.properties into gradle.properties, then:
gradle build
```

The resulting jar lands in `build/libs/nameprotect-mc<version>-1.0.0.jar`.

### Multi-version build

`build-all.ps1` iterates every file under `versions/`, writes the right
`gradle.properties`, picks a compatible Gradle distribution based on the
required `loom_version`, and copies each jar into `build/libs/multi/`.

```powershell
$env:JAVA_HOME = "<path to JDK 21>"
.\build-all.ps1                       # build all 30 versions
.\build-all.ps1 -Only 1.21.4          # one version
.\build-all.ps1 -Only @('1.20.1','1.21.4')
.\build-all.ps1 -Clean                # gradlew clean before each
```

Logs land next to the jars (`build/libs/multi/build-<version>.log`).

#### Required toolchain

- JDK 21 on `JAVA_HOME` (compiles down to Java 8/16/17 via `--release`).
- Gradle 8.14 for default Loom 1.10 builds.
- Gradle 9.4 for Loom 1.14+ (used by 1.21.9, 1.21.10, 1.21.11).

The script looks for them under
`C:\Users\<you>\Desktop\gradle-dist\gradle-<ver>\bin\gradle.bat`. Edit
`build-all.ps1` if your install path differs.

## Layout

```
src/main/        Main source — targets MC >= 1.19.1 with Yarn names.
src/overlay/
  legacy-pre119/ Overlay for 1.16-1.18 (LiteralText, command-v1, j.u.l).
  mid-1.19/      Overlay patching ChatHudMixin for 1.19.0 only.
  newprofile/    Overlay for 1.21.9+ GameProfile record accessors.
versions/        One <mc>.properties per Minecraft version.
build-all.ps1    Multi-version build driver.
```

Each entry under `versions/` specifies:

```
minecraft_version=...
yarn_mappings=...
loader_version=...
fabric_version=...
java_target=8|16|17|21
mixin_compat=8|16|17|21
loom_version=...           # optional, defaults to 1.10-SNAPSHOT
source_overlay=...         # optional, picks an overlay from src/overlay/
```

`build.gradle` reads those properties and `settings.gradle` resolves the
Fabric Loom plugin version dynamically through a plugin-management
resolution strategy.

### Overlay merge model

When `source_overlay=X` is set, the build creates
`build/merged-sources/X/` by:

1. Copying `src/main/java` and `src/main/resources` first.
2. Copying `src/overlay/X/java` and `src/overlay/X/resources` on top with
   `DuplicatesStrategy.INCLUDE` — same relative paths overwrite the main
   tree.

The result is used as the only source root for `sourceSets.main`.

## Notes

- Client-side only — does not work on the server side, does not need to
  be installed on the server.
- No mixin conflicts known with major mods.
- Rules apply to display only — chat history files store original text.

## License

MIT — see `LICENSE`.
