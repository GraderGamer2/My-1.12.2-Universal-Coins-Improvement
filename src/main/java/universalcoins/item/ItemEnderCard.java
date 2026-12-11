package universalcoins.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import universalcoins.util.CoinUtils;
import universalcoins.util.UniversalAccounts;

public class ItemEnderCard extends ItemUCCard {
    @Override
    protected void useOnBlock(EntityPlayer player, String account) {
        UniversalAccounts bank = UniversalAccounts.getInstance();
        long balance = bank.getAccountBalance(account);
        if (balance < 0) {
            return;
        }
        long deposited = 0;
        for (int slot = 0; slot < player.inventory.mainInventory.size(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            int value = CoinUtils.getCoinValue(stack);
            if (value == 0) {
                continue;
            }
            int count = (int) Math.min(stack.getCount(), (Long.MAX_VALUE - balance - deposited) / value);
            long amount = (long) value * count;
            if (count > 0 && bank.creditAccount(account, amount, false)) {
                deposited += amount;
                stack.shrink(count);
                if (stack.isEmpty()) {
                    player.inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
                }
            }
        }
        if (deposited > 0) {
            player.inventory.markDirty();
            player.openContainer.detectAndSendChanges();
        }
        printDeposit(player, deposited);
    }
}
