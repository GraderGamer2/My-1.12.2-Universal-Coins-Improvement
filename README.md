# Universal Coins Improvements for Minecraft 1.12.2

This fork adds a Research Terminal to Universal Coins. Use the terminal to spend inventory coins or pay from your own Universal Card or Ender Card. Install the [stable release](https://github.com/GraderGamer2/My-1.12.2-Universal-Coins-Improvement/releases/latest) in place of the previous Universal Coins JAR. Install the same version on the client and server for multiplayer.

## Research Terminal

Use a crafting table. Put two iron ingots around a repeater in the top row, two glass panes around one Universal Coins coin in the middle, and two iron ingots around one Advanced Rocketry copper ingot in the bottom row. The copper comes from LibVulpes. Any of the five coin denominations works. The keyboard face points toward the player who places the terminal.

| Top left | Top center | Top right |
| --- | --- | --- |
| Iron ingot | Repeater | Iron ingot |
| Glass pane | Any Universal Coins coin | Glass pane |
| Iron ingot | LibVulpes copper ingot | Iron ingot |

Right-click the block and choose a banner. Use the rank buttons or mouse wheel to browse the pool. The history shows the latest individual pulls. Hover over a reward to see its contents, quantities, and enchantments.

| Banner | Coins per pull | Reward examples |
| --- | ---: | --- |
| Normal Weapons & Tools | 3,000 | Unmodified swords, bows, pickaxes, and compatible modded gear |
| Ability Totems | 5,000 | Real Everlasting Abilities totems from the installed ability registry |
| Advanced Rocketry | 4,000 | Tanks, wafers, solar gear, rocket motors, and guidance computers |
| Miscellaneous Modded | 5,000 | Installed mod items and blocks, plus rare gear such as the Stellar Excavator |
| Relic Caches | 5,000 | Enchanted tools, traversal gear, and optional Magic Doorknobs, backpack upgrades, and jetpack parts |
| Expedition Supply Packs | 4,000 | Food, torches, ammunition, and rare traversal or survival items |

Normal Weapons & Tools uses 5% S, 15% A, and 80% B. The other banners use 0.50% S, 13.95% A, and 85.55% B. An S is guaranteed by the 60th pull on each banner. An A or better is guaranteed by the 10th pull. The counters track each player and banner independently, including the individual rolls in a ten-pull. These base rates are inspired by [Punishing Gray Raven's research rates](https://gacha-data.com/punishing-gray-raven/research_odds/).

## Configuration and upgrades

The first server start creates `config/universalcoins-research.json`. Edit it and restart the server to change prices, rates, guarantees, or the default reward tables. Ability Totems and Advanced Rocketry Research require their respective mods. The crafting recipe requires LibVulpes copper. The original Universal Coins features and the other banners load without those mods.

Hover over your linked Universal Coins card or Ender Card to see the holder name, account ID, and bank balance. Use the payment toggle after inserting a card. Coin payments use the main inventory and return physical change there. Crafting the terminal consumes the one coin placed in its recipe. If the entire purchase and its change cannot fit, the terminal leaves your funds and pity alone. An inserted card is returned on close if there is space. Otherwise it stays in your personal terminal slot and is available at any terminal.

See the [development handoff](docs/DEVELOPMENT-HANDOFF.md) for the config format, on-disk behavior, and tests.

## Build

Use Java 8 and run `./gradlew --no-daemon setupCiWorkspace build`. The playable JAR appears in `build/libs`. The dedicated server and client use the same JAR.

The fork starts from [Universal Coins 1.12.2-0.9.0](https://github.com/notabadminer/UniversalCoins/tree/1.12.2-0.9.0), commit `e48af69c19b606b8fcc7f8240e2042489156b9c1`. The original mod was created by TED_996, the port was maintained by notabadminer, and the vending concept and rendering code were authored by AUTOMATIC_MAIDEN. The source is under the [GNU General Public License version 2](LICENSE).
