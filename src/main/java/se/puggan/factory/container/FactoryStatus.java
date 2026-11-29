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
 * FactoryEntity.getStatus(). item is what the line is about: the result (producing), the output
 * (output full) or the missing ingredient (input empty); result is what the factory makes.
 */
public record FactoryStatus(State state, ItemStack item, ItemStack result) {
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
            ItemStack.OPTIONAL_STREAM_CODEC, FactoryStatus::result,
            FactoryStatus::new);

    public static FactoryStatus of(State state) {
        return new FactoryStatus(state, ItemStack.EMPTY, ItemStack.EMPTY);
    }

    /** The translation key; its %s are filled with items(), in order. */
    public String translationKey() {
        return "factory.status." + state.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The items the line mentions: none, one, or the missing ingredient and the result. */
    public java.util.List<ItemStack> items() {
        if (item.isEmpty()) {
            return java.util.List.of();
        }
        return state == State.INPUT_EMPTY ? java.util.List.of(item, result) : java.util.List.of(item);
    }

    public ChatFormatting color() {
        return state.color;
    }

    /** As plain text, e.g. "Missing Oak Planks for Ladder". */
    public Component describe() {
        Object[] names = items().stream().map(ItemStack::getHoverName).toArray();
        return Component.translatable(translationKey(), names).copy().withStyle(state.color);
    }
}
