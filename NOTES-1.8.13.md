# 1.8.13 · Travel, equipment and storage

This branch targets the TFCR2 1.1.0 instance on Minecraft 1.21.1 and NeoForge 21.1.268. Keep the same common code on both sides. Back up the world, team files and configs before replacing the old jar.

## Build

Use JDK 21 and the compile-only jars named in [build.gradle](build.gradle) in a local libs directory. The offline development artifacts target NeoForge 21.1.152. Tests run against 21.1.268. Cosmonautics stays off the compiler classpath. Its client integrations use string targets. Build the root project before Expeditions.

    gradle build
    gradle -p field-notes build
    gradle -p expeditions build

The two subdirectories are independent mod builds. Copy one matching jar from each build/libs directory, with the matching pack scripts, tags and quests. The pack data includes the travel lunch recipe and ingredient rules. Verify all files against the tested revision. No world, diagnostic mod, third-party jar or personal launcher settings are included here.

## Runtime boundaries

- The map projection belongs to TFC Eratosthenes. Landing checks wait for terrain, test the group before dismounting and use translated action-bar feedback. Nether portals check the projected destination. Keep the superseded rectangular boundary mod and legacy wrap scripts out of this build.
- Carried maps skip unloaded chunks. Pearl travel checks the traversed path. Collision lookups ignore retired plots. Measure long ticks separately on busy worlds.
- Untamed Wilds remains required by Field Butchery. Its TFC fallback is limited to four warm-climate animals and checks freshwater by the hippo site. Keep the companion spawn pools in sync.
- The travel lunch holds up to four single, fresh portions. Only the first eligible box in slots 0 through 35 may resume food dates after a dedicated-server absence. Checkpoints belong to the saved player. Neither a dropped item nor a container carries the pause. No inventory-wide decay override is installed.
- Storage checks reject oversized incoming items before insertion. They leave existing contents and extraction paths available. The budget estimates object size, depth and node count. It does not change network limits or guarantee that unrelated third-party storage is bounded.
- The cooking pot returns the pan captured by the baked pie. Diesel integration uses finite data-map burn times for portable engines and retains the original path for unrecognised fuels.
- A driver holding the reins on a harness rig gains a steering pose. The anonymous-screen guard is limited to Ambience Mini. First-run distance and quality settings touch only fresh profiles with a Java heap of at most 5 GiB. Players can change them in Options.
- The Voxy cache adjustment only affects spare arrays and inactive sections on heaps of at most 6 GiB. Use the JVM switch `-Dtfcr.stockVoxyCache=true` for a controlled comparison. Visible stars still request their plasma texture when needed.

## Cooking and workshops

- Count whole portions and the returned containers on the stove, stock pot and barrel routes. A filled jar now remembers the type of lid that went in. Existing unlidded jars stay removable. Check mixed loads after a restart. A partially filled oven can return an uncooked item with the peel. Meals with an existing bowl return keep their own rule.
- Open pipe outlets no longer replace a waterlogged host with stone when fluid reactions fire. Test the simulated and executed paths with a chest containing items. Leave open water and internal pipe reactions unchanged.
- Keep the CreateQoL fuel data pack inactive when CreateQoL is absent. The aircraft tank lookup handles the pack's portable liquid fuels. Railguns accept the actual wrought-iron rods from the press.
- Altitude sensors retain their stored redstone values and the existing packet layout. Screen zoom changes the editing range. Presets reach Y 320, 2,000 and 20,000. Check both increasing and decreasing signals and a clipboard round trip.
- Only two repeating INFO messages from the alloy extension are filtered. Preserve warnings, errors and unrelated messages.

## World lifetime

- Keep active Rhino contexts per factory and thread. Release old worker references on script manager turnover. Terrain sampling follows the lifetime of the owning area. World teardown releases cached registry encodings, transient trades and the matching Cold Sweat player. Avoid clearing the wire cache in a way that prevents the next single-player entry.
- The TFC climate cache now samples exact coordinates and keeps monthly factors distinct. Recheck the winter and default world modes whenever the temperature calculation changes.
- JourneyMap Shared Maps 1.8-neoforge indexes team folders at startup. Read an existing team before any snapshot, query or write. Unvisited team files stay untouched. Keep the global bucket, team membership, live updates and the migration command under the original implementation. A busy team can still occupy significant memory.

## Client integration

- Copycats reads light from the actual wrapped view when a Sodium slice has no light engine. Retest Firmalife greenhouse panels on slopes, including a previously failing save.
- Keep the ore overlay dormant while the client changes dimensions. Update the cookery animation for the installed recipe constructor. Keep toast overlays clear of the arrival screen and journal.
- Separate Roxy colour variants from VoxyCompact snow and seasonal IDs. Refresh on TFC calendar jumps and relevant climate transitions. Only the distant renderer sees the replacement models. Keep the same Roxy, Ecliptic Seasons, Compact and ESTFC versions as the tested instance.

## Comparing a change

Use one JVM argument per comparison. Keep a disposable copy of the world and the same route. Remove the argument after testing.

| JVM argument | Comparison |
| --- | --- |
| `-Dtfcr.stockScriptContexts=true` | Rhino worker context lifetime |
| `-Dtfcr.stockTerrainContexts=true` | World generation thread caches |
| `-Dtfcr.stockWorldCaches=true` | World cache release |
| `-Dtfcr.eagerSharedMaps=true` | Read every team at startup |
| `-Dtfcr.disableSeasonalRefresh=true` | Upstream calendar refresh schedule |

The build checks include the altitude mapping and exact climate cache. They do not run Minecraft. For the package-level test results, use the pack's 2026-12-26 field guide, server checks and client measurements. Do not apply these mixins to unrelated mod combinations.
