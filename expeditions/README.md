# TFCR Expeditions

Part of TerraFirma Rebirth 2 for Minecraft 1.21.1. Both client and server need this mod, the corresponding TFCR Fixes build and the matching quest files. Build the root project first with JDK 21. See [the integration notes](../NOTES-1.8.13.md).

## Choose a world

- Standard worlds have no additional cold penalty. A world with a Yakutsk entry in the active TFC Real World projection awards a personal challenge when a survival player sets foot within 224 blocks of that waypoint. Starting there counts. No log, time gate or return trip is required.
- Select Ice Age on the Game tab before creating a new local world. To generate a fresh dedicated world with the same option, put `-Dtfcr.iceAge=true` in the server JVM arguments before the first start. Remove the argument afterwards. The saved rule is authoritative after initialisation. A running server restores it if a command changes it.
- Only Ice Age worlds load the winter quest chapter. The retired Yakutsk chapter is ignored on upgrades. Its six old hidden advancement IDs remain readable for existing player data. They have no display, trigger or reward in the new route. Existing logbooks in a standard world simply show the current coordinates.

## Ice Age field work

Use two paper, one jute fibre and charcoal to make the field log. Open the log to check the next objective. Sneak and use it for departure and return. Only a living survival player in the overworld can sign in. A teammate's completion does not complete your own log.

In Ice Age, overworld instantaneous temperatures are lowered by 16 °C from Y 63 upwards, and by 22 °C on every sixth calendar day. The adjustment decreases to zero at Y 0. The generator and annual averages are unchanged. One survival starter kit and a 15-minute grace effect help with the first fire. Stand near a lit hearth for eight seconds. The warmth reserve lowers the Cold Sweat freezing threshold by 10 °C for up to three minutes or six with two warm layers. Rain consumes the reserve twice as quickly, immersion six times as quickly.

Learn to shelter, dress for travel, sign out from a warm camp, then record a second site at least 512 blocks away in subzero or freezing conditions. Keep watch in its shelter for 45 consecutive seconds at night. Return to a warm camp within 64 blocks of home with at least one edible portion and sign in. The log shows what remains. A camp needs a solid roof, shelter on at least three sides and a nearby lit hearth with a clear line to the player. The scan skips unloaded areas.

The blue ice cellar floor works in both modes during normal FirmaLife room checks. Its maximum extra cooling is 8 °C. Use the item and block tags under [data](src/main/resources/data/tfcr_expeditions/tags) to review approved clothes, gauges, ignition tools and hearths.
