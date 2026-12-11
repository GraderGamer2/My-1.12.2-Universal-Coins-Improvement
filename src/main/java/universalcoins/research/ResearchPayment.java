package universalcoins.research;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import universalcoins.UniversalCoins;
import universalcoins.util.UniversalAccounts;

final class ResearchPayment {
    enum CoinResult {
        PAID, INSUFFICIENT, CHANGE_WILL_NOT_FIT
    }

    private ResearchPayment() {}

    static boolean isCard(ItemStack stack) {
        Item item = stack.getItem();
        return item == UniversalCoins.Items.uc_card || item == UniversalCoins.Items.ender_card;
    }

    static String account(EntityPlayer player, ItemStack card) {
        NBTTagCompound tag = card.getTagCompound();
        if (!isCard(card) || tag == null || card.getCount() != 1) {
            return "";
        }
        String uuid = player.getPersistentID().toString();
        String account = tag.getString("Account");
        if (uuid.equals(tag.getString("Owner")) && !account.isEmpty()
                && account.equals(UniversalAccounts.getInstance().getPlayerAccount(uuid))) {
            return account;
        }
        return "";
    }

    static long cardBalance(String account) {
        return account.isEmpty() ? -1 : UniversalAccounts.getInstance().getAccountBalance(account);
    }

    static long coinBalance(EntityPlayer player) {
        Item[] types = coinItems();
        long total = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            for (int i = 0; i < types.length; i++) {
                if (stack.getItem() == types[i]) {
                    total += (long) stack.getCount() * coinValue(i);
                    break;
                }
            }
        }
        return total;
    }

    static CoinResult planCoins(ResearchInventory inventory, long cost) {
        if (cost <= 0) {
            throw new IllegalArgumentException("Cost must be positive");
        }
        Item[] types = coinItems();
        List<Coin> denominations = new ArrayList<>(types.length);
        for (int i = 0; i < types.length; i++) {
            int value = coinValue(i);
            if (value > 0) {
                denominations.add(new Coin(types[i], value));
            }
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

    private static int coinValue(int index) {
        int[] values = UniversalCoins.coinValues;
        return index < values.length ? Math.max(0, values[index]) : 0;
    }

    private static Item[] coinItems() {
        return new Item[] {UniversalCoins.Items.iron_coin, UniversalCoins.Items.gold_coin,
                UniversalCoins.Items.emerald_coin, UniversalCoins.Items.diamond_coin, UniversalCoins.Items.obsidian_coin};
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
