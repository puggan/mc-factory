package se.puggan.factory.container.slot;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Carries one possible result (when several recipes match the pattern) to the client. Never drawn or
 * clicked: it only exists so the menu syncs the item; the screen shows it in the choose list.
 */
public class ChoiceSlot extends Slot {
    public ChoiceSlot(Container container, int index) {
        super(container, index, -10000, -10000);
    }

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }
}
