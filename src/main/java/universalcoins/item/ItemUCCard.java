package universalcoins.item;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import universalcoins.UniversalCoins;
import universalcoins.util.UniversalAccounts;

public class ItemUCCard extends Item {
    public ItemUCCard() {
        setMaxStackSize(1);
        setCreativeTab(UniversalCoins.tabUniversalCoins);
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tooltip.add(I18n.translateToLocal("item.card.warning"));
            return;
        }
        String account = tag.getString("Account");
        tooltip.add(tag.getString("Name"));
        tooltip.add(account);
        if (world != null && world.isRemote) {
            CardBalanceTooltip.append(account, tag.getString("Owner"), tooltip);
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack card = player.getHeldItem(hand);
        if (!world.isRemote) {
            printBalance(player, activate(player, card));
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, card);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
            EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            String account = activate(player, player.getHeldItem(hand));
            useOnBlock(player, account);
            printBalance(player, account);
        }
        return EnumActionResult.SUCCESS;
    }

    protected void useOnBlock(EntityPlayer player, String account) {
    }

    @Override
    public void onCreated(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            activate(player, stack);
        }
    }

    public static boolean isCard(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() == UniversalCoins.Items.uc_card
                || stack.getItem() == UniversalCoins.Items.ender_card);
    }

    public static String linkedAccount(EntityPlayer player, ItemStack card) {
        NBTTagCompound tag = card.getTagCompound();
        if (!isCard(card) || tag == null || card.getCount() != 1) {
            return "";
        }
        String uuid = player.getPersistentID().toString();
        String account = tag.getString("Account");
        return uuid.equals(tag.getString("Owner"))
                && account.equals(UniversalAccounts.getInstance().getPlayerAccount(uuid)) ? account : "";
    }

    private static String activate(EntityPlayer player, ItemStack card) {
        if (isCard(card) && !card.hasTagCompound()) {
            String uuid = player.getPersistentID().toString();
            bind(card, player.getName(), uuid, UniversalAccounts.getInstance().getOrCreatePlayerAccount(uuid));
            player.inventory.markDirty();
        }
        return linkedAccount(player, card);
    }

    public static void bind(ItemStack card, String name, String uuid, String account) {
        NBTTagCompound tag = card.hasTagCompound() ? card.getTagCompound() : new NBTTagCompound();
        tag.setString("Name", name);
        tag.setString("Owner", uuid);
        tag.setString("Account", account);
        card.setTagCompound(tag);
    }

    private static void printBalance(EntityPlayer player, String account) {
        long balance = UniversalAccounts.getInstance().getAccountBalance(account);
        String message = balance >= 0 ? I18n.translateToLocal("item.card.balance") + " " + formatCoins(balance)
                : I18n.translateToLocal("research.card.invalid");
        player.sendMessage(new TextComponentString(message));
    }

    public static void printDeposit(EntityPlayer player, long deposited) {
        if (deposited > 0) {
            player.sendMessage(new TextComponentString(I18n.translateToLocal("item.card.deposit") + " "
                    + formatCoins(deposited) + " " + I18n.translateToLocal(
                            deposited == 1 ? "general.currency.single" : "general.currency.multiple")));
        }
    }

    private static String formatCoins(long amount) {
        return NumberFormat.getIntegerInstance(Locale.US).format(amount);
    }
}
