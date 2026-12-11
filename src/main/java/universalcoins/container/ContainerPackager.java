package universalcoins.container;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import universalcoins.tileentity.TilePackager;

public class ContainerPackager extends ContainerMachine<TilePackager> {

	private long lastCoinSum;
	private int lastPackageSize;
	private String lastPackageTarget = "";
	private boolean lastCardAvailable;
	private String lastCustomName;
	private boolean lastInUse = false;

	public ContainerPackager(InventoryPlayer inventoryPlayer, TilePackager tileEntity) {
		super(inventoryPlayer, tileEntity);

		// add package slots
		// we draw top to bottom instead of the typical left to right
		// this makes the slot hiding easier
		for (int i = 0; i < 4; i++) {
			for (int j = 0; j < 2; j++) {
				addSlotToContainer(new Slot(tile, tile.itemPackageSlot[i * 2 + j], 8 + i * 18, 22 + j * 18));
			}
		}

		addSlotToContainer(new UCSlotCard(tile, tile.itemCardSlot, 8, 73));
		addSlotToContainer(new UCSlotCoinInput(tile, tile.itemCoinSlot, 26, 73));
		addSlotToContainer(new UCSlotOutput(tile, tile.itemOutputSlot, 152, 73));
		addSlotToContainer(new UCSlotPackage(tile, tile.itemPackageInputSlot, Integer.MAX_VALUE, 26));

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

			if (index < 11) {
				if (!this.mergeItemStack(itemstack1, 11, 47, true)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.mergeItemStack(itemstack1, 4 - tile.packageSize * 2, 10, false)) {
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

		if (this.lastCoinSum != tile.coinSum || this.lastPackageSize != tile.packageSize
				|| this.lastCardAvailable != tile.cardAvailable || this.lastInUse != tile.inUse
				|| !Objects.equals(lastPackageTarget, tile.packageTarget)) {
			tile.updateTE();
		}

		this.lastCoinSum = tile.coinSum;
		this.lastPackageSize = tile.packageSize;
		this.lastPackageTarget = tile.packageTarget;
		this.lastCardAvailable = tile.cardAvailable;
		this.lastInUse = tile.inUse;

	}

	public void onContainerClosed(EntityPlayer player) {
		super.onContainerClosed(player);
		tile.inUseCleanup();
	}
}
