package universalcoins.util;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

public final class UniversalAccounts {
    private static final UniversalAccounts INSTANCE = new UniversalAccounts();

    private UniversalAccounts() {
    }

    public static UniversalAccounts getInstance() {
        return INSTANCE;
    }

    public long getAccountBalance(String accountNumber) {
        return accountNumber.isEmpty() ? -1 : balance(UCWorldData.getInstance().getData(), accountNumber);
    }

    public boolean debitAccount(String accountNumber, long amount, boolean simulate) {
        if (accountNumber.isEmpty() || amount < 0) {
            return false;
        }
        UCWorldData world = UCWorldData.getInstance();
        long balance = balance(world.getData(), accountNumber);
        if (balance < amount) {
            return false;
        }
        if (!simulate && amount != 0) {
            writeBalance(world, accountNumber, balance - amount);
        }
        return true;
    }

    public boolean creditAccount(String accountNumber, long amount, boolean simulate) {
        if (accountNumber.isEmpty() || amount < 0) {
            return false;
        }
        UCWorldData world = UCWorldData.getInstance();
        long balance = balance(world.getData(), accountNumber);
        if (balance < 0 || amount > Long.MAX_VALUE - balance) {
            return false;
        }
        if (!simulate && amount != 0) {
            writeBalance(world, accountNumber, balance + amount);
        }
        return true;
    }

    public String getPlayerAccount(String playerUID) {
        return UCWorldData.getInstance().getData().getString(playerUID);
    }

    public String getOrCreatePlayerAccount(String playerUID) {
        if (playerUID.isEmpty()) {
            return "";
        }
        UCWorldData world = UCWorldData.getInstance();
        String account = world.getData().getString(playerUID);
        return balance(world.getData(), account) >= 0 ? account : createAccount(world, playerUID, 0);
    }

    public boolean addPlayerAccount(String playerUID) {
        if (playerUID.isEmpty()) {
            return false;
        }
        UCWorldData world = UCWorldData.getInstance();
        if (balance(world.getData(), world.getData().getString(playerUID)) >= 0) {
            return false;
        }
        createAccount(world, playerUID, 0);
        return true;
    }

    public void transferPlayerAccount(String playerUID) {
        UCWorldData world = UCWorldData.getInstance();
        NBTTagCompound data = world.getData();
        String oldAccount = data.getString(playerUID);
        long balance = balance(data, oldAccount);
        if (balance >= 0) {
            createAccount(world, playerUID, balance);
            data.removeTag(oldAccount);
        }
    }

    private static String createAccount(UCWorldData world, String playerUID, long balance) {
        NBTTagCompound data = world.getData();
        String account;
        do {
            account = Integer.toString(ThreadLocalRandom.current().nextInt(11_111_111, 111_111_110));
        } while (data.hasKey(account));
        data.setString(playerUID, account);
        writeBalance(world, account, balance);
        return account;
    }

    private static long balance(NBTTagCompound data, String account) {
        return data.hasKey(account, Constants.NBT.TAG_ANY_NUMERIC) ? data.getLong(account) : -1;
    }

    private static void writeBalance(UCWorldData world, String account, long balance) {
        world.getData().setLong(account, balance);
        world.markDirty();
    }
}
