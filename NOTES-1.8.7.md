# 1.8.7 — keep a tavern barrel aligned

Continue with the [1.8.6 setup](NOTES-1.8.6.md). No extra compile-time dependency.

The engineer's hammer changed only the targeted section of the 3×3×3 brewing barrel. Rotating its front middle section leaves the original tap with an invalid connection. Intercept a hammer right-click only on this barrel, on both sides, with a four-language action bar hint. Other tools, devices and complete structure rotation are unaffected. Existing misaligned structures are left untouched.

In a single-player survival clone all six directions with or without sneaking, on empty, full and brewing barrels, reproduced 36 mismatches before and none after. No whole-barrel deletion reproduced. Create and DashPanels wrenches and the IE screwdriver did not reproduce the desync. Carry On refused all 27 sections in all three states with the pack blacklist. Four wooden buckets and 16 blueberries gave 16 servings of sweet berry wine. A tap filled one bottle and left 15 servings. The workbench ingredient restriction is separate and needs pack-side validation.
