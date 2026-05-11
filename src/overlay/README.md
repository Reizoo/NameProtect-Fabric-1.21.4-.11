# Source overlays

Each subdirectory replaces `src/main/java` (and optionally adds resources)
when its name is passed via `-Psource_overlay=<name>` to Gradle.

Current main source targets Minecraft >= 1.19.1 (Yarn, fabric-api v2 client
commands, `Text.literal`, MessageSignatureData chat signature). Older eras
need ports per the notes below; overlays are stubs you can flesh out.

## Required ports

### legacy-1.16 (1.16.5)
- Java 8 target.
- `net.minecraft.text.LiteralText` instead of `Text.literal(...)`.
- `net.fabricmc.fabric.api.client.command.v1.ClientCommandManager` + register on init.
- `ChatHud.addMessage(Text)` overload signature for ChatHudMixin.
- `Team.modifyText(Text)` decoration target (not `decorateName`).
- fabric-api ~0.42, fabric-loader 0.15.x is fine.

### legacy-1.17 (1.17, 1.17.1)
- Java 16 target.
- Same API differences as 1.16 era (LiteralText, command v1, addMessage(Text)).

### legacy-1.18 (1.18, 1.18.1, 1.18.2)
- Java 17 target.
- Still `LiteralText`, command v1, single-arg `addMessage(Text)` on 1.18.
- `Team.decorateName(AbstractTeam, Text)` exists from 1.18 onward.

### mid-1.19 (1.19.0)
- Java 17.
- `ChatHud.addMessage(Text, MessageSignature, int, MessageIndicator)` (no
  `MessageSignatureData` until 1.19.1). Mixin descriptor must match.
- `Text.literal` available; fabric-api v2 commands available.
