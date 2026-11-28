package se.puggan.factory.container;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;

public class EnabledButton extends ImageButton {
    public boolean enabled;
    private final Runnable onFunction;
    private final Runnable offFunction;

    public EnabledButton(int xIn, int yIn, boolean enabled, Runnable onPress, Runnable offPress) {
        super(
                xIn, yIn,
                20, 18,
                177, 0,
                19,
                FactoryScreen.GUI_MAP, (button) -> {
                }
        );
        this.enabled = enabled;
        onFunction = onPress;
        offFunction = offPress;
    }

    @Override
    public void onPress() {
        if(enabled) {
            enabled = false;
            offFunction.run();
            return;
        }
        enabled = true;
        onFunction.run();
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        /*
         * Green button: 177, 0, 20, 18
         * Green pressed button: 177, 19, 20, 18
         * Red button: 198, 0, 20, 18
         * Red pressed button: 198, 19, 20, 18
         */
        float textureX = enabled ? 177 : 198;
        float textureY = isHoveredOrFocused() ? 19 : 0;
        graphics.blit(FactoryScreen.GUI_MAP, getX(), getY(), textureX, textureY, width, height, 256, 256);
    }
}
