package se.puggan.factory.container;

import javax.annotation.Nonnull;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Forge item handler (hoppers and other mods): exposes the input slots (sorted, emptiest first) and the output
 * slot, from any side. Input slots only accept the item the recipe needs; only the output can be extracted.
 */
public class FactoryItemHandler implements IItemHandlerModifiable {
    private final FactoryEntity entity;
    private boolean dirty = true;
    private int[] availableSlots;

    public FactoryItemHandler(FactoryEntity entity) {
        this.entity = entity;
    }

    public void dirty() {
        dirty = true;
    }

    private void makeCache() {
        availableSlots = entity.getSortedInboxSlots(true, true);
        dirty = false;
    }

    private boolean validSlot(int slot) {
        if (dirty) {
            makeCache();
        }
        return slot >= 0 && slot < availableSlots.length;
    }

    @Override
    public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
        if (!isItemValid(slot, stack)) {
            return;
        }
        entity.setItem(availableSlots[slot], stack);
        entity.setChanged();
    }

    @Override
    public int getSlots() {
        if (dirty) {
            makeCache();
        }
        return availableSlots.length;
    }

    @Nonnull
    @Override
    public ItemStack getStackInSlot(int slot) {
        if (!validSlot(slot)) {
            return ItemStack.EMPTY;
        }
        return entity.getItem(availableSlots[slot]);
    }

    @Nonnull
    @Override
    public ItemStack insertItem(int slot, @Nonnull ItemStack inputStack, boolean simulate) {
        if (inputStack.isEmpty() || !isItemValid(slot, inputStack)) {
            return inputStack;
        }
        int realSlot = availableSlots[slot];
        ItemStack stackInSlot = entity.getItem(realSlot);
        int maxStackSize = inputStack.getMaxStackSize();
        int oldCount = stackInSlot.getCount();
        int maxInsertedCount = maxStackSize - oldCount;
        if (maxInsertedCount < 1) {
            return inputStack;
        }

        int suggestedCount = inputStack.getCount();
        ItemStack inputCopy = inputStack.copy();
        ItemStack leftOvers = ItemStack.EMPTY;
        if (maxInsertedCount < suggestedCount) {
            leftOvers = inputCopy.split(suggestedCount - maxInsertedCount);
        }
        if (!simulate) {
            if (oldCount > 0) {
                inputCopy.grow(oldCount);
            }
            entity.setItem(realSlot, inputCopy);
            entity.setChanged();
        }
        return leftOvers;
    }

    @Nonnull
    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!validSlot(slot) || amount < 1) {
            return ItemStack.EMPTY;
        }
        int realSlot = availableSlots[slot];
        if (realSlot != FactoryEntity.outputSlotIndex) {
            return ItemStack.EMPTY;
        }
        ItemStack stackInSlot = entity.getItem(realSlot);
        if (stackInSlot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (simulate) {
            ItemStack copy = stackInSlot.copy();
            if (copy.getCount() >= amount) {
                copy.setCount(amount);
            }
            return copy;
        }
        ItemStack extractedStack = entity.removeItem(realSlot, Math.min(stackInSlot.getCount(), amount));
        entity.setChanged();
        return extractedStack;
    }

    @Override
    public int getSlotLimit(int slot) {
        if (!validSlot(slot)) {
            return 0;
        }
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
        if (!validSlot(slot)) {
            return false;
        }
        return entity.isItemValidForSlot(availableSlots[slot], stack);
    }
}
