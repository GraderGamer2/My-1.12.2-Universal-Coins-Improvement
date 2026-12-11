package universalcoins.tileentity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import universalcoins.UniversalCoins;
import universalcoins.item.ItemUCCard;
import universalcoins.net.ATMWithdrawalMessage;
import universalcoins.util.CoinUtils;
import universalcoins.util.UniversalAccounts;

public class TileATM extends TileProtected implements IInventory, ISidedInventory {
	private NonNullList<ItemStack> inventory = NonNullList.<ItemStack>withSize(2, ItemStack.EMPTY);
	public static final int itemCoinSlot = 0;
	public static final int itemCardSlot = 1;
	public String playerUID = "";
	public boolean depositCoins = false;
	public boolean withdrawCoins = false;
	public boolean accountError = false;
	public int coinWithdrawalAmount = 0;
	public String cardOwner = "";
	public String accountNumber = "none";
	public long accountBalance = 0;

	private String withdrawalAccount = "";

	public boolean openFor(EntityPlayer player) {
		String uuid = player.getPersistentID().toString();
		if (inUse || (!playerUID.isEmpty() && !playerUID.equals(uuid) && !isEmpty())) {
			return false;
		}
		settleWithdrawal();
		String account = UniversalAccounts.getInstance().getPlayerAccount(uuid);
		if (coinWithdrawalAmount > 0 && !withdrawalAccount.equals(account)) {
			return false;
		}
		playerName = player.getName();
		playerUID = uuid;
		inUse = true;
		accountError = false;
		readCard();
		fillCoinSlot();
		markDirty();
		return true;
	}

	public void inUseCleanup() {
		if (world.isRemote) {
			return;
		}
		settleWithdrawal();
		inUse = false;
		withdrawCoins = false;
		depositCoins = false;
		accountNumber = "none";
		accountBalance = 0;
		markDirty();
		updateTE();
	}

	private void settleWithdrawal() {
		if (coinWithdrawalAmount <= 0
				|| UniversalAccounts.getInstance().creditAccount(withdrawalAccount, coinWithdrawalAmount, false)) {
			coinWithdrawalAmount = 0;
			withdrawalAccount = "";
		}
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
		fillCoinSlot();
		markDirty();
		return removed;
	}

	@Override
	public void setInventorySlotContents(int slot, ItemStack stack) {
		inventory.set(slot, stack);
		if (world != null && !world.isRemote) {
			if (slot == itemCardSlot) {
				readCard();
			} else if (depositCoins) {
				deposit();
			}
		}
		markDirty();
	}

	private void deposit() {
		ItemStack stack = inventory.get(itemCoinSlot);
		int value = CoinUtils.getCoinValue(stack);
		if (value <= 0 || !authorized()) {
			return;
		}
		UniversalAccounts bank = UniversalAccounts.getInstance();
		long balance = bank.getAccountBalance(accountNumber);
		if (balance < 0) {
			return;
		}
		int count = (int) Math.min(stack.getCount(), (Long.MAX_VALUE - balance) / value);
		long amount = (long) count * value;
		if (count > 0 && bank.creditAccount(accountNumber, amount, false)) {
			stack.shrink(count);
			if (stack.isEmpty()) {
				inventory.set(itemCoinSlot, ItemStack.EMPTY);
			}
			accountBalance = balance + amount;
		}
	}

	private boolean authorized() {
		return !playerUID.isEmpty() && !accountNumber.isEmpty() && !"none".equals(accountNumber)
				&& accountNumber.equals(UniversalAccounts.getInstance().getPlayerAccount(playerUID));
	}

	private void readCard() {
		NBTTagCompound card = inventory.get(itemCardSlot).getTagCompound();
		accountNumber = card == null ? "none" : card.getString("Account");
		cardOwner = card == null ? "" : card.getString("Owner");
		long balance = UniversalAccounts.getInstance().getAccountBalance(accountNumber);
		accountBalance = card == null ? 0 : authorized() ? balance : Math.min(0, balance);
	}


	@Override
	public String getName() {
		return UniversalCoins.Blocks.atm.getLocalizedName();
	}

