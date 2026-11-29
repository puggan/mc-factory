package se.puggan.factory.container.slot;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A lockable ItemSlot with max stack-size of 1
 */
public class ReceiptSlot extends Slot {
    public boolean locked;

    public ReceiptSlot(Container inventoryIn, int index, int xPosition, int yPosition, boolean locked) {
        super(inventoryIn, index, xPosition, yPosition);
        this.locked = locked;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !locked;
    }

    @Override
    public boolean mayPickup(Player playerIn) {
        return !locked;
    }

    @Override
    public boolean isActive() {
        return !locked || hasItem();
    }

}
