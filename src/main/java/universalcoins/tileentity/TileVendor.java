package universalcoins.tileentity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import universalcoins.UniversalCoins;
import universalcoins.gui.VendorBuyGUI;
import universalcoins.gui.VendorGUI;
import universalcoins.gui.VendorSellGUI;
import universalcoins.item.ItemEnderCard;
import universalcoins.net.UCButtonMessage;
import universalcoins.net.UCVendorServerMessage;
import universalcoins.util.CoinUtils;
import universalcoins.util.HourlyVendorStock;
import universalcoins.util.UniversalAccounts;

public class TileVendor extends TileProtected implements IInventory, ISidedInventory, ITickable {
	protected NonNullList<ItemStack> inventory = NonNullList.<ItemStack> withSize(17, ItemStack.EMPTY);
	// owner slots
	public static final int itemStorageSlot1 = 0;
	public static final int itemStorageSlot2 = 1;
	public static final int itemStorageSlot3 = 2;
	public static final int itemStorageSlot4 = 3;
	public static final int itemStorageSlot5 = 4;
	public static final int itemStorageSlot6 = 5;
	public static final int itemStorageSlot7 = 6;
	public static final int itemStorageSlot8 = 7;
	public static final int itemStorageSlot9 = 8;
	public static final int itemTradeSlot = 9;
	public static final int itemCardSlot = 10;
	// sale slots
	public static final int itemSellSlot = 11;
	public static final int itemOutputSlot = 12;
	public static final int itemCoinOutputSlot = 13;
	public static final int itemCoinInputSlot = 14;
	public static final int itemUserCoinInputSlot = 15;
	// card slot
	public static final int itemUserCardSlot = 16;

	public int coinSum = 0;
	public int userCoinSum = 0;
	public int itemPrice = 0;
	public boolean infiniteMode = false;
	public boolean sellMode = true;
	public boolean ooStockWarning = false;
	public boolean ooCoinsWarning = false;
	public boolean inventoryFullWarning = false;
	public boolean buyButtonActive = false;
	public boolean sellButtonActive = false;
	public boolean ironCoinBtnActive = false;
	public boolean goldCoinBtnActive = false;
	public boolean emeraldCoinBtnActive = false;
	public boolean diamondCoinBtnActive = false;
	public boolean obsidianCoinBtnActive = false;
	public boolean usellButtonActive = false;
	public boolean uironCoinBtnActive = false;
	public boolean ugoldCoinBtnActive = false;
	public boolean uemeraldCoinBtnActive = false;
	public boolean udiamondCoinBtnActive = false;
	public boolean uobsidianCoinBtnActive = false;
	public int textColor = 0x0;
	private int remoteX = 0;
	private int remoteY = 0;
	private int remoteZ = 0;

	public final HourlyVendorStock stock = new HourlyVendorStock();

	@Override
	public void update() {
		stock.tick(this);
	}

	public void updateVendor() {
		if (!world.isRemote) {
			if (ooStockWarning && !infiniteMode) {
				checkRemoteStorage();
			}
			activateRetrieveButtons();
			activateUserRetrieveButtons();
			activateBuyButton();
			activateSellButton();
		}
	}

	public void inUseCleanup() {
		if (world.isRemote)
			return;
		inUse = false;
		stock.refresh(this);
	}

	private void activateBuyButton() {
		buyButtonActive = sellMode && buyLotLimit() > 0;
	}

	private void activateSellButton() {
		int amount = sellMode ? 0 : sellItemLimit();
		sellButtonActive = amount > 0 && (itemPrice == 0 || saleValue(amount) > 0);
	}

	private void activateRetrieveButtons() {
		ironCoinBtnActive = canRetrieve(coinSum, 0);
		goldCoinBtnActive = canRetrieve(coinSum, 1);
		emeraldCoinBtnActive = canRetrieve(coinSum, 2);
		diamondCoinBtnActive = canRetrieve(coinSum, 3);
		obsidianCoinBtnActive = canRetrieve(coinSum, 4);
	}

