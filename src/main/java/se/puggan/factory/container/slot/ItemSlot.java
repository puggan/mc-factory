package se.puggan.factory.container.slot;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A slot for a specific item, No other items can be put here
 */
public class ItemSlot extends Slot {
    public Item lockedItem = null;
    public boolean enabled;

    public ItemSlot(Container inventoryIn, int index, int xPosition, int yPosition, boolean enabled) {
        super(inventoryIn, index, xPosition, yPosition);
        this.enabled = enabled;
    }

    @Override
    public boolean isActive() {
        return enabled;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return lockedItem != null && stack.getItem() == lockedItem;
    }

    public void lockItem(Slot slot) {
        lockItem(slot.getItem().getItem());
    }

    public void lockItem(ItemStack stack) {
        lockItem(stack.getItem());
    }

    public void lockItem(@Nullable Item item) {
        lockedItem = item;
        enabled = item != null;
    }
}
