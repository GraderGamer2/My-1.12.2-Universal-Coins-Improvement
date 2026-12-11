# Changelog

## 1.12.2-0.10.3

- Set Normal Weapons & Tools to 3,000 coins, Miscellaneous Modded and Relic Caches to 5,000 coins each, and Expedition Supply Packs to 4,000 coins per pull.
- Update the previous default prices in existing research configs on their first load. Custom prices carry over.
- Show the holder name, account ID, and live balance together in one UC Card or Ender Card tooltip.

## 1.12.2-0.10.2

- Village vendors stock valid item variants and replace invalid saved offers when loaded. Valid dark oak and grass use their normal item models.
- Cached eligible vendor stock and removed the temporary entity allocation from each vending display render.
- Corrected purchase quantities, item matching, card payments, and change retrieval in vending machines.
- Preserved price-list overrides and comments when saving. Price lookups handle multi-digit metadata and enchantments without changing the queried stacks.
- Fixed ATM card reissues, withdrawal accounting, and card activation from either hand. Card balance and Research Terminal labels use grouped coin amounts.
- Consolidated legacy machine container layouts and validated machine actions against the player's open menu on the server.

## 1.12.2-0.10.1

- Put iron ingots in both bottom corners of the Research Terminal recipe, for four iron ingots total.
- Replaced Builder's Supply Packs with Relic Caches at 2,000 coins per pull. Relics include enchanted tools and armor, Skyglass Wings, and optional modded gear.
- Migrated older research configs automatically and carried Builder pity into Relic Caches.
- Added the live bank balance to linked UC Card and Ender Card tooltips.
- Declared the Minecraft 1.12.2 resource format so English item and menu labels load.

## 1.12.2-0.10.0

- Added a craftable Research Terminal with a futuristic scanner, idea bulb, and a keyboard on the placement face.
- Added six research banners, with single pulls, ten-pulls, reward previews, and personal history.
- Added payment from physical Universal Coins or the player's existing Universal Card or Ender Card.
- Added separate per-banner S and A-or-better guarantees, with a configurable 60-pull S guarantee by default.
- Added genuine Everlasting Abilities totems, Advanced Rocketry technology, installed mod rewards, and two supply-pack banners.
- Preserved the supplied build's hourly village vendor rotation, power sales in 50,000 FE lots, and inventory fixes.
