package se.puggan.factory.compat.jade;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.locale.Language;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

/**
 * Jade support: shows what a factory is doing ("Producing Stick", "Input empty: Oak Planks", ...).
 * Only loaded by Jade (the "jade" entrypoint on Fabric, the annotation on NeoForge), so Jade stays optional.
 */
@WailaPlugin("factory")
public class FactoryJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = new ResourceLocation("factory", "status");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(StatusData.INSTANCE, FactoryEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(StatusLine.INSTANCE, FactoryBlock.class);
    }

    /** Server side: sends the factory's status. (Jade wants data and tooltip providers to be separate.) */
    public enum StatusData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            FactoryStatus status = ((FactoryEntity) accessor.getBlockEntity()).getStatus();
            HolderLookup.Provider registries = accessor.getLevel().registryAccess();
            CompoundTag tag = new CompoundTag();
            tag.putInt("State", status.state().ordinal());
            tag.put("Item", status.item().saveOptional(registries));
            tag.put("Result", status.result().saveOptional(registries));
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
            HolderLookup.Provider registries = accessor.getLevel().registryAccess();
            return Optional.of(new FactoryStatus(states[state],
                    ItemStack.parseOptional(registries, tag.getCompound("Item")),
                    ItemStack.parseOptional(registries, tag.getCompound("Result"))));
        }
    }

    /** Client side: adds the status as one line. */
    public enum StatusLine implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            StatusData.decode(accessor).ifPresent(status -> {
                List<IElement> line = line(status);
                tooltip.add(line.getFirst());
                for (IElement element : line.subList(1, line.size())) {
                    tooltip.append(element);
                }
            });
        }

        /**
         * The translated text with an icon in front of each item name, e.g. "Missing [icon] Oak Planks
         * for [icon] Ladder". The translation decides the order, so each %s (or %1$s) is replaced in turn.
         */
        private static List<IElement> line(FactoryStatus status) {
            List<ItemStack> items = status.items();
            String pattern = Language.getInstance().getOrDefault(status.translationKey());
            List<IElement> line = new ArrayList<>();
            Matcher matcher = PLACEHOLDER.matcher(pattern);
            int pos = 0;
            int next = 0;
            while (matcher.find()) {
                addText(line, pattern.substring(pos, matcher.start()), status);
                int index = matcher.group(1) != null ? Integer.parseInt(matcher.group(1)) - 1 : next++;
                if (index >= 0 && index < items.size()) {
                    ItemStack stack = items.get(index);
                    line.add(IElementHelper.get().smallItem(stack));
                    addText(line, " " + stack.getHoverName().getString(), status);
                }
                pos = matcher.end();
            }
            addText(line, pattern.substring(pos), status);
            if (line.isEmpty()) {
                line.add(IElementHelper.get().text(status.describe()));
            }
            return line;
        }

        private static void addText(List<IElement> line, String text, FactoryStatus status) {
            if (!text.isEmpty()) {
                line.add(IElementHelper.get().text(Component.literal(text).withStyle(status.color())));
            }
        }

        private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?s");
    }
}
