package universalcoins.util;

public final class UniversalPower {
    private static final UniversalPower INSTANCE = new UniversalPower();
    private static final String POWER_TAG = "power";

    private UniversalPower() {
    }

    public static UniversalPower getInstance() {
        return INSTANCE;
    }

    public long getFeLevel() {
        return Math.max(0L, UCWorldData.getInstance().getData().getLong(POWER_TAG));
    }

    public long extractEnergy(int maxSend, boolean simulate) {
        if (maxSend <= 0) {
            return 0;
        }
        UCWorldData world = UCWorldData.getInstance();
        long stored = Math.max(0L, world.getData().getLong(POWER_TAG));
        long sent = Math.min(maxSend, stored);
        if (!simulate && sent > 0) {
            store(world, stored - sent);
        }
        return sent;
    }

    public long receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0) {
            return 0;
        }
        UCWorldData world = UCWorldData.getInstance();
        long stored = Math.max(0L, world.getData().getLong(POWER_TAG));
        long received = Math.min(maxReceive, Long.MAX_VALUE - stored);
        if (!simulate && received > 0) {
            store(world, stored + received);
        }
        return received;
    }

    private static void store(UCWorldData world, long power) {
        world.getData().setLong(POWER_TAG, power);
        world.markDirty();
    }
}
