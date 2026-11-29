package se.puggan.factory.compat.jade;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.item.ItemStack;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryStatus;
import mcp.mobius.waila.api.BlockAccessor;
import mcp.mobius.waila.api.IComponentProvider;
import mcp.mobius.waila.api.TooltipPosition;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.IWailaClientRegistration;
import mcp.mobius.waila.api.IWailaCommonRegistration;
import mcp.mobius.waila.api.IWailaPlugin;
import mcp.mobius.waila.api.IServerDataProvider;
import mcp.mobius.waila.api.WailaPlugin;
import mcp.mobius.waila.api.config.IPluginConfig;
import mcp.mobius.waila.api.ui.IElement;
import mcp.mobius.waila.api.ui.IElementHelper;

/**
 * Jade support: shows what a factory is doing ("Producing Stick", "Input empty: Oak Planks", ...).
 * Only loaded by Jade (found by the annotation), so Jade stays optional.
 */
@WailaPlugin("factory")
public class FactoryJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(StatusData.INSTANCE, FactoryEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerComponentProvider(StatusLine.INSTANCE, TooltipPosition.BODY, FactoryBlock.class);
    }

    /** Server side: sends the factory's status. */
    public enum StatusData implements IServerDataProvider<BlockEntity> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, ServerPlayer player, Level level, BlockEntity blockEntity, boolean details) {
            FactoryStatus status = ((FactoryEntity) blockEntity).getStatus();
            CompoundTag tag = new CompoundTag();
            tag.putInt("State", status.state().ordinal());
            tag.put("Item", status.item().save(new CompoundTag()));
            tag.put("Result", status.result().save(new CompoundTag()));
            data.put("FactoryStatus", tag);
        }

        static Optional<FactoryStatus> decode(BlockAccessor accessor) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains("FactoryStatus")) {
                return Optional.empty();
            }
            CompoundTag tag = data.getCompound("FactoryStatus");
            FactoryStatus.State[] states = FactoryStatus.State.values();
            int state = tag.getInt("State");
            if (state < 0 || state >= states.length) {
                return Optional.empty();
            }
            return Optional.of(new FactoryStatus(states[state],
                    ItemStack.of(tag.getCompound("Item")),
                    ItemStack.of(tag.getCompound("Result"))));
        }
    }

    /** Client side: adds the status as one line. */
    public enum StatusLine implements IComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            StatusData.decode(accessor).ifPresent(status -> {
                List<IElement> line = line(tooltip.getElementHelper(), status);
                tooltip.add(line.get(0));
                for (IElement element : line.subList(1, line.size())) {
                    tooltip.append(element);
                }
            });
        }

        /**
         * The translated text with an icon in front of each item name, e.g. "Missing [icon] Oak Planks
         * for [icon] Ladder". The translation decides the order, so each %s (or %1$s) is replaced in turn.
         */
        private static List<IElement> line(IElementHelper helper, FactoryStatus status) {
            List<ItemStack> items = status.items();
            String pattern = Language.getInstance().getOrDefault(status.translationKey());
            List<IElement> line = new ArrayList<>();
            Matcher matcher = PLACEHOLDER.matcher(pattern);
            int pos = 0;
            int next = 0;
            while (matcher.find()) {
                addText(helper, line, pattern.substring(pos, matcher.start()), status);
                int index = matcher.group(1) != null ? Integer.parseInt(matcher.group(1)) - 1 : next++;
                if (index >= 0 && index < items.size()) {
                    ItemStack stack = items.get(index);
                    line.add(helper.item(stack, 0.5f));
                    addText(helper, line, " " + stack.getHoverName().getString(), status);
                }
                pos = matcher.end();
            }
            addText(helper, line, pattern.substring(pos), status);
            if (line.isEmpty()) {
                line.add(helper.text(status.describe()));
            }
            return line;
        }

        private static void addText(IElementHelper helper, List<IElement> line, String text, FactoryStatus status) {
            if (!text.isEmpty()) {
                line.add(helper.text(new TextComponent(text).withStyle(status.color())));
            }
        }

        private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?s");
    }
}
