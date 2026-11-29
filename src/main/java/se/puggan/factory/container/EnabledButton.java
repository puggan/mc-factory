package se.puggan.factory.container;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public class EnabledButton extends Button {
    public boolean enabled;
    private final Runnable onFunction;
    private final Runnable offFunction;

    public EnabledButton(int xIn, int yIn, boolean enabled, Runnable onPress, Runnable offPress) {
        super(xIn, yIn, 20, 18, Component.empty(), (button) -> {
        }, DEFAULT_NARRATION);
        this.enabled = enabled;
        onFunction = onPress;
        offFunction = offPress;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if(enabled) {
            enabled = false;
            offFunction.run();
            return;
        }
        enabled = true;
        onFunction.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        /*
         * Green button: 177, 0, 20, 18
         * Green pressed button: 177, 19, 20, 18
         * Red button: 198, 0, 20, 18
         * Red pressed button: 198, 19, 20, 18
         */
        float textureX = enabled ? 177 : 198;
        float textureY = isHovered() ? 19 : 0;
        context.blit(RenderPipelines.GUI_TEXTURED, FactoryScreen.GUI_MAP, getX(), getY(), textureX, textureY, width, height, 256, 256);
    }
}