	private void activateUserRetrieveButtons() {
		uironCoinBtnActive = canRetrieve(userCoinSum, 0);
		ugoldCoinBtnActive = canRetrieve(userCoinSum, 1);
		uemeraldCoinBtnActive = canRetrieve(userCoinSum, 2);
		udiamondCoinBtnActive = canRetrieve(userCoinSum, 3);
		uobsidianCoinBtnActive = canRetrieve(userCoinSum, 4);
	}

	private boolean canRetrieve(int balance, int tier) {
		ItemStack output = inventory.get(itemCoinOutputSlot);
		return balance >= UniversalCoins.coinValues[tier]
				&& (output.isEmpty() || output.getItem() == CoinUtils.item(tier)
						&& output.getCount() < output.getMaxStackSize());
	}

	public void onRetrieveButtonsPressed(int button, boolean shiftPressed) {
		boolean visitor = button >= VendorBuyGUI.idIronCoinBtn;
		int tier = button - (visitor ? VendorBuyGUI.idIronCoinBtn : VendorGUI.idIronCoinBtn);
		int balance = visitor ? userCoinSum : coinSum;
		if (tier < 0 || tier >= CoinUtils.TIERS || !canRetrieve(balance, tier)) {
			return;
		}

		ItemStack coin = CoinUtils.stack(tier, 1);
		int value = UniversalCoins.coinValues[tier];
		int count = shiftPressed
				? Math.min(balance / value, availableSpace(inventory.get(itemCoinOutputSlot), coin)) : 1;
		if (count > 0) {
			addToSlot(itemCoinOutputSlot, coin, count);
			if (visitor) {
				userCoinSum -= count * value;
			} else {
				coinSum -= count * value;
				updateCoinsForPurchase();
			}
			markDirty();
		}
	}

	public void onBuyPressed() {
		onBuyPressed(1);
	}

	public void onBuyMaxPressed() {
		onBuyPressed(buyLotLimit());
	}

	public void onBuyPressed(int requestedLots) {
		if (world.isRemote || !sellMode || requestedLots <= 0) {
			return;
		}
		ItemStack trade = getSellItem();
		int lots = Math.min(requestedLots, buyLotLimit());
		if (lots == 0 || !movePayment(true, (long) itemPrice * lots)) {
			return;
		}

		int count = trade.getCount() * lots;
		if (!infiniteMode) {
			int remaining = count;
			for (int slot = itemStorageSlot1; slot <= itemStorageSlot9 && remaining > 0; slot++) {
				ItemStack stored = inventory.get(slot);
				if (sameTradeItem(stored, trade)) {
					int taken = Math.min(remaining, stored.getCount());
					stored.shrink(taken);
					remaining -= taken;
					if (stored.isEmpty()) {
						inventory.set(slot, ItemStack.EMPTY);
					}
				}
			}
		}
		addToSlot(itemOutputSlot, trade, count);
		refreshInventory();
		markDirty();
	}

	private int buyLotLimit() {
		ItemStack trade = getSellItem();
		if (trade.isEmpty() || itemPrice < 0) {
			return 0;
		}
		int maxItems = availableSpace(inventory.get(itemOutputSlot), trade);
		if (!infiniteMode) {
			int stored = 0;
			for (int slot = itemStorageSlot1; slot <= itemStorageSlot9; slot++) {
				ItemStack stack = inventory.get(slot);
				if (sameTradeItem(stack, trade)) {
					stored += stack.getCount();
				}
			}
			maxItems = Math.min(maxItems, stored);
		}
		int lots = maxItems / trade.getCount();
		return lots == 0 || itemPrice == 0 ? lots : (int) Math.min(lots, paymentLimit(true) / itemPrice);
	}

	public void onSellPressed() {
		onSellPressed(1);
	}

	public void onSellMaxPressed() {
		onSellPressed(inventory.get(itemSellSlot).getCount());
	}

