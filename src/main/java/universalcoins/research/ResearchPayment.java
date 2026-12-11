package universalcoins.research;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import universalcoins.UniversalCoins;
import universalcoins.item.ItemUCCard;
import universalcoins.util.CoinUtils;
import universalcoins.util.UniversalAccounts;

final class ResearchPayment {
    enum CoinResult {
        PAID, INSUFFICIENT, CHANGE_WILL_NOT_FIT
    }

    private ResearchPayment() {}

    static boolean isCard(ItemStack stack) {
        return ItemUCCard.isCard(stack);
    }

    static String account(EntityPlayer player, ItemStack card) {
        return ItemUCCard.linkedAccount(player, card);
    }

    static long cardBalance(String account) {
        return account.isEmpty() ? -1 : UniversalAccounts.getInstance().getAccountBalance(account);
    }

    static long coinBalance(EntityPlayer player) {
        long total = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            total += (long) stack.getCount() * CoinUtils.getCoinValue(stack);
        }
        return total;
    }

    static CoinResult planCoins(ResearchInventory inventory, long cost) {
        if (cost <= 0) {
            throw new IllegalArgumentException("Cost must be positive");
        }
        List<Coin> denominations = new ArrayList<>(CoinUtils.TIERS);
        for (int tier = 0; tier < CoinUtils.TIERS; tier++) {
            denominations.add(new Coin(CoinUtils.item(tier), UniversalCoins.coinValues[tier]));
        }
        denominations.sort(Comparator.comparingInt((Coin coin) -> coin.value).reversed());

        long remaining = cost;
        for (Coin coin : denominations) {
            for (int slot = 0; slot < inventory.size() && remaining >= coin.value; slot++) {
                ItemStack stack = inventory.get(slot);
                if (stack.getItem() == coin.item) {
                    int count = (int) Math.min(stack.getCount(), remaining / coin.value);
                    inventory.take(slot, count);
                    remaining -= (long) count * coin.value;
                }
            }
        }
        if (remaining == 0) {
            return CoinResult.PAID;
        }

        // After taking exact lower denominations, break the smallest remaining coin.
        for (int i = denominations.size() - 1; i >= 0; i--) {
            Coin coin = denominations.get(i);
            int slot = findCoin(inventory, coin.item);
            if (slot >= 0) {
                inventory.take(slot, 1);
                return insertChange(inventory, denominations, coin.value - remaining)
                        ? CoinResult.PAID : CoinResult.CHANGE_WILL_NOT_FIT;
            }
        }
        return CoinResult.INSUFFICIENT;
    }

    private static int findCoin(ResearchInventory inventory, Item item) {
        int match = -1;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.get(i);
            if (stack.getItem() == item) {
                if (stack.getCount() == 1) {
                    return i;
                }
                match = i;
            }
        }
        return match;
    }

    private static boolean insertChange(ResearchInventory inventory, List<Coin> denominations, long change) {
        for (Coin coin : denominations) {
            if (change >= coin.value) {
                if (!inventory.insert(new ItemStack(coin.item), change / coin.value)) {
                    return false;
                }
                change %= coin.value;
            }
        }
        return change == 0;
    }

    private static final class Coin {
        final Item item;
        final int value;

        Coin(Item item, int value) {
            this.item = item;
            this.value = value;
        }
    }
}
