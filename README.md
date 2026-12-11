# Cobblemon Minimons (Unofficial Fabric 26.3 Port)

An **unofficial port** of [Cobblemon Minimons](https://modrinth.com/mod/cobblemon-minimons) to **Minecraft: Java Edition 26.3** on **Fabric**.

The original mod supports Minecraft 1.21.1 - 1.21.11 (Fabric). This port makes it work on 26.3 with Cobblemon 1.8.x for 26.3.

Capture and display mini 3D Pokémon models as decorations.

## Requirements

- Minecraft: Java Edition 26.3
- Fabric Loader 0.19.5 or newer
- [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3
- [Cobblemon](https://modrinth.com/mod/cobblemon) 1.8 or newer for 26.3
- Java 25

## Building

`build.sh` compiles with `javac`.

1. Install JDK 25 (`javac` and `jar` on PATH, or set `JAVA_HOME`) and `unzip`. On Windows use Git Bash.
2. Create a `libs/` folder and put these jars in it (subfolders are fine):
   - the Minecraft 26.3 client jar (`26.3.jar`)
   - Minecraft's libraries (authlib, brigadier, datafixerupper, gson, guava, joml, fastutil, slf4j, and so on). The Modrinth App keeps all of these in `meta/libraries`.
   - Fabric Loader 0.20.1 and its dependencies (asm, sponge-mixin)
   - `fabric-api-*.jar` (its bundled modules are unpacked automatically)
   - `Cobblemon-fabric-1.8.4+26.3.jar`
   - the Kotlin stdlib that Fabric Language Kotlin bundles
   - `org.jetbrains:annotations` (for `@Nullable`)
3. Run:

   ```bash
   ./build.sh
   ```

The jar is written to `build/`. Copy it into your `mods` folder.

To read jars from elsewhere instead of `./libs`, set `LIBS`, for example `LIBS="/path/a /path/b" ./build.sh`.

## Credits and rights

All rights to Cobblemon Minimons belong to its original author, **Raguto** (the mod's metadata also credits **Yemagh**).

This port is not affiliated with or endorsed by the original authors. It only adapts the mod to a newer Minecraft version. If the original authors want it changed or taken down, please open an issue.

Cobblemon is a separate project by the Cobblemon team. This repository does not include or redistribute it.

## Original mod

https://modrinth.com/mod/cobblemon-minimons