	public void onSellPressed(int requestedItems) {
		if (world.isRemote || sellMode || requestedItems <= 0) {
			return;
		}
		int amount = Math.min(requestedItems, sellItemLimit());
		if (amount == 0) {
			return;
		}
		long cost = saleValue(amount);
		if ((cost == 0 && itemPrice > 0) || !movePayment(false, cost)) {
			return;
		}

		ItemStack sold = inventory.get(itemSellSlot);
		if (!infiniteMode) {
			int remaining = amount;
			for (int slot = itemStorageSlot1; slot <= itemStorageSlot9 && remaining > 0; slot++) {
				int count = Math.min(remaining, availableSpace(inventory.get(slot), sold));
				if (count > 0) {
					addToSlot(slot, sold, count);
					remaining -= count;
				}
			}
		}
		sold.shrink(amount);
		if (sold.isEmpty()) {
			inventory.set(itemSellSlot, ItemStack.EMPTY);
		}
		updateCoinsForPurchase();
		refreshInventory();
		markDirty();
	}

	private int sellItemLimit() {
		ItemStack trade = getSellItem();
		ItemStack sale = inventory.get(itemSellSlot);
		if (itemPrice < 0 || !sameTradeItem(sale, trade)) {
			return 0;
		}
		int count = sale.getCount();
		if (!infiniteMode) {
			int space = 0;
			for (int slot = itemStorageSlot1; slot <= itemStorageSlot9; slot++) {
				space += availableSpace(inventory.get(slot), trade);
			}
			count = Math.min(count, space);
		}
		long budget = paymentLimit(false);
		if (saleValue(count) > budget) {
			count = (int) Math.min(count, ((budget + 1) * trade.getCount() - 1) / itemPrice);
		}
		return count;
	}

	private long saleValue(int itemCount) {
		return (long) itemPrice * itemCount / getSellItem().getCount();
	}

	private int availableSpace(ItemStack slot, ItemStack item) {
		int limit = Math.min(getInventoryStackLimit(), item.getMaxStackSize());
		if (slot.isEmpty()) {
			return limit;
		}
		return sameTradeItem(slot, item) ? Math.max(0, limit - slot.getCount()) : 0;
	}

	private void addToSlot(int slot, ItemStack trade, int amount) {
		ItemStack current = inventory.get(slot);
		if (current.isEmpty()) {
			ItemStack copy = trade.copy();
			copy.setCount(amount);
			inventory.set(slot, copy);
		} else {
			current.grow(amount);
		}
	}

	private static boolean sameTradeItem(ItemStack first, ItemStack second) {
		return !first.isEmpty() && !second.isEmpty() && ItemStack.areItemsEqual(first, second)
				&& ItemStack.areItemStackTagsEqual(first, second);
	}

	private long paymentLimit(boolean customerBuying) {
		int buyerCoins = customerBuying ? userCoinSum : coinSum;
		int sellerCoins = customerBuying ? coinSum : userCoinSum;
		long buyerBalance = customerBuying ? getUserAccountBalance() : getOwnerAccountBalance();
		UniversalAccounts bank = UniversalAccounts.getInstance();
		long sellerBalance = bank.getAccountBalance(enderAccount(customerBuying ? itemCardSlot : itemUserCardSlot));
		long funds = infiniteMode && !customerBuying ? Long.MAX_VALUE : Math.max(buyerCoins, buyerBalance);
		long capacity = infiniteMode && customerBuying ? Long.MAX_VALUE
				: Math.max(Integer.MAX_VALUE - sellerCoins, sellerBalance < 0 ? 0 : Long.MAX_VALUE - sellerBalance);
		return Math.min(funds, capacity);
	}

