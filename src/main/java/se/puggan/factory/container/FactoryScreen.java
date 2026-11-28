package se.puggan.factory.container;

import java.util.List;
import java.util.Stack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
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
        leftPos = recipeBookGui.updateScreenPosition(width, imageWidth);
        rePositionButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.recipeBookGui.tick();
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