	@Override
	public boolean hasCustomName() {
		return false;
	}

	@Override
	public int getInventoryStackLimit() {
		return 64;
	}

	public void sendServerUpdatePacket(int withdrawalAmount) {
		UniversalCoins.snw.sendToServer(new ATMWithdrawalMessage(pos.getX(), pos.getY(), pos.getZ(), withdrawalAmount));
	}

	@Override
	public void readFromNBT(NBTTagCompound tag) {
		super.readFromNBT(tag);
		inventory.clear();
		NBTTagList items = tag.getTagList("Inventory", Constants.NBT.TAG_COMPOUND);
		for (int index = 0; index < items.tagCount(); index++) {
			NBTTagCompound item = items.getCompoundTagAt(index);
			int slot = item.getByte("Slot");
			if (slot >= 0 && slot < inventory.size()) {
				inventory.set(slot, new ItemStack(item));
			}
		}
		if ("none".equals(blockOwner) && !tag.getString("BlockOwner").isEmpty()) {
			blockOwner = tag.getString("BlockOwner");
		}
		playerUID = tag.getString("PlayerUID");
		depositCoins = tag.getBoolean("DepositCoins");
		withdrawCoins = tag.getBoolean("WithdrawCoins");
		accountError = tag.getBoolean("AccountError");
		coinWithdrawalAmount = Math.max(0, tag.getInteger("CoinWithdrawalAmount"));
		cardOwner = tag.getString("CardOwner");
		accountNumber = tag.hasKey("accountNumber") ? tag.getString("accountNumber") : "none";
		accountBalance = tag.getLong("accountBalance");
		withdrawalAccount = tag.getString("WithdrawalAccount");
		if (withdrawalAccount.isEmpty() && coinWithdrawalAmount > 0) {
			withdrawalAccount = !"none".equals(accountNumber) ? accountNumber
					: inventory.get(itemCardSlot).hasTagCompound()
						? inventory.get(itemCardSlot).getTagCompound().getString("Account") : "";
		}
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (!world.isRemote) {
			depositCoins = false;
			withdrawCoins = false;
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound tagCompound) {
		super.writeToNBT(tagCompound);
		NBTTagList itemList = new NBTTagList();
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack stack = inventory.get(i);
			if (!stack.isEmpty()) {
				NBTTagCompound tag = new NBTTagCompound();
				tag.setByte("Slot", (byte) i);
				stack.writeToNBT(tag);
				itemList.appendTag(tag);
			}
		}
		tagCompound.setTag("Inventory", itemList);
		tagCompound.setString("BlockOwner", blockOwner);
		tagCompound.setString("PlayerUID", playerUID);
		tagCompound.setBoolean("AccountError", accountError);
		tagCompound.setString("WithdrawalAccount", withdrawalAccount);
		tagCompound.setBoolean("DepositCoins", depositCoins);
		tagCompound.setBoolean("WithdrawCoins", withdrawCoins);
		tagCompound.setInteger("CoinWithdrawalAmount", coinWithdrawalAmount);
		tagCompound.setString("CardOwner", cardOwner);
		tagCompound.setString("accountNumber", accountNumber);
		tagCompound.setLong("accountBalance", accountBalance);

		return tagCompound;
	}

	@Override
	public boolean isItemValidForSlot(int var1, ItemStack var2) {
		return true;
	}

	public void onButtonPressed(int function) {
		if (world.isRemote || !inUse || function < 1 || function > 6) {
			return;
		}
		if (function != 4) {
			accountError = false;
		}
		depositCoins = false;
		switch (function) {
			case 1:
				issueCard(false);
				break;
			case 2:
				issueCard(true);
				break;
			case 3:
				depositCoins = authorized() && !withdrawCoins && coinWithdrawalAmount == 0;
				if (depositCoins) {
					deposit();
				}
				break;
			case 4:
				fillCoinSlot();
				break;
			case 5:
				accountNumber = UniversalAccounts.getInstance().getPlayerAccount(playerUID);
				if (accountNumber.isEmpty()) {
					accountNumber = "none";
				} else {
					cardOwner = playerUID;
				}
				accountBalance = UniversalAccounts.getInstance().getAccountBalance(accountNumber);
				break;
			case 6:
				NBTTagCompound card = inventory.get(itemCardSlot).getTagCompound();
				if (card == null || UniversalAccounts.getInstance().getAccountBalance(card.getString("Account")) < 0) {
					inventory.set(itemCardSlot, ItemStack.EMPTY);
					readCard();
				}
				break;
			default:
				break;
		}
		markDirty();
	}

