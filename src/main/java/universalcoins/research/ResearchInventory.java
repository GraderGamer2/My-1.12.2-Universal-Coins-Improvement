package universalcoins.research;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

final class ResearchInventory {
    private final InventoryPlayer inventory;
    private final List<ItemStack> slots;

    ResearchInventory(InventoryPlayer inventory) {
        this.inventory = inventory;
        slots = new ArrayList<>(inventory.mainInventory);
    }

    int size() {
        return slots.size();
    }

    ItemStack get(int slot) {
        return slots.get(slot);
    }

    void take(int slot, int count) {
        ItemStack stack = slots.get(slot);
        slots.set(slot, count == stack.getCount() ? ItemStack.EMPTY
                : ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - count));
    }

    boolean insert(ItemStack stack, long count) {
        int limit = Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize());
        if (limit < 1) {
            return false;
        }
        for (int i = 0; i < size() && count > 0; i++) {
            ItemStack present = get(i);
            if (!present.isEmpty() && present.getCount() < limit && ItemHandlerHelper.canItemStacksStack(present, stack)) {
                int placed = (int) Math.min(count, limit - present.getCount());
                slots.set(i, ItemHandlerHelper.copyStackWithSize(present, present.getCount() + placed));
                count -= placed;
            }
        }
        for (int i = 0; i < size() && count > 0; i++) {
            if (get(i).isEmpty()) {
                int placed = (int) Math.min(count, limit);
                slots.set(i, ItemHandlerHelper.copyStackWithSize(stack, placed));
                count -= placed;
            }
        }
        return count == 0;
    }

    void commit() {
        for (int i = 0; i < size(); i++) {
            if (get(i) != inventory.mainInventory.get(i)) {
                inventory.mainInventory.set(i, get(i));
            }
        }
        inventory.markDirty();
    }
}