	private boolean movePayment(boolean customerBuying, long cost) {
		if (cost == 0) {
			return true;
		}
		int buyerCoins = customerBuying ? userCoinSum : coinSum;
		int sellerCoins = customerBuying ? coinSum : userCoinSum;
		boolean pays = customerBuying || !infiniteMode;
		boolean receives = !customerBuying || !infiniteMode;
		String debitAccount = cardAccount(customerBuying ? itemUserCardSlot : itemCardSlot);
		String creditAccount = enderAccount(customerBuying ? itemCardSlot : itemUserCardSlot);
		UniversalAccounts bank = UniversalAccounts.getInstance();
		boolean debitCard = pays && bank.debitAccount(debitAccount, cost, true);
		boolean creditCard = receives && bank.creditAccount(creditAccount, cost, true);
		if ((pays && !debitCard && cost > buyerCoins)
				|| (receives && !creditCard && cost > Integer.MAX_VALUE - sellerCoins)) {
			return false;
		}

		if (pays) {
			if (debitCard) {
				bank.debitAccount(debitAccount, cost, false);
			} else if (customerBuying) {
				userCoinSum -= (int) cost;
			} else {
				coinSum -= (int) cost;
			}
		}
		if (receives) {
			if (creditCard) {
				bank.creditAccount(creditAccount, cost, false);
			} else if (customerBuying) {
				coinSum += (int) cost;
			} else {
				userCoinSum += (int) cost;
			}
		}
		return true;
	}

	private String enderAccount(int slot) {
		return inventory.get(slot).getItem() instanceof ItemEnderCard ? cardAccount(slot) : "";
	}

	private String cardAccount(int slot) {
		NBTTagCompound tag = inventory.get(slot).getTagCompound();
		return tag == null ? "" : tag.getString("Account");
	}

	public void onModeButtonPressed() {
		sellMode ^= true;
		updateSigns();
	}

	public void checkSellingInventory() {
		for (int i = itemStorageSlot1; i <= itemStorageSlot9; i++) {
			if (sameTradeItem(inventory.get(i), getSellItem())) {
				if (ooStockWarning) {
					this.ooStockWarning = false;
					updateSigns();
				}
				return;
			}
		}
		if (!ooStockWarning) {
			this.ooStockWarning = true; // if we reach this point, we are OOS.
			updateSigns();
		}
	}

	public boolean hasInventorySpace() {
		if (!inventory.get(itemTradeSlot).isEmpty()) {
			for (int i = itemStorageSlot1; i <= itemStorageSlot9; i++) {
				if (availableSpace(inventory.get(i), getSellItem()) > 0) {
					if (inventoryFullWarning) {
						this.inventoryFullWarning = false;
						updateSigns();
					}
					return true;
				}
			}
			if (!inventoryFullWarning) {
				this.inventoryFullWarning = true; // if we reach this point, we
													// have no space left.
				updateSigns();
			}
			return false;
		} else
			return true;
	}

	public void updateCoinsForPurchase() {
		if (coinSum >= itemPrice || (!inventory.get(itemCardSlot).isEmpty() && getOwnerAccountBalance() >= itemPrice)) {
			this.ooCoinsWarning = false;
			updateSigns();
		} else {
			this.ooCoinsWarning = true;
			updateSigns();
		}
	}

	public ItemStack getSellItem() {
		return inventory.get(itemTradeSlot);
	}

	public void setSellItem(ItemStack stack) {
		inventory.set(itemTradeSlot, stack);
	}

	@Override
	public int getSizeInventory() {
		return inventory.size();
	}

	@Override
	public ItemStack getStackInSlot(int index) {
		return inventory.get(index);
	}

	@Override
	public ItemStack decrStackSize(int slot, int size) {
		ItemStack removed = ItemStackHelper.getAndSplit(inventory, slot, size);
		markDirty();
		refreshInventory();
		return removed;
	}

	// @Override
	public ItemStack getStackInSlotOnClosing(int index) {
		inUse = false;
		return removeStackFromSlot(index);
	}

	@Override
	public void setInventorySlotContents(int slot, ItemStack stack) {
		boolean coinSlot = slot == itemCoinInputSlot || slot == itemUserCoinInputSlot;
		if (!stack.isEmpty() && world != null && !world.isRemote && (!coinSlot || CoinUtils.getCoinValue(stack) > 0)) {
			setServerSlot(slot, stack);
		} else {
			inventory.set(slot, stack);
			refreshInventory();
		}
		markDirty();
	}

