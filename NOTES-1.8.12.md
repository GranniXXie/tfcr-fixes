# 1.8.12 · Narrow TFC Registry API material discovery

Use the dependencies in [1.8.11](NOTES-1.8.11.md). These tests used Java 21 and NeoForge 21.1.268.

[TFC Registry API 1.2](https://www.curseforge.com/minecraft/mc-mods/tfc-registry-api/files/7324760) visits class files in each mod seven times, once per registry interface. It loads each candidate before testing Class.isEnum. A dedicated server can attempt to resolve client-only classes as a result.

The mixin limits the list of candidates to Java enums found in both the NeoForge class index and the corresponding archive. A Java enum directly extends java.lang.Enum even when a mixin adds a registry interface. The API retains its exclusions, class checks, ownership, enum constants and registration. The patch leaves error reporting unchanged. A different API version or missing index falls back to the original walk. To use that walk for diagnostics, start Java with -Dtfcr.fullRegistryScan=true.

## Local comparison

- A temporary observer recorded the seven helper maps at ServerStartedEvent in separate copies of the same world. It recorded the enum class, owning mod and names of constants in order. Sorted rows were byte-identical. Both runs had 11 enum classes and 193 constants, comprising 30 metals, 32 ores, 21 rocks, 7 sands, 14 soils, 8 soil variants and 81 woods.
- With JFR enabled on both starts, the first log line to Done interval was 78.7 s on 1.8.11 and 51.2 s on 1.8.12. RuntimeDistCleaner reported 6509 and 47 attempts respectively. The mod-loading worker accounted for 6470 and 8. Each build ran once on the same Windows host, with uncontrolled disk caching and scheduling.
- An integrated world exported matching sets of 13,858 items, 10,990 blocks, 389 fluids, 18,091 recipe IDs and 1,648 item tags including their members. This check does not cover every recipe output.
- The observer was used only in the local test directory. The offline Gradle build passed. The project has no Gradle unit tests.
