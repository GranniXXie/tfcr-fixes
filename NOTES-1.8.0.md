# TFCR Fixes 1.8.0

Use the same build on both sides of TFCR 1.1.0. Replace the older fix jar. The additional compile-only input is TFC-Real-World-NeoForge-1.21.1-4.2.3.jar in libs/. No third-party code is bundled. Build with JDK 21 and Gradle as in the project README. The runtime checked here is NeoForge 21.1.268 and TFC 4.2.16.

## First arrival

The server offers the map to a new Overworld player when TFC Real World has a map profile with cities. The destinations use the active profile and its projection. The client submits a waypoint reference or an empty choice. The server owns the invitation and resolves the destination. There are no operator commands or global spawn edits. The accepted land position becomes the personal respawn point until a later change, such as a bed.

Players with an existing player file, play time, prior logout or the persisted first-arrival flag get no offer. The invitation ends on a decision, leaving the world, loss of eligibility or ten minutes of server simulation. A paused single-player game pauses this clock. Closing the map uses an explicit stay button. Rejoining, dying or replaying a request cannot create another invitation. A search can use at most two simultaneous chunk requests across all players, with 17 candidate chunks per player and a two-minute simulation deadline. If no clear surface is found, the original location is retained. Coordinates are geographic references. No buildings are generated.

## Travel and movement

With FirmaCiv Port installed, the item hooks block manual placement and switch retired boats to drop-only dispenser behavior. The pack removes their recipes, hides entries and supplies the FirmaCiv configuration. Existing entities and inventories are not deleted.

The cane adjustment wraps the TFC slowdown factor for tagged blocks before making the per-entity choice. An untagged obstacle can still slow a player. Optional item tag entries let the pack run without the cane items.

## Regression checks

An integrated non-operator test selected London and another selected Shanghai. A repeated request did not move the player. Re-entry at London did not reopen the map. The client used the profile's list of 401 names. Measured horizontal motion through a snow layer was 0.60, 0.95 and 1.00 with no cane, a wooden cane and a refined cane. Corresponding values in bluegrass were 0.92, 0.99 and 1.00. These checks were performed in offline copies of the test world.
