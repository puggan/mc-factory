package se.puggan.factory.container.slot;

import net.minecraft.world.Container;

/**
 * A slot that automaticly hides it selfs when empty
 */
public class HiddenSlot extends LockedSlot {
    private final int slotIndex;

    public HiddenSlot(Container inventory, int index, int xPosition, int yPosition) {
        super(inventory, index, xPosition, yPosition, !inventory.getItem(index).isEmpty());
        slotIndex = index;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        enabled = !container.getItem(slotIndex).isEmpty();
    }
}
