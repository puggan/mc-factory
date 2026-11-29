package se.puggan.factory.container;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.core.BlockPos;
import se.puggan.factory.container.slot.ChoiceSlot;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.slot.HiddenSlot;
import se.puggan.factory.container.slot.ItemSlot;
import se.puggan.factory.container.slot.PlayerSlot;
import se.puggan.factory.container.slot.ReceiptSlot;
import se.puggan.factory.network.StateEnabledMessage;

/**
 * Uses vanilla's crafting menu base so the vanilla recipe book works; the recipe template slots (0-8) act as
 * the crafting grid and slot 9 as the result. The inherited craftSlots / resultSlots containers are not used.
 */
public class FactoryContainer extends AbstractCraftingMenu {
    private List<FactoryScreen> screens;
    private boolean enabled;
    private final Inventory pInventory;
    public FactoryEntity fInventory;
    private boolean loading;
    private final boolean clientSide;
    private BlockPos clientPos;
    /** Menu button ids from CHOICE_BUTTON up pick one of the matching recipes. */
    public static final int CHOICE_BUTTON = 100;
    /** The possible results when several recipes match (synced to the client through ChoiceSlots). */
    private final SimpleContainer choiceResults = new SimpleContainer(FactoryEntity.MAX_CHOICES);
    private final DataSlot selectedChoice = new DataSlot() {
        private int value = -1;

        @Override
        public int get() {
            return clientSide ? value : fInventory.getSelectedChoice();
        }

        @Override
        public void set(int newValue) {
            value = newValue;
        }
    };

    public FactoryContainer(int windowId, Inventory playerInventory, Container inventory) {
        this(windowId, null, playerInventory, inventory);
    }
    public FactoryContainer(int windowId, BlockPos pos, Inventory playerInventory, Container inventory) {
        super(Factory.MENU.get(), windowId, 3, 3);
        clientPos = pos;
        screens = new ArrayList<>();
        loading = true;
        pInventory = playerInventory;
        clientSide = !(pInventory.player instanceof ServerPlayer);
        if (!(inventory instanceof FactoryEntity)) {
            throw new RuntimeException("Bad inventory type, expected FactoryEntity");
        }
        fInventory = (FactoryEntity) inventory;
        Level world = playerInventory.player.level();
        if(world.isClientSide()) {
            enabled = world.getBlockState(pos).getValue(FactoryBlock.enabledProperty);
        } else {
            enabled = fInventory.getState(FactoryBlock.enabledProperty);
        }
        fInventory.startOpen(playerInventory.player);
        slotInventory();
        loading = false;
        if (enabled) {
            activate(false);
        } else {
            deactivate(false);
        }
        lockInput();
        slotsChanged(fInventory);
    }
    public FactoryContainer(int windowId, BlockPos pos, Inventory playerInventory) {
        this(windowId, pos, playerInventory, new FactoryEntity(pos, Factory.BLOCK.get().defaultBlockState()));
    }

    /** Client side, opened with the block position sent by ServerPlayer.openMenu(provider, pos) */
    public FactoryContainer(int windowId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(windowId, extraData.readBlockPos(), playerInventory);
    }

