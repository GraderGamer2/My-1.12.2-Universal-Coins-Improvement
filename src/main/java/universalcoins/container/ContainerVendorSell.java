package universalcoins.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import universalcoins.tileentity.TileVendor;

public class ContainerVendorSell extends ContainerMachine<TileVendor> {
	private int lastUserCoinSum, lastItemPrice;
	private boolean lastOoStock, lastOoCoins, lastInvFull, lastBuyButtonActive, lastUCoinButtonActive,
			lastUSStackButtonActive, lastULStackButtonActive, lastUSBagButtonActive, lastULBagButtonActive, lastInUse;

	public ContainerVendorSell(InventoryPlayer inventoryPlayer, TileVendor tEntity) {
		super(inventoryPlayer, tEntity);
		// the Slot constructor takes the IInventory and the slot number in that
		// it binds to and the x-y coordinates it resides on-screen
		addSlotToContainer(new UCSlotTradeItem(tile, TileVendor.itemTradeSlot, 35, 24));
		addSlotToContainer(new UCSlotOutput(tile, TileVendor.itemOutputSlot, 152, 24));
		addSlotToContainer(new UCSlotCard(tile, TileVendor.itemUserCardSlot, 17, 57));
		addSlotToContainer(new UCSlotCoinInput(tile, TileVendor.itemUserCoinInputSlot, 35, 57));
		addSlotToContainer(new UCSlotOutput(tile, TileVendor.itemCoinOutputSlot, 152, 57));

		// commonly used vanilla code that adds the player's inventory
		bindPlayerInventory(8, 108);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		ItemStack itemstack = ItemStack.EMPTY;
		Slot slot = this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack itemstack1 = slot.getStack();
			itemstack = itemstack1.copy();

			if (index < 5) {
				if (!this.mergeItemStack(itemstack1, 5, 41, true)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.mergeItemStack(itemstack1, 0, 4, false)) {
				return ItemStack.EMPTY;
			}

			if (itemstack1.isEmpty()) {
				slot.putStack(ItemStack.EMPTY);
			} else {
				slot.onSlotChanged();
			}
		}
		tile.updateVendor();
		return itemstack;
	}
	
	/**
	 * Looks for changes made in the container, sends them to every listener.
	 */
	public void detectAndSendChanges() {
		super.detectAndSendChanges();

		if (this.lastUserCoinSum != tile.userCoinSum || this.lastItemPrice != tile.itemPrice
				|| this.lastOoStock != tile.ooStockWarning
				|| this.lastOoCoins != tile.ooCoinsWarning
				|| this.lastInvFull != tile.inventoryFullWarning
				|| this.lastBuyButtonActive != tile.buyButtonActive
				|| this.lastUCoinButtonActive != tile.uironCoinBtnActive
				|| this.lastUSStackButtonActive != tile.ugoldCoinBtnActive
				|| this.lastULStackButtonActive != tile.uemeraldCoinBtnActive
				|| this.lastUSBagButtonActive != tile.udiamondCoinBtnActive
				|| this.lastULBagButtonActive != tile.uobsidianCoinBtnActive
				|| this.lastInUse != tile.inUse) {
			// update
			tile.updateTE();

			this.lastUserCoinSum = tile.userCoinSum;
			this.lastItemPrice = tile.itemPrice;
			this.lastOoStock = tile.ooStockWarning;
			this.lastOoCoins = tile.ooCoinsWarning;
			this.lastInvFull = tile.inventoryFullWarning;
			this.lastBuyButtonActive = tile.buyButtonActive;
			this.lastUCoinButtonActive = tile.uironCoinBtnActive;
			this.lastUSStackButtonActive = tile.ugoldCoinBtnActive;
			this.lastULStackButtonActive = tile.uemeraldCoinBtnActive;
			this.lastUSBagButtonActive = tile.udiamondCoinBtnActive;
			this.lastULBagButtonActive = tile.uobsidianCoinBtnActive;
			this.lastInUse = tile.inUse;
		}

	}

	@SideOnly(Side.CLIENT)
	public void updateProgressBar(int par1, int par2) {
		if (par1 == 0) {
			// tile.autoMode = par2;
		}
	}

	public void onContainerClosed(EntityPlayer player) {
		super.onContainerClosed(player);
		tile.inUseCleanup();
	}
}
