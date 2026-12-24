# 1.8.1 to 1.8.3

Use the [1.8.0 setup](NOTES-1.8.0.md). For compilation, supply the matching client jar `iris-neoforge-1.8.14-beta.1+mc1.21.1.jar` in `libs/`. The dedicated server has no Iris dependency.

- 1.8.1 checks walkable ground beyond the landing block and avoids landing in roots. The player faces a clear exit.
- 1.8.2 records TFC steel plating on individual formed IE parts and uses that record on disassembly and in loot. Mixed steel builds survive reloading. Machines assembled with older versions have no per-slot history.
- 1.8.3 leaves the sky to Bliss below Y 1000 in the Overworld by skipping the extra Cosmonautics star draw there. Other dimensions, high altitude, the shader's own sky, TFC's own star buffer and other shader packs are unchanged. The runtime checks the active Iris shader name when the pass runs, including after shader switches. A renamed shader pack must keep Bliss in its name for this rule to match.

Regression scene on 1.21.1 with Cosmonautics 26.12.310 and Roxy: clear midnight, camera at Y 66, facing a bamboo stand and a river. The additional bright crosses appeared in front of the bamboo without the guard and disappeared with it. Both cases used the same shader archive and reflection settings.
