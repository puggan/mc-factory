package se.puggan.factory.compat.jade;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.locale.Language;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryStatus;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;

/**
 * Jade support: shows what a factory is doing ("Producing Stick", "Input empty: Oak Planks", ...).
 * Only loaded by Jade (the "jade" entrypoint on Fabric, the annotation on NeoForge), so Jade stays optional.
 */
@WailaPlugin("factory")
public class FactoryJadePlugin implements IWailaPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath("factory", "status");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(StatusData.INSTANCE, FactoryEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(StatusLine.INSTANCE, FactoryBlock.class);
    }

    /** Server side: sends the factory's status. (Jade wants data and tooltip providers to be separate.) */
    public enum StatusData implements StreamServerDataProvider<BlockAccessor, FactoryStatus> {
        INSTANCE;

        @Override
        public Identifier getUid() {
            return UID;
        }

        @Override
        public FactoryStatus streamData(BlockAccessor accessor) {
            return ((FactoryEntity) accessor.getBlockEntity()).getStatus();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FactoryStatus> streamCodec() {
            return FactoryStatus.STREAM_CODEC;
        }
    }

    /** Client side: adds the status as one line. */
    public enum StatusLine implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public Identifier getUid() {
            return UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            StatusData.INSTANCE.decodeFromData(accessor).ifPresent(status -> {
                List<Element> line = line(status);
                tooltip.add(line.getFirst());
                for (Element element : line.subList(1, line.size())) {
                    tooltip.append(element);
                }
            });
        }

        /**
         * The translated text with an icon in front of each item name, e.g. "Missing [icon] Oak Planks
         * for [icon] Ladder". The translation decides the order, so each %s (or %1$s) is replaced in turn.
         */
        private static List<Element> line(FactoryStatus status) {
            List<ItemStack> items = status.items();
            String pattern = Language.getInstance().getOrDefault(status.translationKey());
            List<Element> line = new ArrayList<>();
            Matcher matcher = PLACEHOLDER.matcher(pattern);
            int pos = 0;
            int next = 0;
            while (matcher.find()) {
                addText(line, pattern.substring(pos, matcher.start()), status);
                int index = matcher.group(1) != null ? Integer.parseInt(matcher.group(1)) - 1 : next++;
                if (index >= 0 && index < items.size()) {
                    ItemStack stack = items.get(index);
                    line.add(JadeUI.smallItem(stack).alignSelfCenter());
                    addText(line, " " + stack.getHoverName().getString(), status);
                }
                pos = matcher.end();
            }
            addText(line, pattern.substring(pos), status);
            if (line.isEmpty()) {
                line.add(JadeUI.text(status.describe()));
            }
            return line;
        }

        private static void addText(List<Element> line, String text, FactoryStatus status) {
            if (!text.isEmpty()) {
                line.add(JadeUI.text(Component.literal(text).withStyle(status.color())).alignSelfCenter());
            }
        }

        private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?s");
    }
}
