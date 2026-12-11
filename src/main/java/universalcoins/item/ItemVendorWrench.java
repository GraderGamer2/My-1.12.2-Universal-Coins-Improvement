package universalcoins.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import universalcoins.UniversalCoins;

public class ItemVendorWrench extends Item {

	public ItemVendorWrench() {
		super();
		setFull3D();
		setMaxStackSize(1);
		setCreativeTab(UniversalCoins.tabUniversalCoins);
	}

	@Override
	public boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.IBlockAccess world, BlockPos pos,
			EntityPlayer player) {
		return true;
	}

}
