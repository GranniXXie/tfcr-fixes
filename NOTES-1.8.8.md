# 1.8.8 — strict recipe checks after TFC item sizes load

Continue with the [1.8.7 setup](NOTES-1.8.7.md). No extra dependencies. Install the same build on both sides.

NeoForge 21.1.268 caches ingredient examples before TerraFirmaCraft 4.2.16 finishes applying its item size data. The cached stack limits were 64. Live values were 4 for barrels and 16 for wooden buckets. Adding a limit to the recipe failed the strict comparison too. Recreate the example for the matching TFC barrel or wooden bucket using current item defaults and the complete ingredient patch. Keep the strict comparison and the recipe holder set.

In a survival save copy the old recipe accepted 0 of 36 fresh barrels. After this change all 20 TFC, 14 AFC and 2 Beneath barrels matched. Water and cargo were rejected for every variant. Four workbench pickups including a mixed-wood grid consumed exactly four barrels per recipe with no remainders. Renamed barrels were rejected. The pack still makes this recipe manual only.

A normal 1000 mB wooden water bucket and four redstone made one IE redstone acid bucket with no spare container. The recipe rejected 500 mB, juice, empty and renamed water buckets. The water, plant oil and transformer oil filling ingredients accepted fresh empty wooden buckets and rejected filled buckets. Battery assembly needs separate testing.
