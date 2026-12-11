# Development handoff

## Source and compatibility

The source baseline is the upstream `1.12.2-0.9.0` Git tag at `e48af69c19b606b8fcc7f8240e2042489156b9c1`, licensed under GPL version 2. The project compiles against Forge `14.23.5.2847`, MCP snapshot `20171003`, and pinned ForgeGradle `2.3-20210802.170449-48`. The Gradle wrapper uses 4.10.3 and verifies the distribution hash.

The supplied JAR has the CurseForge port's version string and includes additional bytecode changes. The source ports its hourly village vendor stock with the original `GG2NextVendorStockRotation` and `GG2PendingVendorSigns` keys. It also preserves the four-coin default per 50,000 FE sold, existing inventory fixes, quieter logging, and distinct dragon loot entries. Existing pricing CSVs and account files continue to use the upstream format.

The new block and item are both `universalcoins:research_terminal`. Its horizontal block state stores the keyboard face. The recipe uses four corner iron ingots and takes the copper ingot at `libvulpes:productingot` metadata 4 and is loaded when LibVulpes is installed.

## Research config

The bundled defaults live at `assets/universalcoins/research/defaults.json`. The server copies them to `config/universalcoins-research.json` only if the file is absent. A reboot loads changes. On upgrade from 0.10.0, a config containing `builder` gets the bundled `relics` section if it is missing. The legacy section stays in the config for downgrade compatibility. Old Builder entries keep their label in history, and their pity carries over to Relic Caches.

On the first 0.10.3 load, the price upgrade replaces matching old defaults for Weapons & Tools, Miscellaneous Modded, Relic Caches, and Expedition Supply Packs. The saved `priceRevision` records that the upgrade ran. Other prices, odds, and reward tables carry over.

- Banner IDs are `weapons`, `abilities`, `rocketry`, `modded`, `relics`, and `expedition`.
- Each banner accepts `enabled`, `coins`, `sRate`, `aRate`, `sPity`, and `aPity`. Rates are basis points out of 10,000. Rank B takes the remainder.
- The `tiers` object has `S`, `A`, and `B` entry arrays. An entry has a unique `id`, a relative `weight`, and one to four `items`. Each item has a namespaced `item` ID, optional `meta`, and optional `min` and `max` quantities. Set `optional` on an item to skip its entire entry when it is absent. Configuring an invalid required item or leaving any tier empty disables the banner.
- For weapons, abilities, and modded research, `includeRegistry` includes native variants from compatible loaded mods. Ability tiers come from native totem rarities. `excludedItems` accepts an exact item ID or `namespace:*`.
- Modded Research and Relic Caches support a display `name` and an `enchantments` object for damageable gear. Enchantments must apply to the item, work together, and have levels 1 through 20. The reward format has no raw NBT field. The registry catalog skips creative and unbreakable variants and filters out items carrying stored entity or block-entity data.
- `historyLimit` caps each player's history at 1 through 100 individual pulls.

## Payment and persistence

The menu validates the current server-side container, terminal block, player, distance, session, and next request number. The card slot uses the same existing Universal Accounts account number and verifies its owner. The inventory plan reserves all outputs and physical change before the account debit and inventory update. Failed capacity checks keep the same pending rolls for that banner so a repeated attempt cannot reroll for free.

Card tooltips show the saved holder name and account ID. A separate line on the same tooltip shows the balance as it loads and refreshes. The server answers privately, and the client shows the amount when the hovered card matches that account. The tooltip refreshes once a second while viewed.

The purchase uses one in-game payment source for the entire batch. Pity, history, the saved card slot, and any pending roll seed live in the player's Forge-persisted NBT under `universalcoins:research`. Cards and inventory are saved with the player. Card balances use the original separate Universal Accounts world data. Normal saving and restart preserve both, and a process or disk failure between the two files can still split a card transaction.

## Verification

The unit tests cover rank boundaries, guarantees, batch resets, invalid rates, request serialization, the Relic Cache upgrade, historical Builder entries, and card balance serialization.

The packaged JAR started on dedicated Forge 14.23.5.2860 with Java 8, both alone and with Advanced Rocketry 2.0.0-17, LibVulpes 0.4.2-25, Everlasting Abilities 1.5.3, and Cyclops Core 1.6.7. A temporary server-side test fixture used the supplied trade price files. It verified the ingredient recipe with all five coins, genuine totem NBT, enchanted gear durability, exact coin change, card ownership, ten-pulls, the 60th-pull guarantee, full-inventory refusal, card return, history after saving and reloading player data, and duplicate-request rejection. The fixture is excluded from the release JAR.

For 0.10.1, nine unit tests passed. A dedicated Forge test verified all four corner ingots, all five coin denominations, the optional jetpack bundle, and upgrading an existing Builder config and pity counter. An integrated Forge client checked that both card tooltips show the formatted bank balance, refresh after a debit, and hide other accounts' balances.

The full CleanroomMC, Java 25, and Celeritas client setup still needs an in-game check.

## 1.12.2-0.10.2 maintenance

- NPC vendors share the priced stock cache in UCItemPricer. Populate it from registered inventory variants. A village offer with invalid metadata is replaced when the vendor first loads. Existing valid offers retain their hourly rotation.
- UCPriceFiles reads the existing per-mod CSV files and saves updated prices in their source files. Keep CSV keys in the registry-name and metadata format, including the full metadata value after the last dot.
- ContainerMachine binds inventory slots and checks that a machine action belongs to the active container. Route new legacy machine packets through MachineMessages on the server thread.
- Preserve the legacy account keys and bank card tags. The ATM keeps the withdrawal account until the queued coins are dispensed or the unclaimed amount has been credited back.

The 0.10.2 maintenance fixture verified village generation with equal markups and a one-item catalog, invalid NPC stock repair, metadata and high-level enchantment pricing, CSV round trips, whole-lot vendor purchases, correct change, ATM refunds and card reissues, and offhand card activation. A running Forge client rendered dark oak and grass in the vending blocks and displayed the Research Terminal with its live payment balances and pity.
