package se.puggan.factory.compat.wthit;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.ITooltipLine;
import mcp.mobius.waila.api.IWailaClientPlugin;
import mcp.mobius.waila.api.component.ItemComponent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryStatus;

/**
 * WTHIT support, client half: shows the status as one line with item icons, e.g.
 * "Missing [icon] Oak Planks for [icon] Ladder". The translation decides the order (each %s in turn).
 */
public class FactoryWthitClient implements IWailaClientPlugin {
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?s");

    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(new IBlockComponentProvider() {
            @Override
            public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
                FactoryWthitCommon.StatusData data = accessor.getData().get(FactoryWthitCommon.TYPE);
                if (data != null) {
                    line(tooltip.addLine(), data.status());
                }
            }
        }, FactoryBlock.class);
    }

    private static void line(ITooltipLine line, FactoryStatus status) {
        List<ItemStack> items = status.items();
        String pattern = Language.getInstance().getOrDefault(status.translationKey());
        Matcher matcher = PLACEHOLDER.matcher(pattern);
        int pos = 0;
        int next = 0;
        while (matcher.find()) {
            text(line, pattern.substring(pos, matcher.start()), status);
            int index = matcher.group(1) != null ? Integer.parseInt(matcher.group(1)) - 1 : next++;
            if (index >= 0 && index < items.size()) {
                ItemStack stack = items.get(index);
                line.with(new ItemComponent(stack));
                text(line, " " + stack.getHoverName().getString(), status);
            }
            pos = matcher.end();
        }
        text(line, pattern.substring(pos), status);
    }

    private static void text(ITooltipLine line, String text, FactoryStatus status) {
        if (!text.isEmpty()) {
            line.with(Component.literal(text).withStyle(status.color()));
        }
    }
}
