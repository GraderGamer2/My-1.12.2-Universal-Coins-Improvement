package universalcoins.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.util.math.BlockPos;
import universalcoins.tileentity.TileProtected;

public abstract class ContainerMachine<T extends TileProtected & IInventory> extends Container {
    protected final T tile;
    private final InventoryPlayer inventory;

    protected ContainerMachine(InventoryPlayer inventory, T tile) {
        this.inventory = inventory;
        this.tile = tile;
    }

    protected final void bindPlayerInventory(int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlotToContainer(new Slot(inventory, 9 + row * 9 + column, x + column * 18, y + row * 18));
            }
        }
        for (int slot = 0; slot < 9; slot++) {
            addSlotToContainer(new Slot(inventory, slot, x + slot * 18, y + 58));
        }
    }

    @Override
    public final boolean canInteractWith(EntityPlayer player) {
        return inventory.player == player && tile.getWorld() == player.world && !tile.isInvalid()
                && player.world.isBlockLoaded(tile.getPos()) && tile.isUsableByPlayer(player);
    }

    public final T machineAt(EntityPlayer player, BlockPos pos) {
        return tile.getPos().equals(pos) && canInteractWith(player) ? tile : null;
    }
}