	private void refreshInventory() {
		if (world != null && !world.isRemote) {
			checkSellingInventory();
			hasInventorySpace();
			updateVendor();
		}
	}

	private void setServerSlot(int slot, ItemStack stack) {
		inventory.set(slot, stack);
		if (slot == itemCoinInputSlot || slot == itemUserCoinInputSlot) {
			boolean visitor = slot == itemUserCoinInputSlot;
			int value = CoinUtils.getCoinValue(stack);
			int balance = visitor ? userCoinSum : coinSum;
			String account = enderAccount(visitor ? itemUserCardSlot : itemCardSlot);
			UniversalAccounts bank = UniversalAccounts.getInstance();
			long accountBalance = bank.getAccountBalance(account);
			int toBank = accountBalance < 0 ? 0
					: (int) Math.min(stack.getCount(), (Long.MAX_VALUE - accountBalance) / value);
			if (toBank > 0 && bank.creditAccount(account, (long) toBank * value, false)) {
				stack.shrink(toBank);
			}
			int toMachine = Math.min(stack.getCount(), (Integer.MAX_VALUE - balance) / value);
			if (visitor) {
				userCoinSum += toMachine * value;
			} else {
				coinSum += toMachine * value;
				updateCoinsForPurchase();
			}
			stack.shrink(toMachine);
			if (stack.isEmpty()) {
				inventory.set(slot, ItemStack.EMPTY);
			}
		} else if (slot == itemCardSlot) {
			updateCoinsForPurchase();
		} else if (slot == itemUserCardSlot && userCoinSum > 0
				&& UniversalAccounts.getInstance().creditAccount(enderAccount(slot), userCoinSum, false)) {
			userCoinSum = 0;
		}
		refreshInventory();
	}

	public String getName() {
		return UniversalCoins.Blocks.vendor_block.getLocalizedName();
	}

	@Override
	public boolean hasCustomName() {
		return false;
	}

	@Override
	public int getInventoryStackLimit() {
		return 64;
	}

	@Override
	public boolean isItemValidForSlot(int slot, ItemStack stack) {
		return slot != itemTradeSlot;
	}

	public void sendServerUpdateMessage() {
		UniversalCoins.snw.sendToServer(
				new UCVendorServerMessage(pos.getX(), pos.getY(), pos.getZ(), itemPrice, blockOwner, infiniteMode));
	}

