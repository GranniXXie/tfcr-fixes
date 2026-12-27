# TFCR2 Fixes 1.8.17

For the 1.21.1 pack with NeoForge 21.1.268. Use the same build on both sides.

* IE 12.4.2-194 can pass a null attacker into the armor durability call when struck by a high-power Tesla coil. Use the actual wearer in this case. The original damage multiplier, durability amount, equipment slot and creative exemption are unchanged.
* The vineyard locator searches the loaded sections intersecting the original 129 × 129 × 129 selection. It keeps all four wild grape colours, trellises, the original distance rule and tie order. It reports incomplete coverage instead of forcing chunks to load. Messages use the player's language. This path is scoped to Kaleidoscope TFC Tavern 1.0.0-neoforge+mc1.21.1. Set the Java property `-Dtfcr.stockVineLocator=true` to revert that search.
* A finished sugar syrup pot accepts the matching fruit skewer for that serving. The hand and serving budget are checked for each click. Selecting a different flavour does not refill the pot. Treat existing stockpots with an inconsistent counter as unsupported. Soup and non-syrup pots use the original logic.
* The block-light melt path filters ordinary snowballs from vanilla layers. Mining snow still runs normal drops. A dry TFC 4.2.16 pile over a single supported small ore can uncover that block using the TFC pile routine if the drop list is empty. The patch never grants a replacement item. It does not generalise to plants, fluids, tile data or piles with a block above them. The dry-ore branch can be disabled separately with `-Dtfcr.disableDrySnowOreRecovery=true`.
* Client only. The blacksmith's blueprint screen keeps the writing on the paper. Long TFC guide table labels fit their cells without reducing the size of the entire book. On TFC guide entry pages, the client scales only centered headings wider than one page. This also covers the automatic title of the second crafting recipe. Item names still use the full translation.

Build from the matching branch with Java 21 and the documented dependency set. The reference artifact remains outside Git.

`tfcr-fixes-1.8.17.jar`

SHA-256 `5aff2cde2f5c7cefbd4421e7a84a38abd163b2e801013984cd59aa41dbaf5ffc`
