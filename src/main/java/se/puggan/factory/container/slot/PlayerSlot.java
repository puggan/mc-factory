package se.puggan.factory.container.slot;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

/**
 * A Wraper for Plauers inventory slots, so we can use instanceOf to check it its a player slot.
 */
public class PlayerSlot extends Slot {
    public PlayerSlot(Container inventoryIn, int index, int xPosition, int yPosition) {
        super(inventoryIn, index, xPosition, yPosition);
    }
}
