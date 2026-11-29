package se.puggan.factory.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;

/**
 * Client to server: the player toggled the enabled button.
 */
public record StateEnabledMessage(BlockPos pos, boolean enabled) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StateEnabledMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Factory.MOD_ID, "state_enabled"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StateEnabledMessage> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, StateEnabledMessage::pos,
            ByteBufCodecs.BOOL, StateEnabledMessage::enabled,
            StateEnabledMessage::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> apply(context.player() instanceof ServerPlayer sp ? sp : null));
    }

    private void apply(ServerPlayer player) {
        if (player == null) {
            Factory.LOGGER.error("StateEnabledMessage.handle() no sender");
            return;
        }

        Level world = player.level();
        if (!(player.containerMenu instanceof FactoryContainer fc)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() Container not opened");
            return;
        }

        FactoryEntity fi = fc.fInventory;
        BlockPos target = pos == null || pos.equals(BlockPos.ZERO) ? fi.getBlockPos() : pos;

        BlockState bs = world.getBlockState(target);
        if (!bs.hasProperty(FactoryBlock.enabledProperty)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() bad BS at " + target);
            return;
        }

        // A factory without a recipe can't be enabled (the client refuses too)
        boolean value = enabled && fi.hasRecipe();
        world.setBlockAndUpdate(target, bs.setValue(FactoryBlock.enabledProperty, value));

        fc.updateEnabled(false);
    }

    public static void sendToServer(BlockPos pos, boolean enabled) {
        ClientPacketDistributor.sendToServer(new StateEnabledMessage(pos == null ? BlockPos.ZERO : pos, enabled));
    }
}
