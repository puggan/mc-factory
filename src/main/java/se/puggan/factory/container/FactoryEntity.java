package se.puggan.factory.container;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.RecipeCraftingHolder;
import net.minecraft.world.inventory.StackedContentsCompatible;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.util.IntPair;

// implements ISidedInventory
public class FactoryEntity extends RandomizableContainerBlockEntity implements RecipeCraftingHolder, StackedContentsCompatible, WorldlyContainer {
    public static final int resultSlotIndex = 9;
    public static final int outputSlotIndex = 19;
    public final int SIZE = 20;
    private NonNullList<ItemStack> content = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private RecipeHolder<CraftingRecipe> recipe;
    private int timer;
    private boolean valid;
    private boolean accept;
    private final FactoryItemHandler itemHandler = new FactoryItemHandler(this);
    private LazyOptional<IItemHandler> itemHandlerOptional = LazyOptional.of(() -> itemHandler);
    /** All recipes the pattern matches (server side), vanilla's first match first. */
    private List<RecipeHolder<CraftingRecipe>> choices = List.of();
    /** The recipe the player chose (choose button or recipe book), used while the pattern matches it. */
    @Nullable
    private ResourceLocation chosenKey;
    public static final int MAX_CHOICES = 8;

    public FactoryEntity(BlockPos pos, BlockState state) {
        super(Factory.BLOCK_ENTITY.get(), pos, state);
    }

    @Nonnull
    @Override
    protected NonNullList<ItemStack> getItems() {
        return content;
    }

    @Override
    protected void setItems(@Nonnull NonNullList<ItemStack> newContent) {
        content = newContent;
        itemHandler.dirty();
    }

    @Override
    protected Component getDefaultName() {
        return FactoryBlock.menuTitle;
    }

