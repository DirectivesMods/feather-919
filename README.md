# feather-919

Minecraft 1.8.9 in [Feather](https://github.com/OrnitheMC/feather) names, as a project you can edit, build, and run.

To only read or search the code, use [feather-search](https://directivesmods.github.io/feather-search/).

## Start

You need Java 17 or newer to run Gradle. It downloads the other Java versions it needs.

```
./gradlew setup
./gradlew runClient
```

`setup` downloads the game, decompiles it into `src/main/java` and applies the patches. It overwrites matching files, so run `./gradlew genPatches` first to save any local edits you want to keep.

In IntelliJ IDEA, open this folder after `setup` has finished.

## What the patches do

They only fix code that the decompiler got slightly wrong. The game should behave exactly like the original with zero modifications.

The versions of Feather and the tools are fixed in `gradle.properties`, because the patches only fit the code those versions produce. To update one, run `genPatches`, change the version, then run `setup` and fix any patches that no longer apply.

## Credits

- [Feather](https://github.com/OrnitheMC/feather) by OrnitheMC
- [tiny-remapper](https://github.com/FabricMC/tiny-remapper) and [unpick](https://github.com/FabricMC/unpick) by FabricMC
- [Vineflower](https://github.com/Vineflower/vineflower)
- LWJGL 2 build by [Legacy Fabric](https://legacyfabric.net)
- Inspired by [MCP-919](https://github.com/Marcelektro/MCP-919)

Not affiliated with Mojang or Microsoft.
