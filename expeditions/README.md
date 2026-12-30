# TFCR Expeditions 1.1.8

Target Minecraft 1.21.1, NeoForge 21.1.268 and TerraFirmaCraft 4.2.17. Install matching versions of Expeditions and TFCR Fixes on both sides. TFCR Timepage adds the client calendar button. The W candidate needs a fresh world.

## World settings

A new world starts in story mode unless you turn it off during setup. For a new dedicated world, `-Dtfcr.iceAge=false` selects ordinary seasons on first start. The saved world rule takes precedence on restart.

Chapter 0 has three controls. Anyone can check the setting with `/tfcrstory status`. Only the singleplayer owner or a server operator with permission level 2 can run `/tfcrstory off` or `/tfcrstory on`. Turning the mode off pauses its clock and removes the extra cooling. The TFC calendar keeps running. Enabling story mode resumes the elapsed time, including after a restart.

In story mode open the calendar in your inventory and select **Days left**. All players share a 360-day deadline. Sleeping advances it. In a regular world, reaching Yakutsk in survival still awards a personal advancement.

## Frost and wildlife

Install TFCR Fixes 1.8.20 alongside this build. The existing survival clock drives cold exposure, root crops, surface ice and client vegetation colors. Turning off story mode stops further cooling without resetting the world calendar. Seasonal ice uses separate blocks so the thaw does not remove player-placed ice.

## What the patch tracks

The two stand-alone quest chapters and the field log have been retired. Neither the calendar nor the survival rules depend on quest visibility. The game records survival milestones per player. A flyby, a seated passenger or a teammate's landing does not count as touching down on foot.

For a lunar plot place a full block of lunar regolith on a magma block. Stand on the regolith under a roof with at least three surrounding walls and block light of 8 or more at your feet. Crouch and use an empty main hand on the block beneath you with potato seeds in the off hand. After six hours of story time, repeat with one empty fired ceramic jug. A harvest yields four potatoes and 100 mB of water and starts the next crop. Moving the plot costs a seed and replaces the old planting.

See the [offline build and license notes](../pack-modules/README.md) and [archived rules](https://github.com/GranniXXie/tfcr-fixes/tree/8ca395fb4764bcebb5ec0ab059bb99856ca033a5/expeditions).
