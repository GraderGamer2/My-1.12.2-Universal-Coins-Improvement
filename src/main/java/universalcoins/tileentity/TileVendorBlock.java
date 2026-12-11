package universalcoins.tileentity;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.common.util.Constants;
import universalcoins.UniversalCoins;

public class TileVendorBlock extends TileVendor {
    @Override
    public void updateSigns() {
        ItemStack trade = getSellItem();
        String[] lines = {"", "", "", ""};
        if (!trade.isEmpty()) {
            String color = "&" + Integer.toHexString(textColor);
            lines[0] = color + tradeStatus();
            lines[1] = color + (trade.getCount() > 1 ? trade.getCount() + " " : "") + trade.getDisplayName();
            lines[2] = packageContents(trade, color);
            lines[3] = color + "Price: " + itemPrice;
        }
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            TileEntity neighbor = stock.signAt(this, pos.down().offset(direction));
            if (neighbor instanceof TileUCSign) {
                TileUCSign sign = (TileUCSign) neighbor;
                for (int line = 0; line < lines.length; line++) {
                    sign.signText[line] = new TextComponentString(lines[line]);
                }
                sign.updateSign();
                sign.markDirty();
            }
        }
    }

    private String tradeStatus() {
        if (!infiniteMode) {
            if (sellMode && ooStockWarning) {
                return I18n.translateToLocal("sign.warning.stock");
            }
            if (!sellMode && ooCoinsWarning) {
                return I18n.translateToLocal("sign.warning.coins");
            }
            if (!sellMode && inventoryFullWarning) {
                return I18n.translateToLocal("sign.warning.inventoryfull");
            }
        }
        return sellMode ? "Selling" : "Buying";
    }

    private static String packageContents(ItemStack stack, String color) {
        NBTTagCompound tag = stack.getTagCompound();
        if (stack.getItem() != UniversalCoins.Items.uc_package || tag == null) {
            return "";
        }
        NBTTagList items = tag.getTagList("Inventory", Constants.NBT.TAG_COMPOUND);
        StringBuilder text = new StringBuilder(color);
        for (int index = 0; index < items.tagCount(); index++) {
            ItemStack content = new ItemStack(items.getCompoundTagAt(index));
            text.append(content.getCount()).append(':').append(content.getDisplayName()).append(' ');
        }
        return text.toString();
    }
}
