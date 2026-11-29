package se.puggan.factory.container.slot;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Slot is always locked, the item can not be changed by user
 */
public class LockedSlot extends Slot {
    public boolean enabled;

    public LockedSlot(Container inventory, int index, int xPosition, int yPosition, boolean enabled) {
        super(inventory, index, xPosition, yPosition);
        this.enabled = enabled;
    }

    @Override
    public boolean isActive() {
        return enabled;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player playerIn) {
        return false;
    }
}
