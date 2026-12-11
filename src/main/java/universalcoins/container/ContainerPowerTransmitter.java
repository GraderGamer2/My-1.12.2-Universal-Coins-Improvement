package universalcoins.container;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import universalcoins.tileentity.TilePowerTransmitter;

public class ContainerPowerTransmitter extends ContainerMachine<TilePowerTransmitter> {
	private String lastOwner;
	private long lastCoinSum;
	private int lastrfLevel;
	private boolean lastPublicAccess;

	public ContainerPowerTransmitter(InventoryPlayer inventoryPlayer, TilePowerTransmitter tileEntity) {
		super(inventoryPlayer, tileEntity);
		// the Slot constructor takes the IInventory and the slot number in that
		// it binds to and the x-y coordinates it resides on-screen
		addSlotToContainer(new UCSlotCard(tileEntity, tile.itemCardSlot, 22, 42));
		addSlotToContainer(new UCSlotOutput(tileEntity, tile.itemOutputSlot, 138, 42));

		// commonly used vanilla code that adds the player's inventory
		bindPlayerInventory(8, 75);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		ItemStack itemstack = ItemStack.EMPTY;
		Slot slot = this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack itemstack1 = slot.getStack();
			itemstack = itemstack1.copy();

			if (index < 2) {
				if (!this.mergeItemStack(itemstack1, 2, 38, true)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.mergeItemStack(itemstack1, 0, 1, false)) {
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

		if (!Objects.equals(lastOwner, tile.blockOwner) || this.lastCoinSum != tile.coinSum
				|| this.lastrfLevel != tile.feLevel || this.lastPublicAccess != tile.publicAccess) {
			tile.updateTE();

			this.lastOwner = tile.blockOwner;
			this.lastCoinSum = tile.coinSum;
			this.lastrfLevel = tile.feLevel;
			this.lastPublicAccess = tile.publicAccess;
		}
	}
}
