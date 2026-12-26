# 1.8.15 · TFCR2 1.1.0

## Updating an installation

Minecraft 1.21.1, NeoForge 21.1.268, JDK 21. Use matching builds of TFCR Fixes on the client and the dedicated server. Keep the corresponding pack scripts, data, quests, configuration and language files together. Back up the complete world including the player and team data before upgrading. Restore the backup and matching set of mods together to roll back.

The [previous build instructions](NOTES-1.8.13.md) apply. Include the pack's sable-photomancy-1.0.1.jar and Patchouli-1.21.1-93-NEOFORGE.jar alongside the other compile-only inputs in [build.gradle](build.gradle). They supply the schematic cost API and the client guide screen. No third-party jar goes into the output. The build artifacts target NeoForge 21.1.152 for compilation. Run the game checks on 21.1.268.

## Single-player stalls and repeat visits

- 1.8.14 restricted Sable Dynamic Lights virtual emission reads to the owner thread. The integrated server still processes ordinary block light. Check a moving light, leave the area and return. Watch the server tick and light task completion in addition to FPS.
- After the first city choice, retain the destination while the player moves. JourneyMap TFC Integration now samples ready chunks during warm-up. The addon's normal chunk-load path can supply the rest. Avoid a forced chunk wait from a weather sample as well.
- Release completed map sessions, old overlay references and the local cold-stress player listener on exit. Check four joins including a different world. Personal maps and team sharing keep their own formats and files.
- Avoid the background LOD climate grid when Voxy rendering is disabled. Leave on-demand requests alone. When enabled again, request a refresh after replies or after the timeout. If the expected integration is unavailable the original scan runs.
- Reuse one row of map pixels while reading supported FTB region images. Share a checked tool list during one EMI cutting-board recipe registration. Open the map and the cutting recipes after reload to check both.
- Release older standalone quest PNGs at the end of a client tick. The picture budget is 32 units with three units charged for a large workshop shot. Reopening a page reloads its art through the texture manager. Shared atlases, missing textures and dynamic textures are outside this rule.

## Food and tools

- Pause a covered solar dryer in rain and resume it when dry. The remaining time survives block reload. The open drying mat keeps its existing rain reset. Check the Jade timer against a fresh apple.
- Reject reinsertion of finished meat on an occupied smoking string, restart the clock when ingredients change, and count only new yarn at crossings. Track a firepit's current fuel across reloads and catch-up. An unmarked fuel already burning in an older save cannot be reconstructed.
- Keep ordinary food previews fresh in EMI. Preserve rotten flesh and explicitly spoiled bread for blue mold. This affects icon and tooltip copies only.
- On a Firmalife string, wait at zero for the server's next smoke check. Forget the old recipe when the synced stack changes. The hint names a missing or cold firepit. The server keeps its 40-tick check and the pack's six-block range. Test a seventh string, take the finished food and load a fresh batch.
- Preserve TFC's production timestamps and manual oldest-first merging. Automatic food stacking no longer grants a second freshness window. Review inventories that contain multiple production dates after an upgrade.
- Recheck ingredients around soup and wok operations so spoiled batches can be removed without collecting a fresh meal. Verify one fresh batch and one spoiled batch, including an ingredient that spoils in the pot.
- The fishing journal displays the pack's actual rod pattern. The preview does not add a second crafting recipe.

## Industry and moving builds

- Crucibles keep accelerated pours and settle partial transfers to and from molds and small vessels. A molten input that cannot complete a fast step can transfer one unit through TFC's exact-transfer check. Debit partially accepted output once. No existing item data is rewritten.
- A Create boiler can accept the pack's river water. Keep other fluids subject to the existing rules. Resolve in-progress precision mechanisms carrying the former recipe ID when continuing the assembly or showing its tooltip.
- The board quotation covers the placed panels and their captured material stacks. Test the material list, projection and a restart with a multi-face deck. For a legacy design, check its quoted materials before beginning a large print.
- Keep shaft shape and glue information aligned when separating kinetic structures. Compare both sections, carried cargo and motion before and after unloading and revisiting the boundary.

Recheck mixin targets and the cost API on dependency updates. These changes target the pack versions. Experimental river terrain and test harnesses are excluded from this module.

## Optional scene playback

The client attaches a button to supported TFC guide entries when Patchouli, Ponder and Ponderer Lib are present and the target item has scenes. Opening the button compiles that item on demand, filters to the matching tutorial, and returns to the same book page on close. A broken or unrelated scene cannot route the button to another tutorial. Resource playback uses the Ponderer Lib feature declaration in META-INF. The editor and the scene pack are separate and remain outside this repository. Vanilla controls, multiplayer permissions and the dedicated server are unaffected. Test without the library, with a blank resource set, with the item tooltip and with a chapter containing several clips.

## Allocation checks

Benchmark one change at a time with these diagnostic JVM switches. Apply the same mod versions, save copy and travel path for both runs. Memory assigned during a run can far exceed the live heap.

| Diagnostic switch | Original method restored |
| --- | --- |
| `-Dtfcr.stockLightQuery=true` | Per-block dynamic-light reflection. The dedicated crash fix for cross-thread virtual light reads remains active. |
| `-Dtfcr.stockRockSamples=true` | TFC rock-layer sampling without the 256-slot table held by each settings object. |
| `-Dtfcr.stockRecipeMiss=true` | TFC recipe candidate iteration including empty results. |
| `-Dtfcr.stockSeparatorSupport=true` | Full face-support recalculation on subsequent block cache rebuilds for the three Rocketnautics separator blocks. |

After updating dependencies verify the target versions, especially TFC 4.2.16 and Rocketnautics 26.12.310. Recheck support for all six faces and support types before and after a tag change. Move with a torch, change hands, and remove the light source. Verify that a recipe reload and an island revisit still produce the same results.
