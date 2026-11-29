package se.puggan.factory.container;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import se.puggan.factory.container.slot.ItemSlot;
import se.puggan.factory.container.slot.ReceiptSlot;

public class FactoryScreen extends AbstractRecipeBookScreen<FactoryContainer> {
    /**
     * name: x, y, w, h.
     * background: 0, 0, 176, 166
     * slot off: 151, 16, 18, 18
     * slot on: 152, 83, 18, 18
     * Green button: 177, 0, 20, 18
     * Green pressed button: 177, 19, 20, 18
     * Red button: 198, 0, 20, 18
     * Red pressed button: 198, 19, 20, 18
     */
    public static final Identifier GUI_MAP = Identifier.fromNamespaceAndPath("factory", "textures/gui/factory_map.png");

    private boolean enabled;
    private final FactoryContainer fContainer;
    private EnabledButton enabledButton;
    /** Shown above the result when several recipes match; opens the row of possible results. */
    private Button chooseButton;
    private final List<ChoiceButton> choiceButtons = new ArrayList<>();
    private boolean choicesOpen;
    private final int rButtonX = 150;
    private final int rButtonY = 33;
    private final int eButtonX = 60;
    private final int eButtonY = 33;

    public FactoryScreen(FactoryContainer container, Inventory inv, Component name) {
        super(container, new CraftingRecipeBookComponent(container), inv, name);
        fContainer = container;
        fContainer.addScreen(this);
        enabled = fContainer.isEnabled();
    }

    public void enable() {
        enabled = true;
        enabledButton.enabled = true;
    }

    public void disable() {
        enabled = false;
        enabledButton.enabled = false;
    }

    @Override
    protected void init() {
        super.init();
        enabledButton = new EnabledButton(
                leftPos + eButtonX,
                topPos + eButtonY,
                enabled,
                fContainer::activate,
                fContainer::deactivate
        );
        addRenderableWidget(enabledButton);

        chooseButton = addRenderableWidget(Button.builder(Component.literal("\u25BC"), button -> choicesOpen = !choicesOpen)
                .bounds(0, 0, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("factory.choose_result")))
                .build());
        choiceButtons.clear();
        for (int i = 0; i < FactoryEntity.MAX_CHOICES; i++) {
            choiceButtons.add(addRenderableWidget(new ChoiceButton(i)));
        }
        updateChoiceButtons();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        updateChoiceButtons();
    }

    /** The choose button only shows when there is a choice, and only works while the factory is off. */
    private void updateChoiceButtons() {
        int count = fContainer.getChoiceCount();
        if (count < 2 || enabled) {
            choicesOpen = false;
        }
        chooseButton.visible = count > 1;
        chooseButton.active = !enabled;
        chooseButton.setPosition(leftPos + 154, topPos + 3);
        // The row of results sits centred above the result slot, just above the panel
        int rowX = leftPos + 160 - count * 9;
        for (ChoiceButton button : choiceButtons) {
            button.visible = choicesOpen && button.index < count;
            button.setPosition(rowX + button.index * 18, topPos - 20);
            ItemStack stack = fContainer.getChoice(button.index);
            button.setTooltip(stack.isEmpty() ? null : Tooltip.create(stack.getHoverName()));
        }
    }

    private void choose(int index) {
        choicesOpen = false;
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, FactoryContainer.CHOICE_BUTTON + index);
        }
    }

    /** One possible result in the choose row; the chosen one has a green frame. */
    private class ChoiceButton extends Button {
        private final int index;

        ChoiceButton(int index) {
            super(0, 0, 18, 18, Component.empty(), button -> choose(index), DEFAULT_NARRATION);
            this.index = index;
            visible = false;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
            int x = getX();
            int y = getY();
            boolean selected = fContainer.getSelectedChoice() == index;
            context.fill(x, y, x + 18, y + 18, selected ? 0xFF3FBF3F : 0xFF373737);
            context.fill(x + 1, y + 1, x + 17, y + 17, isHovered() ? 0xFFC6C6C6 : 0xFF8B8B8B);
            context.item(fContainer.getChoice(index), x + 1, y + 1);
        }
    }

    @Override
    protected ScreenPosition getRecipeBookButtonPosition() {
        return new ScreenPosition(leftPos + rButtonX, topPos + rButtonY);
    }

    @Override
    protected void onRecipeBookButtonClick() {
        // The screen moves when the recipe book opens or closes
        enabledButton.setPosition(leftPos + eButtonX, topPos + eButtonY);
        updateChoiceButtons();
    }

    @Override
    protected boolean isBiggerResultSlot() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
        super.extractBackground(context, mouseX, mouseY, partialTicks);
        context.blit(RenderPipelines.GUI_TEXTURED, GUI_MAP, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        renderSlotsBackgrounds(context);
    }

    /**
     * Called with the pose translated to the screen corner, so slot coordinates are used as is.
     */
    @Override
    protected void extractSlots(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        super.extractSlots(context, mouseX, mouseY);

        // Ghost items: show the locked item, greyed out, in empty enabled input slots
        for (int slotIndex = FactoryEntity.resultSlotIndex + 1; slotIndex < FactoryEntity.outputSlotIndex; ++slotIndex) {
            Slot slot = menu.slots.get(slotIndex);
            if (slot.hasItem()) {
                continue;
            }
            if (slot instanceof ItemSlot iSlot) {
                if (!iSlot.enabled || iSlot.lockedItem == null) {
                    continue;
                }
                context.fakeItem(new ItemStack(iSlot.lockedItem, 1), slot.x, slot.y);
                int alpha = (int) (0.7 * 0xff);
                int color = (alpha << 24) | 0x8b8b8b;
                context.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, color);
            }
        }
    }

    private void renderSlotsBackgrounds(GuiGraphicsExtractor context) {
        List<Slot> normalSlots = new Stack<>();
        List<Slot> disabledSlots = new Stack<>();
        if (enabled) {
            for (int slotIndex = 0; slotIndex <= FactoryEntity.outputSlotIndex; ++slotIndex) {
                Slot slot = menu.slots.get(slotIndex);
                if (slot instanceof ReceiptSlot) {
                    disabledSlots.add(slot);
                } else if (slot instanceof ItemSlot) {
                    if (((ItemSlot) slot).enabled) {
                        normalSlots.add(slot);
                    } else {
                        disabledSlots.add(slot);
                    }
                }
            }
        } else {
            for (int slotIndex = 0; slotIndex <= FactoryEntity.resultSlotIndex; ++slotIndex) {
                normalSlots.add(menu.slots.get(slotIndex));
            }
        }

        for (Slot slot : disabledSlots) {
            // slot off: 151, 16, 18x18
            context.blit(RenderPipelines.GUI_TEXTURED, GUI_MAP, slot.x + leftPos - 1, slot.y + topPos - 1, 151.0F, 16.0F, 18, 18, 256, 256);
        }
        for (Slot slot : normalSlots) {
            // slot on: 151, 83, 18x18
            context.blit(RenderPipelines.GUI_TEXTURED, GUI_MAP, slot.x + leftPos - 1, slot.y + topPos - 1, 151.0F, 83.0F, 18, 18, 256, 256);
        }
    }
}
