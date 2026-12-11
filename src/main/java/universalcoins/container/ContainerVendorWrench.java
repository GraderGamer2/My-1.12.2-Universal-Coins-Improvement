package universalcoins.container;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import universalcoins.tileentity.TileVendor;

public class ContainerVendorWrench extends ContainerMachine<TileVendor> {
    private String lastOwner;
    private boolean lastInfinite;

    public ContainerVendorWrench(InventoryPlayer inventory, TileVendor vendor) {
        super(inventory, vendor);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!Objects.equals(lastOwner, tile.blockOwner) || lastInfinite != tile.infiniteMode) {
            tile.updateTE();
        }
        lastOwner = tile.blockOwner;
        lastInfinite = tile.infiniteMode;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        tile.inUseCleanup();
    }
}
