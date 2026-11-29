package se.puggan.factory.container;

import java.util.ArrayList;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import java.util.List;
import java.util.Stack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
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

        chooseButton = addRenderableWidget(new Button(0, 0, 12, 12, new TextComponent("\u25BC"),
                button -> choicesOpen = !choicesOpen,
                (button, pose, mouseX, mouseY) -> renderTooltip(pose, new TranslatableComponent("factory.choose_result"), mouseX, mouseY)));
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
        chooseButton.x = leftPos + 154;
        chooseButton.y = topPos + 3;
        // The row of results sits centred above the result slot, just above the panel
        int rowX = leftPos + 160 - count * 9;
        for (ChoiceButton button : choiceButtons) {
            button.visible = choicesOpen && button.index < count;
            button.x = rowX + button.index * 18;
            button.y = topPos - 20;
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
            super(0, 0, 18, 18, TextComponent.EMPTY, button -> choose(index), (button, pose, mouseX, mouseY) -> {
                ItemStack stack = fContainer.getChoice(index);
                if (!stack.isEmpty()) {
                    renderTooltip(pose, stack.getHoverName(), mouseX, mouseY);
                }
            });
            this.index = index;
            visible = false;
        }

        @Override
        public void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
            boolean selected = fContainer.getSelectedChoice() == index;
            fill(pose, x, y, x + 18, y + 18, selected ? 0xFF3FBF3F : 0xFF373737);
            fill(pose, x + 1, y + 1, x + 17, y + 17, isHoveredOrFocused() ? 0xFFC6C6C6 : 0xFF8B8B8B);
            itemRenderer.renderAndDecorateItem(fContainer.getChoice(index), x + 1, y + 1);
            if (isHoveredOrFocused()) {
                renderToolTip(pose, mouseX, mouseY);
            }
        }
    }

    public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrices);
        recipeBookGui.render(matrices, mouseX, mouseY, partialTicks);
        super.render(matrices, mouseX, mouseY, partialTicks);
        renderSlotsBackgrounds(matrices);

        boolean ghostItems = false;
        for (int slotIndex = FactoryEntity.resultSlotIndex + 1; slotIndex < FactoryEntity.outputSlotIndex; ++slotIndex) {
            Slot slot = menu.slots.get(slotIndex);
            if (slot.hasItem()) {
                continue;
            }
            if (slot instanceof ItemSlot) {
                ItemSlot iSlot = (ItemSlot) slot;
                if (!iSlot.enabled) {
                    continue;
                }
                ItemStack fakeStack = new ItemStack(iSlot.lockedItem, 1);
                if (!ghostItems) {
                    RenderSystem.backupProjectionMatrix();
                    RenderSystem.setProjectionMatrix(Matrix4f.createTranslateMatrix(this.leftPos, this.topPos, 0.0F));
                    ghostItems = true;
                }
                RenderSystem.depthFunc(515);
                itemRenderer.renderGuiItem(fakeStack, slot.x, slot.y);
                RenderSystem.depthFunc(516);
                int alpha = (int) (0.7 * 0xff);
                int red = 0x8b;
                int blue = 0x8b;
                int green = 0x8b;
                int color = ((alpha * 0x100 + red) * 0x100 + blue) * 0x100 + green;
                GuiComponent.fill(matrices, slot.x, slot.y, slot.x + 15, slot.y + 15, color);
            }
        }
        if (ghostItems) {
            RenderSystem.depthFunc(515);
            RenderSystem.restoreProjectionMatrix();
        }

        recipeBookGui.renderGhostRecipe(matrices, leftPos, topPos, true, partialTicks);
        renderTooltip(matrices, mouseX, mouseY);
        recipeBookGui.renderTooltip(matrices, leftPos, topPos, mouseX, mouseY);

        magicalSpecialHackyFocus(recipeBookGui);
    }

    @Override
    protected void renderBg(PoseStack matrices, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, GUI_MAP);
        this.blit(matrices, leftPos, topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    private void renderSlotsBackgrounds(PoseStack matrices) {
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

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, GUI_MAP);
        for (Slot slot : disabledSlots) {
            // slot off: 151, 16, 18x18
            blit(matrices, slot.x + leftPos - 1, slot.y + topPos - 1, 151, 16, 18, 18);
        }
        for (Slot slot : normalSlots) {
            // slot on: 151, 83, 18x18
            blit(matrices, slot.x + leftPos - 1, slot.y + topPos - 1, 151, 83, 18, 18);
        }
    }
}
