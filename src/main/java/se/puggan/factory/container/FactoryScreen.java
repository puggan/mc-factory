package se.puggan.factory.container;

import java.util.List;
import java.util.Stack;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import se.puggan.factory.container.slot.ItemSlot;
import se.puggan.factory.container.slot.ReceiptSlot;

public class FactoryScreen extends HandledScreen<FactoryContainer> {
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
    public static final Identifier GUI_MAP = new Identifier("factory:textures/gui/factory_map.png");
    private static final Identifier RECIPE_BUTTON_TEXTURE = new Identifier("textures/gui/recipe_button.png");
    private final RecipeBookWidget recipeBookGui = new RecipeBookWidget();

    private boolean enabled;
    private final FactoryContainer fContainer;
    private EnabledButton enabledButton;
    private TexturedButtonWidget recipeButton;
    private final int rButtonX = 150;
    private final int rButtonY = 33;
    private final int eButtonX = 60;
    private final int eButtonY = 33;

    public FactoryScreen(FactoryContainer container, PlayerInventory inv, Text name) {
        super(container, inv, name);
        fContainer = container;
        fContainer.addScreen(this);
        enabled = fContainer.isEnabled();
    }

    public void recipeToggle(ButtonWidget button) {
        recipeBookGui.reset();
        recipeBookGui.toggleOpen();
        x = recipeBookGui.findLeftEdge(width, backgroundWidth);
        rePositionButtons();
    }

    public void rePositionButtons() {
        recipeButton.setPosition(x + rButtonX, y + rButtonY);
        enabledButton.setPosition(x + eButtonX, y + eButtonY);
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

        addDrawableChild(enabledButton);

        if (client == null) {
            throw new RuntimeException("Minecraft is null");
        }

        recipeBookGui.initialize(width, height, client, false, fContainer);
        addDrawableChild(recipeBookGui);
        setFocused(recipeBookGui);
        recipeButton = new TexturedButtonWidget(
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

        addDrawableChild(recipeButton);
        x = recipeBookGui.findLeftEdge(width, backgroundWidth);
        rePositionButtons();
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        this.recipeBookGui.update();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float partialTicks) {
        super.render(context, mouseX, mouseY, partialTicks);
        recipeBookGui.render(context, mouseX, mouseY, partialTicks);
        renderSlotsBackgrounds(context);

        // Ghost items: show the locked item, greyed out, in empty enabled input slots
        context.getMatrices().push();
        context.getMatrices().translate(this.x, this.y, 0.0F);
        for (int slotIndex = FactoryEntity.resultSlotIndex + 1; slotIndex < FactoryEntity.outputSlotIndex; ++slotIndex) {
            Slot slot = handler.slots.get(slotIndex);
            if (slot.hasStack()) {
                continue;
            }
            if (slot instanceof ItemSlot iSlot) {
                if (!iSlot.enabled) {
                    continue;
                }
                ItemStack fakeStack = new ItemStack(iSlot.lockedItem, 1);
                context.drawItemWithoutEntity(fakeStack, slot.x, slot.y);
                int alpha = (int) (0.7 * 0xff);
                int color = (alpha << 24) | 0x8b8b8b;
                context.fill(RenderLayer.getGuiGhostRecipeOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, color);
            }
        }
        context.getMatrices().pop();

        recipeBookGui.drawGhostSlots(context, x, y, true, partialTicks);
        drawMouseoverTooltip(context, mouseX, mouseY);
        recipeBookGui.drawTooltip(context, x, y, mouseX, mouseY);

        setFocused(recipeBookGui);
    }

    @Override
    protected void drawBackground(DrawContext context, float partialTicks, int mouseX, int mouseY) {
        context.drawTexture(GUI_MAP, x, y, 0, 0, this.backgroundWidth, this.backgroundHeight);
    }

    private void renderSlotsBackgrounds(DrawContext context) {
        List<Slot> normalSlots = new Stack<>();
        List<Slot> disabledSlots = new Stack<>();
        if (enabled) {
            for (int slotIndex = 0; slotIndex <= FactoryEntity.outputSlotIndex; ++slotIndex) {
                Slot slot = handler.slots.get(slotIndex);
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
                normalSlots.add(handler.slots.get(slotIndex));
            }
        }

        for (Slot slot : disabledSlots) {
            // slot off: 151, 16, 18x18
            context.drawTexture(GUI_MAP, slot.x + x - 1, slot.y + y - 1, 151, 16, 18, 18);
        }
        for (Slot slot : normalSlots) {
            // slot on: 151, 83, 18x18
            context.drawTexture(GUI_MAP, slot.x + x - 1, slot.y + y - 1, 151, 83, 18, 18);
        }
    }
}
