# TFCR Field Notes

Personal observations, seasonal catches and a first-time help panel for the TFCR2 1.1.0 pack.

- Look at an animal within 26 blocks or a supported plant within six, then press the period key. Use Shift with that key to browse without adding an observation. Both bindings use the configurable journal key.
- After recording a gooseberry bush, you can find it under either 醋栗 or its former name 鹅莓 in the Chinese pack. Both searches use the same entry and visit count.
- The server checks the viewing ray, world, visibility and observation range. Observations use only loaded chunks. A journal holds up to 768 entries and tracks seasons, flowering, fruit and catches separately.
- A genuine catch event from Hands-On TFC Fishing records the species and season. The API supplies the caught items. Only species with unambiguous habitats can credit a water-specific task. Picking up a trade item cannot record a catch.
- F7 opens the relevant quest from a new tip. Shift + F7 opens the reference list and controls future notifications. The 15 flags and mute preference are saved per player. The server delivers flags on login and journal pages on demand.
- Translations live in zh_cn, en_us, ru_ru and es_es. Keep the quest IDs in TrailTip aligned with the pack. Check icon IDs against the loaded registry when adding content.

Use JDK 21. Place the compile-only dependencies listed in [build.gradle](build.gradle) in the parent project's libs directory. From the parent, run `gradle -p field-notes build`. Install the same build on both ends with TFCR Fixes, matching quest data and the pack's fishing content.
