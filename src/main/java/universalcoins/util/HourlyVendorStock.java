package universalcoins.util;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import universalcoins.tileentity.TileVendor;
import universalcoins.tileentity.TileVendorBlock;
import universalcoins.util.UCItemPricer.VendorOffer;

public final class HourlyVendorStock {
    private static final long HOUR = 3_600_000L;
    private static final String ROTATION_TAG = "GG2NextVendorStockRotation";
    private static final String SIGNS_TAG = "GG2PendingVendorSigns";

    private long nextRotation;
    private int ticksUntilCheck;
    private boolean pendingSigns;
    private boolean validated;
    private boolean updatingSigns;

    public void read(NBTTagCompound tag) {
        nextRotation = tag.getLong(ROTATION_TAG);
        pendingSigns = tag.getBoolean(SIGNS_TAG);
        ticksUntilCheck = 0;
        validated = false;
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
        validated = true;
        updateSigns(vendor);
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
        UCItemPricer pricer = UCItemPricer.getInstance();
        ItemStack previous = vendor.getSellItem();
        boolean invalid = !validated && !pricer.isValidNpcStock(previous);
        validated = true;
        if (invalid || nextRotation <= now || nextRotation - now > HOUR) {
            VendorOffer offer = pricer.pickVendorOffer(ThreadLocalRandom.current(),
                    stack -> ItemStack.areItemsEqual(previous, stack));
            if (offer != null || invalid) {
                vendor.setSellItem(offer == null ? ItemStack.EMPTY : offer.stack);
                vendor.itemPrice = offer == null ? 0 : offer.price;
                vendor.updateVendor();
                updateSigns(vendor);
                vendor.updateTE();
            }
            nextRotation = now + HOUR;
            vendor.markDirty();
        }
        if (pendingSigns && neighborsLoaded(vendor)) {
            updateSigns(vendor);
            vendor.markDirty();
        }
    }

    private static boolean neighborsLoaded(TileVendor vendor) {
        BlockPos below = vendor.getPos().down();
        World world = vendor.getWorld();
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            if (!world.isBlockLoaded(below.offset(side))) {
                return false;
            }
        }
        return true;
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
