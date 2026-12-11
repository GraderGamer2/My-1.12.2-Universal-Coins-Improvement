package universalcoins.container;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import universalcoins.tileentity.TileSafe;

public class ContainerSafe extends ContainerMachine<TileSafe> {
	private String lastOwner;
	private long lastAccountBalance;

	public ContainerSafe(InventoryPlayer inventoryPlayer, TileSafe tileEntity) {
		super(inventoryPlayer, tileEntity);
		// the Slot constructor takes the IInventory and the slot number in that
		// it binds to and the x-y coordinates it resides on-screen
		addSlotToContainer(new UCSlotCoinInput(tileEntity, tile.itemInputSlot, 27, 37));
		addSlotToContainer(new UCSlotOutput(tileEntity, tile.itemOutputSlot, 134, 37));

		// now that the slots are updated, fill the slots
		tile.fillOutputSlot();

		// commonly used vanilla code that adds the player's inventory
		bindPlayerInventory(8, 70);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		Slot slot = this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack stackInSlot = slot.getStack();
			ItemStack stackFromSlot = stackInSlot.copy();

			if (index < 2) {
				if (!this.mergeItemStack(stackInSlot, 2, 38, true)) {
					return ItemStack.EMPTY;
				} else {
					tile.coinsTaken(stackFromSlot);
				}
			} else if (!this.mergeItemStack(stackInSlot, 0, 1, false)) {
				return ItemStack.EMPTY;
			}
			tile.fillOutputSlot();
		}
		return ItemStack.EMPTY;
	}

	/**
	 * Looks for changes made in the container, sends them to every listener.
	 */
	public void detectAndSendChanges() {
		super.detectAndSendChanges();

		if (!Objects.equals(lastOwner, tile.blockOwner) || this.lastAccountBalance != tile.accountBalance) {
			tile.updateTE();
		}

		this.lastOwner = tile.blockOwner;
		this.lastAccountBalance = tile.accountBalance;

	}
}
