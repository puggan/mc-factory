package se.puggan.factory.container;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public class DummyContainer extends AbstractContainerMenu {
    protected DummyContainer() {
        super(MenuType.CRAFTING, 0);
    }

    @Override
    public boolean stillValid(Player playerIn) {
        return false;
    }

    @Override
    public void slotsChanged(Container inventoryIn) {
    }

    @Override
    public net.minecraft.world.item.ItemStack quickMoveStack(Player player, int slot) {
        return net.minecraft.world.item.ItemStack.EMPTY;
    }
}
