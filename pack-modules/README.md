# Pack modules for TFCR2 1.1.0

These small projects share the pack's pinned compile inputs. Each directory builds a separate mod. The client needs the common modules too.

| Module | Side | Purpose |
| --- | --- | --- |
| [Expeditions](../expeditions/README.md) | Both | World setting, cooling clock, survival and lunar planting |
| whistle | Both | Bind a bone whistle to an owned horse and call it |
| trails | Both | TFC animal perception, tracks, wound history and Field Butchery yield |
| wok | Both | Validate the serving container before transferring a cooked item |
| ee-guard | Both | Keep a stale momentary switch from reading a replacement block or forcing a chunk |
| valve-guard | Both | Decline a fluid route when a valve behaviour receives another block’s state |
| timepage | Client | Calendar page for story worlds |
| leaf | Client | Compatibility with the installed near-field leaf renderer |
| leaf-tint | Client | Keep Roxy canopy colours on TFC and AFC leaves when VoxyCompact overwrites them. Shade distant flowering columnar araucarias without changing the canopy mask |
| jei-cache | Client | Restrict the incompatible JEI cleanup hook |
| snowguard | Client | Protect concurrent access to chunk attachments |

## Reproduce a build

Use Python 3.11 or newer and JDK 21. Run from the root of this repository. Supply the library directory and a clean client installation matching [inputs.json](inputs.json). Repeat `--mods` for dependencies in a separate directory. The script verifies dependency hashes, compiles each module offline and refuses to overwrite an existing output directory.

```sh
python pack-modules/build.py --libraries "/path/to/.minecraft/libraries" --mods "/path/to/instance/mods" --merged "expeditions/build/moddev/artifacts/neoforge-21.1.152-merged.jar" --out build/modules-check --check
```

The local ModDev artifact supplies two access-transformed GameRules classes to javac. Their hashes are pinned. Production still loads NeoForge 21.1.268. The build compares its archives with [modules.json](modules.json). The reference compiler is JDK 21.0.12. Changing the compiler, ZIP library or resource line endings may produce different binary hashes.

## Attribution

Each module's `META-INF/neoforge.mods.toml` and the license field in [modules.json](modules.json) describe its terms. The repository's MIT license applies to the MIT modules. A module marked All Rights Reserved carries no general redistribution grant.

Trails includes adapted MIT-licensed code from Wildlands by 16zk. Its [notice](trails/src/main/resources/META-INF/WILDLANDS-LICENSE.txt) identifies the affected components. Keep that notice and the [GPL terms](trails/src/main/resources/META-INF/GPL-3.0.txt) with the corresponding source when distributing Trails. Third-party dependencies are not included.
