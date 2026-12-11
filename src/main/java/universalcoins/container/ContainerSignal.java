package universalcoins.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import universalcoins.tileentity.TileSignal;

public class ContainerSignal extends ContainerMachine<TileSignal> {
	private int lastDuration;
	private int lastFee;
	private int lastCoinSum;
	private boolean lastCanProvidePower;

	public ContainerSignal(InventoryPlayer inventoryPlayer, TileSignal tileEntity) {
		super(inventoryPlayer, tileEntity);
		// the Slot constructor takes the IInventory and the slot number in that
		// it binds to and the x-y coordinates it resides on-screen
		addSlotToContainer(new UCSlotOutput(tile, tile.itemOutputSlot, 148, 73));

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

	/**
	 * Looks for changes made in the container, sends them to every listener.
	 */
	public void detectAndSendChanges() {
		super.detectAndSendChanges();

		if (this.lastCoinSum != tile.coinSum || this.lastDuration != tile.duration || this.lastFee != tile.fee
				|| this.lastCanProvidePower != tile.canProvidePower) {
			tile.updateTE();
		}

		this.lastCoinSum = tile.coinSum;
		this.lastDuration = tile.duration;
		this.lastFee = tile.fee;
		this.lastCanProvidePower = tile.canProvidePower;
	}

	@SideOnly(Side.CLIENT)
	public void updateProgressBar(int par1, int par2) {
		if (par1 == 0) {
			// this.tileEntity.autoMode = par2;
		}
	}
}
