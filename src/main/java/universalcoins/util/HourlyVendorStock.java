package universalcoins.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import universalcoins.UniversalCoins;
import universalcoins.tileentity.TileVendor;
import universalcoins.tileentity.TileVendorBlock;

public final class HourlyVendorStock {
    private static final long HOUR = 3_600_000L;
    private static final String ROTATION_TAG = "GG2NextVendorStockRotation";
    private static final String SIGNS_TAG = "GG2PendingVendorSigns";

    private long nextRotation;
    private int ticksUntilCheck;
    private boolean pendingSigns;
    private boolean updatingSigns;

    public void read(NBTTagCompound tag) {
        nextRotation = tag.getLong(ROTATION_TAG);
        pendingSigns = tag.getBoolean(SIGNS_TAG);
        ticksUntilCheck = 0;
    }

    public void write(NBTTagCompound tag) {
        if (nextRotation > 0) {
            tag.setLong(ROTATION_TAG, nextRotation);
        }
        if (pendingSigns) {
            tag.setBoolean(SIGNS_TAG, true);
        }
    }

    public void generated(TileVendor vendor) {
        nextRotation = System.currentTimeMillis() + HOUR;
        vendor.markDirty();
    }

    public void tick(TileVendor vendor) {
        if (eligible(vendor) && --ticksUntilCheck <= 0) {
            ticksUntilCheck = 40;
            poll(vendor, System.currentTimeMillis());
        }
    }

    public void refresh(TileVendor vendor) {
        if (eligible(vendor)) {
            poll(vendor, System.currentTimeMillis());
        }
    }

    public TileEntity signAt(TileVendor vendor, BlockPos pos) {
        World world = vendor.getWorld();
        if (updatingSigns && !world.isBlockLoaded(pos)) {
            pendingSigns = true;
            return null;
        }
        return world.getTileEntity(pos);
    }

    private boolean eligible(TileVendor vendor) {
        World world = vendor.getWorld();
        return world != null && !world.isRemote && !vendor.inUse && vendor.infiniteMode
                && vendor.sellMode && "none".equals(vendor.blockOwner)
                && (nextRotation > 0 || vendor instanceof TileVendorBlock);
    }

    private void poll(TileVendor vendor, long now) {
        if (nextRotation <= now || nextRotation - now > HOUR) {
            rotate(vendor, now);
        }
        if (pendingSigns && neighborsLoaded(vendor)) {
            updateSigns(vendor);
            vendor.markDirty();
        }
    }

    private void rotate(TileVendor vendor, long now) {
        Map<String, Integer> prices = UCItemPricer.rotationPrices();
        if (prices.isEmpty()) {
            return;
        }
        List<String> priced = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : prices.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) {
                priced.add(entry.getKey());
            }
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Collections.shuffle(priced, random);
        ItemStack previous = vendor.getSellItem();
        for (String key : priced) {
            ItemStack candidate = itemFromPriceKey(key);
            if (candidate.isEmpty() || ItemStack.areItemsEqual(previous, candidate)) {
                continue;
            }
            int price = UCItemPricer.getInstance().getItemPrice(candidate);
            int min = UniversalCoins.shopMinPrice;
            int max = UniversalCoins.shopMaxPrice;
            int multiplier = max > min ? random.nextInt(min, max) : min;
            long adjusted = (long) price * multiplier / 100;
            if (adjusted > 0 && adjusted < Integer.MAX_VALUE) {
                vendor.itemPrice = (int) adjusted;
                vendor.setSellItem(candidate);
                updateSigns(vendor);
                vendor.updateTE();
                break;
            }
        }
        nextRotation = now + HOUR;
        vendor.markDirty();
    }

    private static ItemStack itemFromPriceKey(String key) {
        int separator = key.lastIndexOf('.');
        if (separator <= key.indexOf(':') || key.indexOf(':') < 0 || key.startsWith("oredictionary:")) {
            return ItemStack.EMPTY;
        }
        try {
            int meta = Integer.parseInt(key.substring(separator + 1));
            if (meta < 0 || meta >= Short.MAX_VALUE) {
                return ItemStack.EMPTY;
            }
            ResourceLocation id = new ResourceLocation(key.substring(0, separator));
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item != null && id.equals(item.getRegistryName())) {
                return new ItemStack(item, 1, meta);
            }
        } catch (IllegalArgumentException invalid) {
            return ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    private static boolean neighborsLoaded(TileVendor vendor) {
        BlockPos pos = vendor.getPos();
        World world = vendor.getWorld();
        return world.isBlockLoaded(pos.add(1, -1, 0)) && world.isBlockLoaded(pos.add(-1, -1, 0))
                && world.isBlockLoaded(pos.add(0, -1, 1)) && world.isBlockLoaded(pos.add(0, -1, -1));
    }

    private void updateSigns(TileVendor vendor) {
        pendingSigns = false;
        updatingSigns = true;
        try {
            vendor.updateSigns();
        } finally {
            updatingSigns = false;
        }
    }
}
