package universalcoins.container;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import universalcoins.tileentity.TileATM;

public class ContainerATM extends ContainerMachine<TileATM> {
	private String lastPlayerName;
	private String lastPlayerUID;
	private boolean lastInUse;
	private boolean lastDepositCoins;
	private boolean lastWithdrawCoins;
	private boolean lastAccountError;
	private int lastCoinWithdrawalAmount;
	private String lastCardOwner;
	private String lastAccountNumber;
	private long lastAccountBalance;

	public ContainerATM(InventoryPlayer inventoryPlayer, TileATM tileEntity) {
		super(inventoryPlayer, tileEntity);
		// the Slot constructor takes the IInventory and the slot number in that
		// it binds to and the x-y coordinates it resides on-screen
		addSlotToContainer(new UCSlotCoinInput(tile, tile.itemCoinSlot, 172, 40));
		addSlotToContainer(new UCSlotCard(tile, tile.itemCardSlot, 172, 60));

		// commonly used vanilla code that adds the player's inventory
		bindPlayerInventory(18, 119);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		ItemStack itemstack = ItemStack.EMPTY;
		Slot slot = this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack itemstack1 = slot.getStack();
			itemstack = itemstack1.copy();

			if (index < 2) {
				if (!this.mergeItemStack(itemstack1, 2, 38, false)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.mergeItemStack(itemstack1, 0, 2, false)) { // endindex is not inclusive. set +1
				return ItemStack.EMPTY;
			}

			if (itemstack1.isEmpty()) {
				slot.putStack(ItemStack.EMPTY);
			} else {
				slot.onSlotChanged();
			}
			tile.fillCoinSlot();
		}
		return itemstack;
	}

	/**
	 * Looks for changes made in the container, sends them to every listener.
	 */
	public void detectAndSendChanges() {
		super.detectAndSendChanges();

		if (!Objects.equals(lastPlayerName, tile.playerName) || !Objects.equals(lastPlayerUID, tile.playerUID)
				|| this.lastInUse != tile.inUse || this.lastDepositCoins != tile.depositCoins
				|| this.lastWithdrawCoins != tile.withdrawCoins || this.lastAccountError != tile.accountError
				|| this.lastCoinWithdrawalAmount != tile.coinWithdrawalAmount
				|| !Objects.equals(lastCardOwner, tile.cardOwner) || !Objects.equals(lastAccountNumber, tile.accountNumber)
				|| this.lastAccountBalance != tile.accountBalance) {
			tile.updateTE();
		}

		this.lastPlayerName = tile.playerName;
		this.lastPlayerUID = tile.playerUID;
		this.lastInUse = tile.inUse;
		this.lastDepositCoins = tile.depositCoins;
		this.lastWithdrawCoins = tile.withdrawCoins;
		this.lastAccountError = tile.accountError;
		this.lastCoinWithdrawalAmount = tile.coinWithdrawalAmount;
		this.lastCardOwner = tile.cardOwner;
		this.lastAccountNumber = tile.accountNumber;
		this.lastAccountBalance = tile.accountBalance;

	}

	@Override
	public void onContainerClosed(EntityPlayer player) {
		super.onContainerClosed(player);
		if (!player.world.isRemote) {
			tile.inUseCleanup();
			clearContainer(player, player.world, tile);
		}
	}
}
