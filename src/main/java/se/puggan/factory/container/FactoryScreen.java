package se.puggan.factory.container;

import java.util.List;
import java.util.Stack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
    }

    @Override
    protected ScreenPosition getRecipeBookButtonPosition() {
        return new ScreenPosition(leftPos + rButtonX, topPos + rButtonY);
    }

    @Override
    protected void onRecipeBookButtonClick() {
        // The screen moves when the recipe book opens or closes
        enabledButton.setPosition(leftPos + eButtonX, topPos + eButtonY);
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
