# 1.8.10 · Room persistence and client checks

Install one matching build on both sides of the 1.1.0 candidate. Use the same dependencies as [1.8.8](NOTES-1.8.8.md) and keep the updated greenhouse receiver tag from the pack. The tested FirmaLife HardCore build is 0.3.4-beta for TFC 4.2.16. Back up the world before an update.

## Rooms

On NeoForge 21.1.268 the level-save callback used by HardCore runs after the dimension data write. After the first normal save of five new rooms, the test world recorded an empty list. Reopening it lost all five indoor readings.

The mixins call HardCore’s own snapshot handler before the dimension write when the level has a tracker. They suppress the duplicate callback only on a level prepared for the same save. Loading uses the stored thermal resistance and roof ratio when a wall chunk is not loaded. It avoids requesting distant chunks just to measure walls. No new data file or tag format is introduced.

For a regression test, build five separate glass-roofed rooms. Put a wooden beehive in one, a hive and planter in another, then a skep, a Tavern grapevine and a Firmalife red grape plant in the last three. Advance the calendar by 15 days. Open and repair the second roof. After a regular quit, compare the saved room count with the number restored on next load. Then open that roof and remove the fifth room’s only plant. Save, reopen and compare again.

The three consecutive saves held 5, 3 and 3 rooms. The two reloads restored 5 and 3. At the end the second and fifth locations used outdoor conditions. The other three still had indoor readings. Rooms missing from an older save may require a block change to trigger detection.

## Changes inherited from 1.8.9

- The map supplies a region for ambiguous city names and accepts searches without accent marks. Permission checks, candidate references and landing selection remain server-side.
- On Windows while playing in the active window, skip the optional end-of-frame thread yield. Keep vanilla behaviour for menus, overlays, unfocused windows and other platforms. FPS limits and vertical sync remain active. To restore the previous yield behaviour, add the JVM option `-Dtfcr.keepFrameYield=true`.
- On the test PC, 90 seconds of flight through new terrain with Reimagined and Voxy at 128 chunks gave 17.56 and 18.12 FPS for the slowest one percent, compared with 12.02 before the change. Stalls longer than 50 ms still occurred. These measurements do not establish performance on other systems.
