package universalcoins.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import universalcoins.tileentity.TileVendor;

public class ContainerVendor extends ContainerMachine<TileVendor> {
	private boolean lastOoStock, lastOoCoins, lastInvFull, lastSellMode, lastInUse, lastIronCoinBtnActive,
			lastGoldCoinBtnActive, lastEmeraldCoinBtnActive, lastDiamondCoinBtnActive, lastObsidianCoinBtnActive;
	private int lastCoinSum, lastUserCoinSum, lastItemPrice, lastTextColor;

	public ContainerVendor(InventoryPlayer inventoryPlayer, TileVendor tEntity) {
		super(inventoryPlayer, tEntity);

		// add all the inventory storage slots
		for (int i = 0; i < 9; i++) {
			addSlotToContainer(new Slot(tile, TileVendor.itemStorageSlot1 + i, 8 + i * 18, 96));
		}
		addSlotToContainer(new Slot(tile, TileVendor.itemTradeSlot, 9, 17));
		addSlotToContainer(new UCSlotCoinInput(tile, TileVendor.itemCoinInputSlot, 35, 55));
		addSlotToContainer(new UCSlotCard(tile, TileVendor.itemCardSlot, 17, 55));
		addSlotToContainer(new UCSlotOutput(tile, TileVendor.itemCoinOutputSlot, 152, 55));

		// commonly used vanilla code that adds the player's inventory
		bindPlayerInventory(8, 119);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		ItemStack itemstack = ItemStack.EMPTY;
		Slot slot = this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack itemstack1 = slot.getStack();
			itemstack = itemstack1.copy();

			if (index < 13) {
				if (!this.mergeItemStack(itemstack1, 13, this.inventorySlots.size(), false)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.mergeItemStack(itemstack1, 0, 9, false)) {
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

		if (this.lastOoStock != tile.ooStockWarning || this.lastOoCoins != tile.ooCoinsWarning
				|| this.lastInvFull != tile.inventoryFullWarning
				|| this.lastCoinSum != tile.coinSum || this.lastUserCoinSum != tile.userCoinSum
				|| this.lastItemPrice != tile.itemPrice || this.lastSellMode != tile.sellMode
				|| this.lastTextColor != tile.textColor
				|| this.lastIronCoinBtnActive != tile.ironCoinBtnActive
				|| this.lastGoldCoinBtnActive != tile.goldCoinBtnActive
				|| this.lastEmeraldCoinBtnActive != tile.emeraldCoinBtnActive
				|| this.lastDiamondCoinBtnActive != tile.diamondCoinBtnActive
				|| this.lastObsidianCoinBtnActive != tile.obsidianCoinBtnActive
				|| this.lastInUse != tile.inUse) {
			// update
			tile.updateTE();

			this.lastOoStock = tile.ooStockWarning;
			this.lastOoCoins = tile.ooCoinsWarning;
			this.lastInvFull = tile.inventoryFullWarning;
			this.lastCoinSum = tile.coinSum;
			this.lastUserCoinSum = tile.userCoinSum;
			this.lastItemPrice = tile.itemPrice;
			this.lastSellMode = tile.sellMode;
			this.lastTextColor = tile.textColor;
			this.lastIronCoinBtnActive = tile.ironCoinBtnActive;
			this.lastGoldCoinBtnActive = tile.goldCoinBtnActive;
			this.lastEmeraldCoinBtnActive = tile.emeraldCoinBtnActive;
			this.lastDiamondCoinBtnActive = tile.diamondCoinBtnActive;
			this.lastObsidianCoinBtnActive = tile.obsidianCoinBtnActive;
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