	@Override
	public void readFromNBT(NBTTagCompound tagCompound) {
		super.readFromNBT(tagCompound);
		this.inventory = NonNullList.<ItemStack> withSize(this.getSizeInventory(), ItemStack.EMPTY);
		ItemStackHelper.loadAllItems(tagCompound, this.inventory);
		coinSum = Math.max(0, tagCompound.getInteger("CoinSum"));
		userCoinSum = Math.max(0, tagCompound.getInteger("UserCoinSum"));
		itemPrice = Math.max(0, tagCompound.getInteger("ItemPrice"));
		infiniteMode = tagCompound.getBoolean("Infinite");
		sellMode = tagCompound.getBoolean("Mode");
		ooStockWarning = tagCompound.getBoolean("OutOfStock");
		ooCoinsWarning = tagCompound.getBoolean("OutOfCoins");
		inventoryFullWarning = tagCompound.getBoolean("InventoryFull");
		buyButtonActive = tagCompound.getBoolean("BuyButtonActive");
		sellButtonActive = tagCompound.getBoolean("SellButtonActive");
		ironCoinBtnActive = tagCompound.getBoolean("ironCoinBtnActive");
		goldCoinBtnActive = tagCompound.getBoolean("goldCoinBtnActive");
		emeraldCoinBtnActive = tagCompound.getBoolean("emeraldCoinBtnActive");
		diamondCoinBtnActive = tagCompound.getBoolean("diamondCoinBtnActive");
		obsidianCoinBtnActive = tagCompound.getBoolean("obsidianCoinBtnActive");
		uironCoinBtnActive = tagCompound.getBoolean("uironCoinBtnActive");
		ugoldCoinBtnActive = tagCompound.getBoolean("ugoldCoinBtnActive");
		uemeraldCoinBtnActive = tagCompound.getBoolean("uemeraldCoinBtnActive");
		udiamondCoinBtnActive = tagCompound.getBoolean("udiamondCoinBtnActive");
		uobsidianCoinBtnActive = tagCompound.getBoolean("uobsidianCoinBtnActive");
		textColor = tagCompound.getInteger("TextColor");
		remoteX = tagCompound.getInteger("remoteX");
		remoteY = tagCompound.getInteger("remoteY");
		remoteZ = tagCompound.getInteger("remoteZ");
		stock.read(tagCompound);
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound tagCompound) {
		super.writeToNBT(tagCompound);
		ItemStackHelper.saveAllItems(tagCompound, this.inventory);
		tagCompound.setInteger("CoinSum", coinSum);
		tagCompound.setInteger("UserCoinSum", userCoinSum);
		tagCompound.setInteger("ItemPrice", itemPrice);
		tagCompound.setBoolean("Infinite", infiniteMode);
		tagCompound.setBoolean("Mode", sellMode);
		tagCompound.setBoolean("OutOfStock", ooStockWarning);
		tagCompound.setBoolean("OutOfCoins", ooCoinsWarning);
		tagCompound.setBoolean("InventoryFull", inventoryFullWarning);
		tagCompound.setBoolean("BuyButtonActive", buyButtonActive);
		tagCompound.setBoolean("SellButtonActive", sellButtonActive);
		tagCompound.setBoolean("ironCoinBtnActive", ironCoinBtnActive);
		tagCompound.setBoolean("goldCoinBtnActive", goldCoinBtnActive);
		tagCompound.setBoolean("emeraldCoinBtnActive", emeraldCoinBtnActive);
		tagCompound.setBoolean("diamondCoinBtnActive", diamondCoinBtnActive);
		tagCompound.setBoolean("obsidianCoinBtnActive", obsidianCoinBtnActive);
		tagCompound.setBoolean("uironCoinBtnActive", uironCoinBtnActive);
		tagCompound.setBoolean("ugoldCoinBtnActive", ugoldCoinBtnActive);
		tagCompound.setBoolean("uemeraldCoinBtnActive", uemeraldCoinBtnActive);
		tagCompound.setBoolean("udiamondCoinBtnActive", udiamondCoinBtnActive);
		tagCompound.setBoolean("uobsidianCoinBtnActive", uobsidianCoinBtnActive);
		tagCompound.setInteger("TextColor", textColor);
		tagCompound.setInteger("remoteX", remoteX);
		tagCompound.setInteger("remoteY", remoteY);
		tagCompound.setInteger("remoteZ", remoteZ);
		stock.write(tagCompound);
		return tagCompound;
	}

	public void updateSigns() {
	}

	@Override
	public int[] getSlotsForFace(EnumFacing side) {
		return new int[] { 0, 1, 2, 3, 4, 5, 6, 7, 8, 11 };
	}

	@Override
	public boolean canInsertItem(int index, ItemStack itemStackIn, EnumFacing direction) {
		// put everything in the item storage slots
		if (index >= itemStorageSlot1 && index <= itemStorageSlot9) {
			return true;
		} else {
			return false;
		}
	}

	@Override
	public boolean canExtractItem(int index, ItemStack stack, EnumFacing direction) {
		// allow pulling items from output slot only
		if (index == itemCoinOutputSlot) {
			return true;
		} else {
			return false;
		}
	}

	public void setRemoteStorage(int[] storageLocation) {
		remoteX = storageLocation[0];
		remoteY = storageLocation[1];
		remoteZ = storageLocation[2];
	}