	private void issueCard(boolean replaceAccount) {
		ItemStack oldCard = inventory.get(itemCardSlot);
		if (coinWithdrawalAmount > 0 || !oldCard.isEmpty() && !playerUID.equals(cardOwner)) {
			return;
		}
		UniversalAccounts bank = UniversalAccounts.getInstance();
		if (replaceAccount) {
			bank.transferPlayerAccount(playerUID);
			accountNumber = bank.getPlayerAccount(playerUID);
		} else {
			accountNumber = bank.getOrCreatePlayerAccount(playerUID);
		}
		if (accountNumber.isEmpty()) {
			return;
		}
		accountBalance = bank.getAccountBalance(accountNumber);
		ItemStack card = new ItemStack(!replaceAccount && accountBalance > 1_000_000
				? UniversalCoins.Items.ender_card : UniversalCoins.Items.uc_card);
		ItemUCCard.bind(card, playerName, playerUID, accountNumber);
		inventory.set(itemCardSlot, card);
		cardOwner = playerUID;
	}

	public void startCoinWithdrawal(int amount) {
		UniversalAccounts bank = UniversalAccounts.getInstance();
		accountError = world.isRemote || !inUse || !authorized() || amount <= 0
				|| coinWithdrawalAmount > 0 || !inventory.get(itemCoinSlot).isEmpty()
				|| !bank.debitAccount(accountNumber, amount, false);
		if (!accountError) {
			depositCoins = false;
			withdrawalAccount = accountNumber;
			coinWithdrawalAmount = amount;
			accountBalance = bank.getAccountBalance(accountNumber);
			fillCoinSlot();
		}
		markDirty();
	}

	public void fillCoinSlot() {
		if (world == null || world.isRemote || !inventory.get(itemCoinSlot).isEmpty()) {
			return;
		}
		if (coinWithdrawalAmount <= 0) {
			withdrawCoins = false;
			withdrawalAccount = "";
			return;
		}
		int tier = CoinUtils.largestTierWithin(coinWithdrawalAmount);
		int value = UniversalCoins.coinValues[tier];
		int count = Math.min(coinWithdrawalAmount / value, CoinUtils.item(tier).getItemStackLimit());
		inventory.set(itemCoinSlot, CoinUtils.stack(tier, count));
		coinWithdrawalAmount -= count * value;
		withdrawCoins = true;
		markDirty();
	}

	@Override
	public ITextComponent getDisplayName() {
		return new TextComponentString(UniversalCoins.Blocks.atm.getLocalizedName());
	}

	@Override
	public int[] getSlotsForFace(EnumFacing side) {
		return new int[0];
	}

	@Override
	public boolean canInsertItem(int index, ItemStack itemStackIn, EnumFacing direction) {
		return false;
	}

	@Override
	public boolean canExtractItem(int index, ItemStack stack, EnumFacing direction) {
		return false;
	}

	@Override
	public ItemStack removeStackFromSlot(int index) {
		ItemStack removed = ItemStackHelper.getAndRemove(inventory, index);
		markDirty();
		return removed;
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
	}

	@Override
	public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
		return oldState.getBlock() != newState.getBlock();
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

	public boolean isUsableByPlayer(EntityPlayer player) {
		if (this.world.getTileEntity(this.pos) != this || player == null) {
			return false;
		} else {
			return player.getDistanceSq((double) this.pos.getX() + 0.5D, (double) this.pos.getY() + 0.5D,
					(double) this.pos.getZ() + 0.5D) <= 64.0D;
		}
	}
}
