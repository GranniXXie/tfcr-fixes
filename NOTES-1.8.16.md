# 1.8.16 · Sable 2.0.7 holding regions

Use Minecraft 1.21.1, NeoForge 21.1.268, JDK 21 and matching TFCR Fixes builds on both sides. Follow [the 1.8.15 build and upgrade notes](NOTES-1.8.15.md). Keep the complete save and the previous set of mods and configs together for recovery.

## What changes

Sable 2.0.7 calls `getRegionFile` to read a holding chunk even if the region has never had a vehicle. Opening a missing region creates a file. A later flush can pad the empty file and wait for the disk. A trip into new terrain can therefore add work to the next save.

A read may return Sable's empty result early if the region is absent from the store's live cache and one of the following holds.

- The path is provably absent.
- The path is a regular file containing exactly 4,096 zero bytes. In this version the header consists of 32 × 32 sector spans of four bytes each. A zero start sector has no payload. The check reads at most one byte beyond the expected header and declines partial, larger and nonzero files.

Links and inconclusive reads go to Sable. No file is deleted by the optimization. All opens for writing, removals, durable flushes, cache pruning and closing retain their original implementation.

The negative lookup set belongs to one store. At most 128 region keys are remembered. Opening that region by any other route, including the write and removal routes, invalidates its key. Flush, prune and close clear the set. An access on a different thread opts that store out for the rest of its lifetime. This guards serial handoffs. Sable's concurrency contract still applies. Do not edit open world files from another process. Only 2.0.7 activates the optimization at runtime. Recheck the Mixin targets and storage behavior before updating Sable.

To compare the original path, add `-Dtfcr.stockSableStorage=true` to that JVM's launch arguments and restart. Remove this argument to re-enable the optimization. This diagnostic switch has no effect on the independent lighting fix or the task-book texture limit.

## Checks in the pack

- Offline Gradle build and PackMath including empty, malformed-length, and nonzero headers. Test worlds also exercised read misses followed by writes, removal and rewrite, two neighboring chunks, negative coordinates, cache eviction, reopening a formerly empty file and the serial thread fallback.
- On the same 5 GiB test machine the final comparison ran enabled, disabled, disabled, enabled. During one full automatic save per run the recorded totals were 603, 1,025, 901 and 360 ms respectively. Enabled runs kept all 22 existing empty files intact and created no new empty files in the test area. Disabled runs had 32 empty files. This is a four-save comparison on one route, with no vehicles in those regions. Busy real vehicle regions still require saving. Separate synthetic store checks ran before the measured automatic save.

- Started a new single-player flat test world, reopened it, upgraded an older lab save, downgraded a copy to 1.8.15 and upgraded it again. Checked the same vehicle identity, position, motor, propeller, planks, chest and seven redstone. Existing empty regions were preserved.
- Offline dedicated server with simulated players on opposite sides of a split assembly. Removed the center shaft, checked unloading beyond tracking range, restarted with two parts, reassembled and returned all 48 remaining blocks to their original world cells. Checked both chests. Also placed a blueprint across three chunks and reopened the save.
- Normal and Ice Age quest checks after restart. A supplied-item and advancement fixture checked submission and persistence. It does not stand in for a full survival playthrough.

These laboratory worlds do not include the public server archive. Use an offline copy for a production upgrade and rollback rehearsal.
