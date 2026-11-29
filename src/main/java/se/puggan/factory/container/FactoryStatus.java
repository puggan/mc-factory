package se.puggan.factory.container;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * What a factory is doing right now, for block info mods (Jade, WTHIT). Worked out on the server by
 * FactoryEntity.getStatus(); the item is the result (producing, output full) or the missing ingredient.
 */
public record FactoryStatus(State state, ItemStack item) {
    public enum State {
        DISABLED(ChatFormatting.GRAY),
        NO_RECIPE(ChatFormatting.GRAY),
        OUTPUT_FULL(ChatFormatting.RED),
        INPUT_EMPTY(ChatFormatting.GOLD),
        PRODUCING(ChatFormatting.GREEN);

        public static final StreamCodec<ByteBuf, State> STREAM_CODEC =
                ByteBufCodecs.idMapper(index -> values()[index], State::ordinal);

        private final ChatFormatting color;

        State(ChatFormatting color) {
            this.color = color;
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, FactoryStatus> STREAM_CODEC = StreamCodec.composite(
            State.STREAM_CODEC, FactoryStatus::state,
            ItemStack.OPTIONAL_STREAM_CODEC, FactoryStatus::item,
            FactoryStatus::new);

    public static FactoryStatus of(State state) {
        return new FactoryStatus(state, ItemStack.EMPTY);
    }

    /** One line for the tooltip, e.g. "Input empty: Stick". */
    public Component describe() {
        String key = "factory.status." + state.name().toLowerCase(java.util.Locale.ROOT);
        Component text = item.isEmpty()
                ? Component.translatable(key)
                : Component.translatable(key, item.getHoverName());
        return text.copy().withStyle(state.color);
    }
}