    @Override
    public AbstractContainerMenu createMenu(
            int windowId,
            @Nullable Inventory playerInventory
    ) {
        return new FactoryContainer(windowId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registryLookup) {
        super.saveAdditional(compound, registryLookup);
        ContainerHelper.saveAllItems(compound, content, registryLookup);
        if (chosenKey != null) {
            compound.putString("ChosenRecipe", chosenKey.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registryLookup) {
        super.loadAdditional(compound, registryLookup);
        content = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(compound, content, registryLookup);
        itemHandler.dirty();
        String chosen = compound.getString("ChosenRecipe");
        chosenKey = chosen.isEmpty() ? null : ResourceLocation.tryParse(chosen);
    }

    public boolean getState(BooleanProperty bp) {
        if (level == null) {
            Factory.LOGGER.warn("Failed to load state " + bp.getName() + ", no world");
            return false;
        }
        return level.getBlockState(worldPosition).getValue(bp);
    }

    public void setState(BooleanProperty bp, boolean value) {
        if (level == null) {
            return;
        }
        BlockState oldState = level.getBlockState(worldPosition);
        BlockState newState = oldState.setValue(bp, value);
        level.setBlock(worldPosition, newState, 3);
    }

    public void stateOpen(boolean value) {
        setState(FactoryBlock.openProperty, value);
    }

    public void stateEnabled(boolean value) {
        setState(FactoryBlock.enabledProperty, value);
        itemHandler.dirty();
    }

    public void stateLoaded(boolean value) {
        setState(FactoryBlock.loadedProperty, value);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    public static void serverTick(Level world, BlockPos pos, BlockState state, FactoryEntity blockEntity) {
        blockEntity._serverTick();
    }

    public void _serverTick() {
        if (level == null || level.isClientSide) {
            return;
        }

        timer++;
        // 1s = 20 ticks = 10 redstone ticks, 8 ticks matches hopper cooldown
        int timerGoal = valid ? 8 : 20;
        if (timer < timerGoal) {
            return;
        }

        timer -= timerGoal;
        valid = validateCrafting();

        if (valid) {
            valid = craftingOutput();
        } else if (accept) {
            doRebalance();
        }
    }

    private void doRebalance() {
        int fromIndex = 0, toIndex = 0, goalAmount = 0;

        // Make a map of slots and count per item
        TreeMap<String, TreeSet<IntPair>> map = new TreeMap<>();
        for (int recipeSlotIndex = 0; recipeSlotIndex < 9; recipeSlotIndex++) {
            int inputSlotIndex = recipeSlotIndex + 10;
            int count = 0;
            ItemStack recipeStack = content.get(recipeSlotIndex);
            if(recipeStack.isEmpty()) {
                continue;
            }
            Item recipeItem = recipeStack.getItem();
            ItemStack inputStack = content.get(inputSlotIndex);
            if(inputStack.getItem() != recipeItem) {
                 if(!inputStack.isEmpty()) {
                     continue;
                 }
            } else {
                count = inputStack.getCount();
            }
            String recipeItemKey = recipeItem.toString();
            if(map.containsKey(recipeItemKey)) {
                map.get(recipeItemKey).add(new IntPair(inputSlotIndex, count));
            } else {
                TreeSet<IntPair> list = new TreeSet<>();
                list.add(new IntPair(inputSlotIndex, count));
                map.put(recipeItemKey, list);
            }
        }

        // Find out what item to move, and make sure we have enough items
        for(TreeSet<IntPair> list : map.values()) {
            // Only one slot for this item
            int slotCount = list.size();
            if(slotCount < 2) {
                // The only slot for this item is empty, abort
                if(list.first().b < 1) {
                    return;
                }
            }
            // if the first slot in the sorted list is non empty, all slots are none empty, skip
            if(list.first().b > 0) {
                continue;
            }
            // Count the total count
            int sum = 0;
            for(IntPair p : list) {
                sum += p.b;
            }
            // If less items then slots, abort
            if(sum < slotCount) {
                return;
            }
            if(goalAmount > 0) {
                continue;
            }
            goalAmount = sum / slotCount;
            toIndex = list.first().a;
            fromIndex = list.last().a;
        }
        if(goalAmount < 1 || fromIndex == toIndex) {
            return;
        }
        if(!content.get(toIndex).isEmpty()) {
            return;
        }
        ItemStack fromStack = content.get(fromIndex);
        int moveCount = fromStack.getCount() - goalAmount;
        if(moveCount < 0) {
            return;
        }
        if(moveCount > goalAmount) {
            moveCount = goalAmount;
        }

        ItemStack toStack = fromStack.split(moveCount);
        setItem(toIndex, toStack);
    }

    /** A recipe is set: the pattern makes something (the result preview is shown). */
    public boolean hasRecipe() {
        return getBlockState().getValue(FactoryBlock.loadedProperty) && !content.get(resultSlotIndex).isEmpty();
    }

    /**
     * For block info mods: no recipe, disabled, output full, input empty or producing (checked in that
     * order, the same rules as validateCrafting() and craftingOutput()).
     */
    public FactoryStatus getStatus() {
        if (!hasRecipe()) {
            return FactoryStatus.of(FactoryStatus.State.NO_RECIPE);
        }
        if (!getBlockState().getValue(FactoryBlock.enabledProperty)) {
            return FactoryStatus.of(FactoryStatus.State.DISABLED);
        }
        ItemStack result = content.get(resultSlotIndex);
        ItemStack output = content.get(outputSlotIndex);
        if (!output.isEmpty() && (!output.isStackable()
                || !ItemStack.isSameItemSameComponents(output, result)
                || output.getCount() + result.getCount() > output.getMaxStackSize())) {
            return new FactoryStatus(FactoryStatus.State.OUTPUT_FULL, output.copyWithCount(1), result.copyWithCount(1));
        }
        for (int i = 0; i < 9; i++) {
            ItemStack template = content.get(i);
            if (!template.isEmpty() && content.get(i + 10).isEmpty()) {
                return new FactoryStatus(FactoryStatus.State.INPUT_EMPTY, template.copyWithCount(1), result.copyWithCount(1));
            }
        }
        return new FactoryStatus(FactoryStatus.State.PRODUCING, result.copyWithCount(1), result.copyWithCount(1));
    }

    private boolean validateCrafting() {
        if (level == null || level.isClientSide) {
            accept = false;
            return false;
        }

        BlockState blockState = level.getBlockState(worldPosition);
        if (!blockState.getValue(FactoryBlock.loadedProperty)) {
            accept = false;
            return false;
        }
        if (!blockState.getValue(FactoryBlock.enabledProperty)) {
            accept = false;
            return false;
        }

        // Recipes whose result depends on the input (not plain shaped/shapeless), e.g. firework rockets,
        // need the template result recalculated
        boolean forceUpdate = false;
        if (recipe == null) {
            recipe = calculateRecipe();
            if (recipe == null) {
                accept = false;
                return false;
            }
            forceUpdate = true;
        } else if (!(recipe.value() instanceof ShapelessRecipe) && !(recipe.value() instanceof ShapedRecipe)) {
            forceUpdate = true;
        }

        NonNullList<ItemStack> ci = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) {
            ci.set(i, content.get(i));
        }

        if (!recipe.value().matches(CraftingInput.of(3, 3, ci), level)) {
            recipe = null;
            accept = false;
            return false;
        }

        accept = true;
        if (forceUpdate) {
            setItem(resultSlotIndex, recipe.value().assemble(CraftingInput.of(3, 3, ci), level.registryAccess()));
        }

        for (int i = 0; i < 9; i++) {
            ItemStack templateStack = content.get(i);
            ItemStack inputStack = content.get(i + 10);
            if (templateStack.isEmpty() != inputStack.isEmpty()) {
                return false;
            }
            ci.set(i, inputStack);
        }

        return recipe.value().matches(CraftingInput.of(3, 3, ci), level);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setRecipeUsed(@Nullable RecipeHolder<?> newRecipe) {
        boolean loaded = newRecipe != null && newRecipe.value() instanceof CraftingRecipe;
        recipe = loaded ? (RecipeHolder<CraftingRecipe>) newRecipe : null;
        if (level == null || level.isClientSide) {
            return;
        }
        stateLoaded(loaded);
        if (recipe == null) {
            setItem(resultSlotIndex, ItemStack.EMPTY);
        } else {
            templateOutput();
        }
    }

    /**
     * Show what the recipe crafts from the template items, using the real crafting result (with NBT),
     * not the recipe's fixed output.
     */
    public void templateOutput() {
        NonNullList<ItemStack> ci = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = content.get(i);
            Item item = stack.getItem();
            if (item == null || item == Items.AIR) {
                ci.set(i, ItemStack.EMPTY);
            } else if (stack.getCount() < 1) {
                ci.set(i, new ItemStack(item, 64));
            } else {
                ci.set(i, stack);
            }
        }

        if (!recipe.value().matches(CraftingInput.of(3, 3, ci), level)) {
            setRecipeUsed(null);
            return;
        }

        setItem(resultSlotIndex, recipe.value().assemble(CraftingInput.of(3, 3, ci), level.registryAccess()));
    }

    /**
     * Craft one result from the input slots into the output slot.
     */
    public boolean craftingOutput() {
        NonNullList<ItemStack> ci = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) {
            ci.set(i, content.get(10 + i));
        }

        if (!recipe.value().matches(CraftingInput.of(3, 3, ci), level)) {
            return false;
        }

        ItemStack crafted = recipe.value().assemble(CraftingInput.of(3, 3, ci), level.registryAccess());
        ItemStack outputStack = getItem(outputSlotIndex);
        if (outputStack.isEmpty()) {
            setItem(outputSlotIndex, crafted);
        } else {
            if (!outputStack.isStackable()) {
                return false;
            }
            if (!ItemStack.isSameItemSameComponents(outputStack, crafted)) {
                return false;
            }
            if (outputStack.getMaxStackSize() < outputStack.getCount() + crafted.getCount()) {
                return false;
            }
            outputStack.grow(crafted.getCount());
        }

        for (int i = 0; i < 9; i++) {
            ItemStack stack = content.get(10 + i);
            Item item = stack.getItem();
            if (item != null && item != Items.AIR) {
                stack.shrink(1);
            }
        }
        return true;
    }

    @Nullable
    @Override
    public RecipeHolder<CraftingRecipe> getRecipeUsed() {
        return recipe;
    }

    /**
     * Finds the recipe for the pattern: the current one while it still matches, otherwise the player's
     * chosen recipe if it matches, otherwise vanilla's first match. All matches are kept in choices.
     */
    @Nullable
    public RecipeHolder<CraftingRecipe> calculateRecipe() {
        if (level == null) {
            return null;
        }

        CraftingInput ci = craftingInput();
        if (level instanceof ServerLevel serverLevel) {
            choices = findChoices(serverLevel, ci);
        }
        if (recipe != null && recipe.value().matches(ci, level)) {
            if (!level.isClientSide) {
                setRecipeUsed(recipe);
            }
            return recipe;
        }

        if (level.isClientSide) {
            return null;
        }

        if (choices.isEmpty()) {
            if (recipe != null) {
                setRecipeUsed(null);
            }
            return null;
        }

        RecipeHolder<CraftingRecipe> newRecipe = choices.get(0);
        for (RecipeHolder<CraftingRecipe> choice : choices) {
            if (choice.id().equals(chosenKey)) {
                newRecipe = choice;
            }
        }
        if (newRecipe != recipe) {
            setRecipeUsed(newRecipe);
        }

        return newRecipe;
    }

    /** The pattern (the 9 template slots) as a crafting input. */
    private CraftingInput craftingInput() {
        NonNullList<ItemStack> ci = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) {
            ci.set(i, content.get(i));
        }
        return CraftingInput.of(3, 3, ci);
    }

    /** Every crafting recipe the input matches; vanilla's choice first, then the rest in recipe order. */
    private static List<RecipeHolder<CraftingRecipe>> findChoices(ServerLevel serverLevel, CraftingInput ci) {
        if (ci.isEmpty()) {
            return List.of();
        }
        List<RecipeHolder<CraftingRecipe>> found = new ArrayList<>();
        serverLevel.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, ci, serverLevel).ifPresent(found::add);
        for (RecipeHolder<CraftingRecipe> holder : serverLevel.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!found.contains(holder) && holder.value().matches(ci, serverLevel)) {
                found.add(holder);
            }
        }
        return found;
    }

    /** What each matching recipe makes from the pattern, for the choose button. */
    public List<ItemStack> getChoiceResults() {
        CraftingInput ci = craftingInput();
        List<ItemStack> results = new ArrayList<>(choices.size());
        for (RecipeHolder<CraftingRecipe> choice : choices) {
            results.add(choice.value().assemble(ci, level.registryAccess()));
        }
        return results;
    }

    public int getSelectedChoice() {
        return recipe == null ? -1 : choices.indexOf(recipe);
    }

    /** The player picked one of the matching recipes with the choose button. */
    public void selectChoice(int index) {
        if (index >= 0 && index < choices.size()) {
            chooseRecipe(choices.get(index));
        }
    }

    /** Use and remember this recipe (choose button or recipe book), as long as the pattern matches it. */
    public void chooseRecipe(RecipeHolder<?> holder) {
        if (holder.value() instanceof CraftingRecipe) {
            chosenKey = holder.id();
            setRecipeUsed(holder);
            setChanged();
        }
    }

    @Override
    public void fillStackedContents(StackedContents finder) {
        for (int i = 0; i < 9; i++) {
            finder.accountStack(content.get(i));
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        itemHandler.dirty();
    }

    @Nonnull
    @Override
    public int[] getSlotsForFace(@Nonnull Direction side) {
        boolean bottom = side == Direction.DOWN;
        return getSortedInboxSlots(!bottom, bottom);
    }

    public int[] getSortedInboxSlots(boolean insert, boolean extract) {
        if (!getState(FactoryBlock.enabledProperty)) {
            return extract ? new int[]{outputSlotIndex} : new int[]{};
        }
        Collection<IntPair> list = new TreeSet<>();
        if(insert) {
            int offset = resultSlotIndex + 1;
            for (int index = offset; index < outputSlotIndex; index++) {
                ItemStack rStack = content.get(index - offset);
                if (rStack.isEmpty()) {
                    continue;
                }
                ItemStack iStack = content.get(index);
                list.add(new IntPair(index, iStack.getCount()));
            }
        }
        if(extract) {
            list.add(new IntPair(outputSlotIndex, 99));
        }
        return IntPair.aArray(list);
    }

    public boolean isItemValidForSlot(int index, @Nonnull ItemStack stack) {
        if (index <= resultSlotIndex) {
            return false;
        }
        if (index >= outputSlotIndex) {
            return false;
        }
        if (!accept) {
            return false;
        }
        int offset = outputSlotIndex - resultSlotIndex;
        ItemStack rStack = content.get(index - offset);
        Item item = stack.getItem();
        if (rStack.isEmpty() || rStack.getItem() != item) {
            return false;
        }
        ItemStack iStack = content.get(index);
        if (iStack.isEmpty()) {
            return true;
        }
        return iStack.getItem() == item;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, @Nonnull ItemStack stack, @Nullable Direction direction) {
        return isItemValidForSlot(index, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, @Nonnull ItemStack stack, @Nonnull Direction direction) {
        return index == outputSlotIndex;
    }

    /** Hoppers and other mods use this item handler instead of Forge's default container wrapper */
    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction facing) {
        if (!this.remove && capability == ForgeCapabilities.ITEM_HANDLER) {
            return itemHandlerOptional.cast();
        }
        return super.getCapability(capability, facing);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemHandlerOptional.invalidate();
    }
}
