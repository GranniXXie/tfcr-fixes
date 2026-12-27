# TFCR Expeditions

Part of TerraFirma Rebirth 2 for Minecraft 1.21.1. Both client and server need this mod, the corresponding TFCR Fixes build and the matching quest files. Build the root project first with JDK 21. See [the integration notes](../NOTES-1.8.13.md).

## Choose a world

- Standard worlds have no additional cold penalty. A world with a Yakutsk entry in the active TFC Real World projection awards a personal challenge when a survival player sets foot within 224 blocks of that waypoint. Starting there counts. No log, time gate or return trip is required.
- Select Deep freeze on the Game tab before creating a new local world. To generate a fresh dedicated world with the same option, put `-Dtfcr.iceAge=true` in the server JVM arguments before the first start. Remove the argument afterwards. The saved rule is authoritative after initialisation. A running server restores it if a command changes it.
- A new cold world loads the evacuation chapter. Older cold worlds retain the winter chapter. The retired Yakutsk chapter is ignored on upgrades. Its six old hidden advancement IDs remain readable for existing player data. They have no display, trigger or reward in the new route. Existing logbooks in a standard world simply show the current coordinates.

## The last two summers

New worlds with the cold option enabled use one shared clock. The first 360 elapsed TerraFirmaCraft calendar days are the evacuation window. The pack uses 15-day months and 24 real minutes per day at 20 TPS, so this is two years or 144 hours without sleep. Changing month length does not change the deadline. Time spent asleep counts. Disconnected players do not get a private extension. Leave TFC's stop-when-empty option on if the world should pause between sessions.

Temperature falls continuously. At sea level the additional loss after 90, 180, 288, 324 and 360 days is 3.5, 12, 28.8, 65 and 160 °C. World creation, geological climate and the Moon do not use that penalty. From day 324 unprotected sky overhead costs health. When the full 360 days elapse, surface exposure kills within about 10 seconds. A shelter buys at most about 50 seconds. Insulation and potion resistance cannot make the planet habitable again. Meals freeze, and field crops, greenhouse planters and garden cloches on Earth stop growing. The save, containers and food items stay in place.

The evacuation check is individual, even for a quest team. Land alive in Survival in the Moon dimension before the cutoff and step out of the vehicle. A flyby, another player's discovery and a late landing do not qualify. Arriving on time sets a personal respawn point. Earth remains lethal on a return trip. Hiding elsewhere without ever landing does not buy more time.

Open the field log with four fresh portions, a space helmet and a charged backtank or fuelled jetpack to see the air check. Carry a crank and a spare tank. The field log records a heated shelter, steel, a flight, a landing and the first harvest. On Earth a player's first steel ingot brings one potato seed and one upgrade template. These preparation goals do not block a passenger's right to land.

On the Moon, put one full block of lunar regolith over magma. Build a roof and three walls and light the planting spot to block light 8 or more. Stand there, hold the log in the main hand and a potato seed in the other, crouch and use the log in the air. Return after six calendar hours. This time use a ceramic jug in the off hand with room for 100 mB of water. A harvest gives four fresh potatoes and 100 mB, then another crop starts. Moving the plot takes another seed and forfeits the old crop. A plot belongs to one player. Sowing updates the respawn point.

Previously created cold worlds keep their original expedition, chapter and weather. The presence of the per-world `data/tfcr_last_summer.dat` distinguishes the two campaigns. Back it up with the rest of the save.

## Legacy Ice Age field work

Use two paper, one jute fibre and charcoal to make the field log. Open the log to check the next objective. Sneak and use it for departure and return. Only a living survival player in the overworld can sign in. A teammate's completion does not complete your own log.

In Ice Age, overworld instantaneous temperatures are lowered by 16 °C from Y 63 upwards, and by 22 °C on every sixth calendar day. The adjustment decreases to zero at Y 0. The generator and annual averages are unchanged. One survival starter kit and a 15-minute grace effect help with the first fire. Stand near a lit hearth for eight seconds. The warmth reserve lowers the Cold Sweat freezing threshold by 10 °C for up to three minutes or six with two warm layers. Rain consumes the reserve twice as quickly, immersion six times as quickly.

Learn to shelter, dress for travel, sign out from a warm camp, then record a second site at least 512 blocks away in subzero or freezing conditions. Keep watch in its shelter for 45 consecutive seconds at night. Return to a warm camp within 64 blocks of home with at least one edible portion and sign in. The log shows what remains. A camp needs a solid roof, shelter on at least three sides and a nearby lit hearth with a clear line to the player. The scan skips unloaded areas.

The blue ice cellar floor works in both modes during normal FirmaLife room checks. Its maximum extra cooling is 8 °C. Use the item and block tags under [data](src/main/resources/data/tfcr_expeditions/tags) to review approved clothes, gauges, ignition tools and hearths.
