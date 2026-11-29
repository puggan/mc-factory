package se.puggan.factory.container;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import se.puggan.factory.container.slot.ItemSlot;
import se.puggan.factory.container.slot.ReceiptSlot;

public class FactoryScreen extends AbstractContainerScreen<FactoryContainer> {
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
    public static final ResourceLocation GUI_MAP = new ResourceLocation("factory:textures/gui/factory_map.png");
    private static final ResourceLocation RECIPE_BUTTON_TEXTURE = new ResourceLocation("textures/gui/recipe_button.png");
    private final RecipeBookComponent recipeBookGui = new RecipeBookComponent();

    private boolean enabled;
    private final FactoryContainer fContainer;
    private EnabledButton enabledButton;
    private ImageButton recipeButton;
    /** Shown above the result when several recipes match; opens the row of possible results. */
    private Button chooseButton;
    private final List<ChoiceButton> choiceButtons = new ArrayList<>();
    private boolean choicesOpen;
    private final int rButtonX = 150;
    private final int rButtonY = 33;
    private final int eButtonX = 60;
    private final int eButtonY = 33;

    public FactoryScreen(FactoryContainer container, Inventory inv, Component name) {
        super(container, inv, name);
        fContainer = container;
        fContainer.addScreen(this);
        enabled = fContainer.isEnabled();
    }

    public void recipeToggle(Button button) {
        recipeBookGui.initVisuals();
        recipeBookGui.toggleVisibility();
        leftPos = recipeBookGui.updateScreenPosition(width, imageWidth);
        rePositionButtons();
    }

    public void rePositionButtons() {
        recipeButton.setPosition(leftPos + rButtonX, topPos + rButtonY);
        enabledButton.setPosition(leftPos + eButtonX, topPos + eButtonY);
        updateChoiceButtons();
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
                eButtonX,
                eButtonY,
                enabled,
                fContainer::activate,
                fContainer::deactivate
        );

        addRenderableWidget(enabledButton);

        if (minecraft == null) {
            throw new RuntimeException("Minecraft is null");
        }

        recipeBookGui.init(width, height, minecraft, false, fContainer);
        addRenderableWidget(recipeBookGui);
        setFocused(recipeBookGui);
        recipeButton = new ImageButton(
                rButtonX,
                rButtonY,
                20,
                18,
                0,
                0,
                19,
                RECIPE_BUTTON_TEXTURE,
                this::recipeToggle
        );

        addRenderableWidget(recipeButton);

        chooseButton = addRenderableWidget(Button.builder(Component.literal("\u25BC"), button -> choicesOpen = !choicesOpen)
                .bounds(0, 0, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("factory.choose_result")))
                .build());
        choiceButtons.clear();
        for (int i = 0; i < FactoryEntity.MAX_CHOICES; i++) {
            choiceButtons.add(addRenderableWidget(new ChoiceButton(i)));
        }
        leftPos = recipeBookGui.updateScreenPosition(width, imageWidth);
        rePositionButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.recipeBookGui.tick();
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
        protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            int x = getX();
            int y = getY();
            boolean selected = fContainer.getSelectedChoice() == index;
            context.fill(x, y, x + 18, y + 18, selected ? 0xFF3FBF3F : 0xFF373737);
            context.fill(x + 1, y + 1, x + 17, y + 17, isHovered() ? 0xFFC6C6C6 : 0xFF8B8B8B);
            context.renderItem(fContainer.getChoice(index), x + 1, y + 1);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderBackground(graphics);
        recipeBookGui.render(graphics, mouseX, mouseY, partialTicks);
        super.render(graphics, mouseX, mouseY, partialTicks);
        renderSlotsBackgrounds(graphics);

        // Ghost items: show the locked item, greyed out, in empty enabled input slots
        graphics.pose().pushPose();
        graphics.pose().translate(this.leftPos, this.topPos, 0.0F);
        for (int slotIndex = FactoryEntity.resultSlotIndex + 1; slotIndex < FactoryEntity.outputSlotIndex; ++slotIndex) {
            Slot slot = menu.slots.get(slotIndex);
            if (slot.hasItem()) {
                continue;
            }
            if (slot instanceof ItemSlot iSlot) {
                if (!iSlot.enabled || iSlot.lockedItem == null) {
                    continue;
                }
                graphics.renderItem(new ItemStack(iSlot.lockedItem, 1), slot.x, slot.y);
                int alpha = (int) (0.7 * 0xff);
                int color = (alpha << 24) | 0x8b8b8b;
                graphics.fill(RenderType.guiGhostRecipeOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, color);
            }
        }
        graphics.pose().popPose();

        recipeBookGui.renderGhostRecipe(graphics, leftPos, topPos, true, partialTicks);
        renderTooltip(graphics, mouseX, mouseY);
        recipeBookGui.renderTooltip(graphics, leftPos, topPos, mouseX, mouseY);

        magicalSpecialHackyFocus(recipeBookGui);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        graphics.blit(GUI_MAP, leftPos, topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    private void renderSlotsBackgrounds(GuiGraphics graphics) {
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
            graphics.blit(GUI_MAP, slot.x + leftPos - 1, slot.y + topPos - 1, 151, 16, 18, 18);
        }
        for (Slot slot : normalSlots) {
            // slot on: 151, 83, 18x18
            graphics.blit(GUI_MAP, slot.x + leftPos - 1, slot.y + topPos - 1, 151, 83, 18, 18);
        }
    }
}
