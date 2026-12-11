package universalcoins.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.FMLLog;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import universalcoins.tileentity.TileTradeStation;

public class ContainerTradeStation extends ContainerMachine<TileTradeStation> {
	private long lastCoinSum;
	private int lastItemPrice, lastAutoMode, lastCoinMode;
	private boolean lastBuyButtonActive, lastPublicAccess;

	public ContainerTradeStation(InventoryPlayer inventoryPlayer, TileTradeStation tEntity) {
		super(inventoryPlayer, tEntity);
		// the Slot constructor takes the IInventory and the slot number in that
		// it binds to and the x-y coordinates it resides on-screen
		addSlotToContainer(new UCSlotCard(tile, TileTradeStation.itemCardSlot, 12, 27));
		addSlotToContainer(new Slot(tile, TileTradeStation.itemInputSlot, 31, 27));
		addSlotToContainer(new UCSlotOutput(tile, TileTradeStation.itemOutputSlot, 155, 27));

		// commonly used vanilla code that adds the player's inventory
		bindPlayerInventory(12, 119);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		ItemStack itemstack = ItemStack.EMPTY;
		Slot slot = this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack itemstack1 = slot.getStack();
			itemstack = itemstack1.copy();

			if (index < 3) {
				if (!this.mergeItemStack(itemstack1, 3, 39, true)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.mergeItemStack(itemstack1, 0, 2, false)) {
				return ItemStack.EMPTY;
			}

			if (itemstack1.isEmpty()) {
				slot.putStack(ItemStack.EMPTY);
			} else {
				slot.onSlotChanged();
			}
		}
		return itemstack;
	}

	@SideOnly(Side.CLIENT)
	@Override
	public void updateProgressBar(int id, int data) {
		tile.setField(id, data);
	}

	/**
	 * Looks for changes made in the container, sends them to every listener.
	 */
	public void detectAndSendChanges() {
		super.detectAndSendChanges();

		for (int i = 0; i < this.listeners.size(); ++i) {
			IContainerListener icontainerlistener = this.listeners.get(i);

			if (this.lastCoinSum != tile.getField(0)) {
				tile.updateTE();
			}

			if (this.lastItemPrice != tile.getField(1)) {
				tile.updateTE();
			}

			if (this.lastAutoMode != tile.getField(2)) {
				icontainerlistener.sendWindowProperty(this, 2, tile.getField(2));
			}
			if (this.lastCoinMode != tile.getField(3)) {
				icontainerlistener.sendWindowProperty(this, 3, tile.getField(3));
			}

			if (this.lastPublicAccess != (tile.getField(4) == 0 ? false : true)) {
				icontainerlistener.sendWindowProperty(this, 4, tile.getField(4));
			}
			if (this.lastBuyButtonActive != (tile.getField(5) == 0 ? false : true)) {
				icontainerlistener.sendWindowProperty(this, 5, tile.getField(5));
			}
		}

		this.lastCoinSum = tile.getField(0);
		this.lastItemPrice = tile.getField(1);
		this.lastAutoMode = tile.getField(2);
		this.lastCoinMode = tile.getField(3);
		this.lastPublicAccess = tile.getField(4) == 0;
		this.lastBuyButtonActive = tile.getField(5) == 0;
	}

	public void onContainerClosed(EntityPlayer player) {
		super.onContainerClosed(player);
		tile.inUseCleanup();
	}

}