    private void slotInventory() {
        // Receipt Inventory, 0-8
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                addSlot(new ReceiptSlot(fInventory, 3 * y + x, 80 + 18 * x, 17 + 18 * y, enabled));
            }
        }

        // Receipt output, 9
        addSlot(new HiddenSlot(fInventory, FactoryEntity.resultSlotIndex, 152, 17));

        // InBox, 10-18
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                int index = 3 * y + x;
                ItemSlot slot = new ItemSlot(fInventory, FactoryEntity.resultSlotIndex + 1 + index, 8 + 18 * x, 17 + 18 * y, enabled);
                addSlot(slot);
                if (enabled) {
                    slot.lockItem(slots.get(index));
                }
            }
        }
        // Outbox, 19
        ItemSlot outSlot = new ItemSlot(fInventory, FactoryEntity.outputSlotIndex, 152, 53, false);
        addSlot(outSlot);
        if (enabled) {
            outSlot.lockItem(outSlot.getItem());
        }

        // Player Hotbar, 0-8
        for (int x = 0; x < 9; ++x) {
            addSlot(new PlayerSlot(pInventory, x, 8 + x * 18, 142));
        }

        // Player Inventory, 9-35
        for (int y = 0; y < 3; ++y) {
            for (int x = 0; x < 9; ++x) {
                addSlot(new PlayerSlot(pInventory, 9 + 9 * y + x, 8 + 18 * x, 84 + 18 * y));
            }
        }

        // Possible results when several recipes match: never drawn, only synced (after all real slots,
        // so the shift-click ranges never reach them)
        for (int i = 0; i < FactoryEntity.MAX_CHOICES; i++) {
            addSlot(new ChoiceSlot(choiceResults, i));
        }
        addDataSlot(selectedChoice);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    public void addScreen(FactoryScreen factoryScreen) {
        screens.add(factoryScreen);
    }

    @Override
    public void fillCraftSlotsStackedContents(StackedItemContents finder) {
        for (int index = 0; index < FactoryEntity.resultSlotIndex; ++index) {
            finder.accountStack(fInventory.getItem(index));
        }
    }

    /**
     * Recipe book click: move one of each ingredient from the player inventory into the template slots.
     */
    @Override
    @SuppressWarnings("unchecked")
    public RecipeBookMenu.PostPlaceAction handlePlacement(boolean useMaxItems, boolean isCreative, RecipeHolder<?> recipeHolder, ServerLevel serverLevel, Inventory inventory) {
        if (enabled) {
            // Template is locked while the factory runs
            return RecipeBookMenu.PostPlaceAction.NOTHING;
        }
        List<Slot> grid = getInputGridSlots();
        RecipeBookMenu.PostPlaceAction action = ServerPlaceRecipe.placeRecipe(new ServerPlaceRecipe.CraftingMenuAccess<CraftingRecipe>() {
            @Override
            public void fillCraftSlotsStackedContents(StackedItemContents stackedItemContents) {
                FactoryContainer.this.fillCraftSlotsStackedContents(stackedItemContents);
            }

            @Override
            public void clearCraftingContent() {
                // The grid items are already returned to the player; just clear the shown result
                fInventory.setItem(FactoryEntity.resultSlotIndex, ItemStack.EMPTY);
            }

            @Override
            public boolean recipeMatches(RecipeHolder<CraftingRecipe> holder) {
                // Always re-place, so each template slot ends up with exactly one item
                return false;
            }
        }, 3, 3, grid, grid, inventory, (RecipeHolder<CraftingRecipe>) recipeHolder, false, isCreative);
        // Use the recipe picked in the recipe book, not just the first recipe the items match
        fInventory.chooseRecipe(recipeHolder);
        slotsChanged(fInventory);
        return action;
    }

    @Override
    public Slot getResultSlot() {
        return slots.get(FactoryEntity.resultSlotIndex);
    }

    @Override
    public List<Slot> getInputGridSlots() {
        return slots.subList(0, FactoryEntity.resultSlotIndex);
    }

    @Override
    protected Player owner() {
        return pInventory.player;
    }

    @Override
    public RecipeBookType getRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    public void lockInput() {
        for (int i = 0; i < 10; i++) {
            Slot slot = slots.get(i);
            if (!(slot instanceof ReceiptSlot)) {
                continue;
            }

            ReceiptSlot rSlot = (ReceiptSlot) slot;
            if (rSlot.locked != enabled) {
                rSlot.locked = enabled;
            }
        }

        for (int i = 10; i < 20; i++) {
            Slot slot = slots.get(i);
            if (!(slot instanceof ItemSlot)) {
                continue;
            }

            ItemSlot itemSlot = (ItemSlot) slot;
            if (!enabled) {
                if (itemSlot.enabled) {
                    itemSlot.lockItem((Item) null);
                }
                continue;
            }

            ItemStack stack = slots.get(i - 10).getItem();
            if (stack.isEmpty()) {
                if (itemSlot.enabled) {
                    itemSlot.lockItem((Item) null);
                }
                continue;
            }

            itemSlot.lockItem(stack);
        }
    }

    public boolean activate() {
        return activate(true);
    }

    public boolean activate(boolean send) {
        //<editor-fold desc="ServerSide">
        if (pInventory.player.level() != null && !pInventory.player.level().isClientSide()) {
            enabled = true;
            lockInput();
            return true;
        }
        //</editor-fold>

        //<editor-fold desc="Client Side">
        // A click without a recipe: refuse to enable (this used to fall through and enable anyway).
        // Only for clicks (send): when the screen copies the block state (send == false) the slot
        // contents haven't arrived from the server yet, so the result slot is still empty.
        Slot rOut = slots.get(FactoryEntity.resultSlotIndex);
        if (send && rOut.getItem().isEmpty()) {
            deactivate(true);
            return false;
        }

        for (FactoryScreen screen : screens) {
            screen.enable();
        }

        if (enabled) {
            return true;
        }
        enabled = true;
        lockInput();
        fInventory.stateEnabled(true);
        if (send) {
            StateEnabledMessage.sendToServer(clientPos, true);
        }
        return true;
        //</editor-fold>
    }

    public boolean deactivate() {
        return deactivate(true);
    }

    public boolean deactivate(boolean send) {
        //<editor-fold desc="Server Side">
        if (pInventory.player.level() != null && !pInventory.player.level().isClientSide()) {
            for (int i = FactoryEntity.resultSlotIndex + 1; i <= FactoryEntity.outputSlotIndex; i++) {
                Slot slot = slots.get(i);
                if (slot instanceof ItemSlot) {
                    ItemStack stack = slot.getItem();
                    if (!stack.isEmpty()) {
                        pInventory.placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
                    }
                    ((ItemSlot) slot).enabled = false;
                }
            }

            enabled = false;
            lockInput();
            broadcastChanges();
            return true;
        }
        //</editor-fold>

        //<editor-fold desc="Client Side">
        for (FactoryScreen screen : screens) {
            screen.disable();
        }
        if (!enabled) {
            return true;
        }
        for (int i = 10; i < 20; i++) {
            Slot slot = slots.get(i);
            if (slot instanceof ItemSlot) {
                ((ItemSlot) slot).enabled = false;
            }
        }

        enabled = false;
        lockInput();
        fInventory.stateEnabled(false);
        if (send) {
            StateEnabledMessage.sendToServer(clientPos, false);
        }
        return true;
        //</editor-fold>
    }

    @Override
    public void slotsChanged(Container inventoryIn) {
        if (loading) {
            Factory.LOGGER.warn("onContentChanged() white loading");
            return;
        }
        super.slotsChanged(inventoryIn);

        if (pInventory.player.level().isClientSide()) {
            return;
        }

        ItemStack oldStack = slots.get(FactoryEntity.resultSlotIndex).getItem().copy();
        fInventory.calculateRecipe();
        updateChoices();
        ItemStack newStack = slots.get(FactoryEntity.resultSlotIndex).getItem();
        if (!ItemStack.matches(oldStack, newStack)) {
            broadcastChanges();
        }
    }

    @Override
    public void removed(Player playerIn) {
        super.removed(playerIn);
        fInventory.stopOpen(playerIn);
        if (clientSide) {
            return;
        }
        fInventory.stateOpen(false);
    }

    public void updateEnabled(boolean send) {
        if (fInventory == null) {
            return;
        }
        boolean enabledState = fInventory.getState(FactoryBlock.enabledProperty);
        if (enabledState && !enabled) {
            activate(send);
        } else if (enabled && !enabledState) {
            deactivate(send);
        }
        lockInput();
    }

    /** Server side: show the possible results, but only when there is something to choose between. */
    private void updateChoices() {
        List<ItemStack> results = fInventory.getChoiceResults();
        boolean several = results.size() > 1;
        for (int i = 0; i < FactoryEntity.MAX_CHOICES; i++) {
            choiceResults.setItem(i, several && i < results.size() ? results.get(i) : ItemStack.EMPTY);
        }
    }

    /** A choose list click: use that recipe. Not while running, the pattern is locked then. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        int index = id - CHOICE_BUTTON;
        if (index < 0 || index >= FactoryEntity.MAX_CHOICES || enabled) {
            return false;
        }
        fInventory.selectChoice(index);
        updateChoices();
        broadcastChanges();
        return true;
    }

    /** How many results there are to choose between (0 when only one recipe matches). */
    public int getChoiceCount() {
        int count = 0;
        while (count < FactoryEntity.MAX_CHOICES && !choiceResults.getItem(count).isEmpty()) {
            count++;
        }
        return count;
    }

    public ItemStack getChoice(int index) {
        return choiceResults.getItem(index);
    }

    public int getSelectedChoice() {
        return selectedChoice.get();
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        // Tranfer to player invetory
        int from = FactoryEntity.outputSlotIndex + 1;
        int to = FactoryEntity.outputSlotIndex + 9 * 4;
        boolean reverse = true;

        ItemStack slotStack = slot.getItem();
        ItemStack newStack = slotStack.copy();

        // Transfer from player (when clicking in the player invetory)
        if (slot instanceof PlayerSlot) {
            // To recipe (when disabled)
            from = 0;
            to = FactoryEntity.resultSlotIndex - 1;
            reverse = false;

            if (enabled) {
                // To input (when enabled)
                from = FactoryEntity.resultSlotIndex + 1;
                to = FactoryEntity.outputSlotIndex - 1;
            }
        }

        //
        if (!this.moveItemStackTo(slotStack, from, to + 1, reverse)) {
            return ItemStack.EMPTY;
        }

        if (slotStack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        slotsChanged(fInventory);

        return newStack;
    }

    @Override
    protected boolean moveItemStackTo(ItemStack incomingStack, int startIndex, int endIndex, boolean fromLast) {
        // Use the default if not trying to fill the recipeSlots.
        if (startIndex != 0 || endIndex != FactoryEntity.resultSlotIndex || fromLast) {
            return super.moveItemStackTo(incomingStack, startIndex, endIndex, fromLast);
        }

        Factory.LOGGER.warn("Inserting to the recipe");

        boolean inserted = false;

        for(int index = startIndex; index < endIndex; index++) {
            Slot indexSlot = this.slots.get(index);
            ItemStack indexStack = indexSlot.getItem();
            if (indexStack.isEmpty() && indexSlot.mayPlace(incomingStack)) {
                if (incomingStack.getCount() > 1) {
                    indexSlot.setByPlayer(incomingStack.split(1));
                } else {
                    indexSlot.setByPlayer(incomingStack.split(incomingStack.getCount()));
                }

                indexSlot.setChanged();
                inserted = true;
            }
        }

        return inserted;
    }

    @Override
    public void clicked(int slotId, int dragType, ContainerInput containerInput, Player player) {
        super.clicked(slotId, dragType, containerInput, player);
        if (slotId < FactoryEntity.resultSlotIndex) {
            slotsChanged(fInventory);
        }
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void initializeContents(int revision, List<ItemStack> itemList, ItemStack cursorStack) {
        super.initializeContents(revision, itemList, cursorStack);
        lockInput();
    }
}
