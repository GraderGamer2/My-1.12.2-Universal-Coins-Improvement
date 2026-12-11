package universalcoins.util;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import universalcoins.UniversalCoins;

public final class CoinUtils {
    public static final int TIERS = 5;
    private static final int[] DEFAULT_VALUES = {1, 10, 100, 1_000, 10_000};

    private CoinUtils() {
    }

    public static int[] valuesFromConfig(int[] configured) {
        int[] values = DEFAULT_VALUES.clone();
        for (int tier = 1; tier < Math.min(TIERS, configured.length); tier++) {
            if (configured[tier] > 0) {
                values[tier] = configured[tier];
            }
        }
        return values;
    }

    public static Item item(int tier) {
        switch (tier) {
            case 0: return UniversalCoins.Items.iron_coin;
            case 1: return UniversalCoins.Items.gold_coin;
            case 2: return UniversalCoins.Items.emerald_coin;
            case 3: return UniversalCoins.Items.diamond_coin;
            case 4: return UniversalCoins.Items.obsidian_coin;
            default: throw new IllegalArgumentException("Invalid coin tier " + tier);
        }
    }

    public static ItemStack stack(int tier, int count) {
        return new ItemStack(item(tier), count);
    }

    public static int largestTierWithin(long amount) {
        int chosen = 0;
        for (int tier = 1; tier < TIERS; tier++) {
            int value = UniversalCoins.coinValues[tier];
            if (value <= amount && value >= UniversalCoins.coinValues[chosen]) {
                chosen = tier;
            }
        }
        return chosen;
    }

    public static int getCoinValue(ItemStack stack) {
        if (!stack.isEmpty()) {
            Item item = stack.getItem();
            for (int tier = 0; tier < TIERS; tier++) {
                if (item == item(tier)) {
                    return UniversalCoins.coinValues[tier];
                }
            }
        }
        return 0;
    }
}