	public void checkRemoteStorage() {
		ItemStack trade = getSellItem();
		if (trade.isEmpty() || (remoteX == 0 && remoteY == 0 && remoteZ == 0)) {
			return;
		}
		BlockPos remote = new BlockPos(remoteX, remoteY, remoteZ);
		if (!world.isBlockLoaded(remote)) {
			return;
		}
		TileEntity tile = world.getTileEntity(remote);
		if (!(tile instanceof TileEntityChest)) {
			return;
		}
		TileEntityChest chest = (TileEntityChest) tile;
		int nextSlot = itemStorageSlot1;
		boolean changed = false;
		for (int source = 0; source < chest.getSizeInventory(); source++) {
			ItemStack stack = chest.getStackInSlot(source);
			if (!sameTradeItem(stack, trade)) {
				continue;
			}
			while (nextSlot <= itemStorageSlot9 && !inventory.get(nextSlot).isEmpty()) {
				nextSlot++;
			}
			if (nextSlot > itemStorageSlot9) {
				break;
			}
			inventory.set(nextSlot, stack);
			chest.setInventorySlotContents(source, ItemStack.EMPTY);
			changed = true;
		}
		if (changed) {
			checkSellingInventory();
			markDirty();
		}
	}

	public long getUserAccountBalance() {
		return accountBalance(itemUserCardSlot);
	}

	public long getOwnerAccountBalance() {
		return accountBalance(itemCardSlot);
	}

	private long accountBalance(int slot) {
		String account = cardAccount(slot);
		return world.isRemote || account.isEmpty() ? -1 : UniversalAccounts.getInstance().getAccountBalance(account);
	}

	public boolean canUseWrench(EntityPlayer player) {
		return player.getHeldItemMainhand().getItem() == UniversalCoins.Items.vendor_wrench
				&& (player.capabilities.isCreativeMode || player.getName().equals(blockOwner));
	}

	public void onButtonPressed(int buttonId, boolean shiftPressed) {
		if (buttonId == VendorGUI.idModeButton) {
			onModeButtonPressed();
		} else if (buttonId >= VendorGUI.idIronCoinBtn && buttonId <= VendorGUI.idObsidianCoinBtn) {
			onRetrieveButtonsPressed(buttonId, shiftPressed);
		} else if (buttonId == VendorGUI.idtcmButton) {
			if (textColor > 0)
				textColor--;
		} else if (buttonId == VendorGUI.idtcpButton) {
			if (textColor < 15)
				textColor++;
		} else if (buttonId == VendorBuyGUI.idSellButton) {
			if (shiftPressed) {
				onSellMaxPressed();
			} else {
				onSellPressed();
			}
		} else if (buttonId == VendorSellGUI.idBuyButton) {
			if (shiftPressed) {
				onBuyMaxPressed();
			} else {
				onBuyPressed();
			}
		} else if (buttonId >= VendorBuyGUI.idIronCoinBtn && buttonId <= VendorBuyGUI.idObsidianCoinBtn) {
			onRetrieveButtonsPressed(buttonId, shiftPressed);
		}
		updateVendor();
		if (buttonId == VendorGUI.idtcmButton || buttonId == VendorGUI.idtcpButton) {
			updateSigns();
		}
		markDirty();
	}

	@Override
	public ITextComponent getDisplayName() {
		return new TextComponentString(UniversalCoins.Blocks.vendor_block.getLocalizedName());
	}

	@Override
	public void openInventory(EntityPlayer player) {
	}

	@Override
	public void closeInventory(EntityPlayer player) {
	}

	@Override
	public int getField(int id) {
		return 0;
	}

	@Override
	public void setField(int id, int value) {

	}

	@Override
	public int getFieldCount() {
		return 0;
	}

	@Override
	public void clear() {
		inventory.clear();
		markDirty();
		refreshInventory();
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack item : inventory) {
			if (!item.isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack removeStackFromSlot(int index) {
		ItemStack removed = ItemStackHelper.getAndRemove(inventory, index);
		markDirty();
		refreshInventory();
		return removed;
	}
	
	public boolean isUsableByPlayer(EntityPlayer player) {
		if (this.world.getTileEntity(this.pos) != this || player == null) {
			return false;
		} else {
			return player.getDistanceSq((double) this.pos.getX() + 0.5D, (double) this.pos.getY() + 0.5D,
					(double) this.pos.getZ() + 0.5D) <= 64.0D;
		}
	}
}
