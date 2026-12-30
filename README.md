# TFCR Fixes

Defensive fix mod for the **TerraFirma: Rebirth** modpack (Minecraft 1.21.1, NeoForge).

Small, self-contained Mixins and event handlers that patch third-party mod issues
affecting the pack. Everything is written for this pack's exact mod set.

## 1.8.20 · TFCR2 1.1.0

Use a new world for the 1.21.1 mountain build. Match the common JARs on the client and server. The calendar, leaf rendering and cache fixes only belong on the client.

- [Pack modules and reproducible builds](pack-modules/README.md)
- [Expeditions 1.1.8 and world settings](expeditions/README.md)
- [Field Notes](field-notes/README.md)

Build the root mod and Field Notes with their Gradle projects and JDK 21. Keep the local compile dependencies listed in both build files in `libs/`. The root project uses TFC 4.2.17 and Cuisine Delight 1.2.11. The unchanged Field Notes 1.0.0 project still compiles against TFC 4.2.16. Install **only TFC 4.2.17** in the game.

Two compile dependencies are nested inside the versioned runtime files. Copy `META-INF/jarjar/ponder-neoforge-1.0.82+mc1.21.1.jar` from Create 6.0.10 and `META-INF/jarjar/sable-companion-common-1.21.1-1.6.0.jar` from Sable 2.0.7 to `libs/` for the build. Leave those nested libraries inside their parent mods at runtime.

For Expeditions and the pack modules use the pinned build command in the [module directory](pack-modules/README.md). The modpack repository supplies the matching configuration, quests and data.

Earlier notes · [1.8.17](NOTES-1.8.17.md) · [1.8.16](NOTES-1.8.16.md) · [1.8.15](NOTES-1.8.15.md) · [1.8.13](NOTES-1.8.13.md)

## 1.7.15 · contraption administration (common, enforced by the server)

- **SableFinder 1.3.11**: require the command's permission level (3) for all
  six client-to-server actions, including reads. Keep the bidirectional
  version check and server-to-client replies untouched. The suggestion TTL
  is not a search cooldown or an access control.
- **Freeze Staff 1.0.4**: require level 2, as for `/freezestaff`, before using
  a staff, including existing or transferred items. The pack also removes
  crafting, turns off both cascade options and supplies the permission text.
- Separate required Mixin config for these guards: optional targets may be
  absent; changes in the six registrations or item method must not silently
  disable the checks. Re-audit on upgrades. Test non-ops, levels 2/3 and
  demotion with a screen open on a disposable server before deployment.

## 1.7.14 · diesel integration (common)

- **Create Diesel Generators 1.3.16**: put the burner’s redstone input on the
  same 0–1 scale as its valve. Leave the heat thresholds and tank drain intact.
- **Simulated 1.3.3 + Portable Engine Liquid Fuel 2.0.0 + Aeronautical Diesel
  1.2.1**: settle a full internal tank through the public burn-time API, not
  reflective field access. Respect running engines and the adjacent cutoff.
  This runs at the final return of `tick`, before the liquid addon's TAIL
  injection. Recheck that order and other TAIL hooks on updates. Use with the
  pack's fill-only KubeJS handler and fuel data; test both sides before rollout.

## 1.7.13 · 1.1 pack integration

- **Animal Harness 0.2.0** (common): restrict initial and continuing draft eligibility to
  adult TFC livestock with at least 30% familiarity. Equines must be tamed and have
  an owner; the original attachment check still matches the owner's UUID. The pack
  supplies the six-species tag separately. This does not lock driving to one player.
- **KubeJS build.381** (client): skip only the world depth clear/copy after an idle
  frame's entity pass. Input clears, GUI depth, active frames and reloads stay intact.

## Server-side fixes

- **Cold Sweat climate guard** — stops tfc_coldsweat's climate modifier from feeding
  garbage temperatures in Cosmonautics dimensions (Moon holds -50°C, deep space near
  absolute zero)
- **Deep space time scale** — Cosmonautics deep-space position time scale handling
- **Create OBB manifold null guard** — prevents NPE crashes from Create contraption
  collision math
- **Sable seat position guard** — keeps seat entity positions sane on physical structures
- **Kinetic conversion bearing clamp** — clamps damping-bearing output to ±256 RPM,
  stopping occasional runaway force spikes
- **Firmalife vat output copy fix** — VatRecipe.assembleOutputs mutated the recipe-cached
  output stack, so after the first jar was taken every later cook consumed ingredients
  and produced nothing; outputs are now copied before mutation
- **TFC enchanting support** — TFC metal gear gets proper enchantability values
  (scaled to the TFC metal ladder), crushed gem powders work as enchanting-table fuel,
  and TFC wooden bookshelves power the enchanting table via TFC's own per-book scaling
  (each stored book +0.5, a full shelf = 3.0 power)

- **Pack mod integration (1.7.13–1.7.16)** — Animal Harness teams require familiar
  TFC livestock; CDG burner signal scaling and Simulated portable-engine liquid
  fuel settlement; idle KubeJS highlight depth-copy skip (client); SableFinder
  management packets require command level 3 and Freeze Staff requires level 2
- **Replay guards cleanup (1.7.16)** — removed the invalid interface-targeted
  KubeJSNetSendGuardMixin that failed Mixin validation on every startup; the
  datapack sync, NetworkRegistry, Architectury and entity-data replay guards
  remain active

## Client-side fixes

- **Aeronautics DynamicTexture null guard** — client crash fix for null pixel uploads
- **Star plasma throttle** — throttles Cosmonautics' per-frame noise recompute
- **Thirst HUD raycast cache** — caches Cold Sweat's per-frame block raycast
- **FancyMenu compat** — blacklists the Aeronautics contraption diagram screen from
  FancyMenu customization (stops its data columns from flickering)
- **Startup warning filter** — filters the harmless scalablelux dependency warning
- **TFC Pot / Barrel "?" buttons** — clicking the recipe button in TFC's pot and
  barrel GUIs now opens the matching EMI recipe category
- **EMI housekeeping plugin** — hides woodencog's unfinished placeholder items and
  keeps TFC food fresh in search results

## Building

Requires JDK 21. Place the exact compile-only files listed in `build.gradle`
(including Create Animal Harness 0.2.0) in `libs/` locally. Do not add Cosmonautics
or commit jars. Use an installed Gradle 9.6.0 when the wrapper jar is absent.

```
gradle clean build
```

Original code by the TFCR Team. License: MIT (see LICENSE).
