package universalcoins.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import universalcoins.UniversalCoins;
import universalcoins.item.ItemUCCard;

public class UCPlayerPickupEventHandler {
    @SubscribeEvent
    public void onItemPickup(EntityItemPickupEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        ItemStack coins = event.getItem().getItem();
        int value = CoinUtils.getCoinValue(coins);
        if (player.world.isRemote || value == 0) {
            return;
        }

        long total = (long) value * coins.getCount();
        for (ItemStack card : player.inventory.mainInventory) {
            if (card.getItem() != UniversalCoins.Items.ender_card) {
                continue;
            }
            String account = ItemUCCard.linkedAccount(player, card);
            if (!account.isEmpty() && UniversalAccounts.getInstance().creditAccount(account, total, false)) {
                coins.setCount(0);
                ItemUCCard.printDeposit(player, total);
                return;
            }
        }
    }
}
