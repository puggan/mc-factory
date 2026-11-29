package se.puggan.factory.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;

/**
 * Client to server: the player toggled the enabled button.
 */
public record StateEnabledMessage(BlockPos pos, boolean enabled) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StateEnabledMessage> ID = new CustomPacketPayload.Type<>(Factory.factory_id);
    public static final StreamCodec<RegistryFriendlyByteBuf, StateEnabledMessage> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, StateEnabledMessage::pos,
            ByteBufCodecs.BOOL, StateEnabledMessage::enabled,
            StateEnabledMessage::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handle(Player player) {
        if (player == null) {
            Factory.LOGGER.error("StateEnabledMessage.handle() no sender");
            return;
        }

        Level world = player.level();
        if (world.isClientSide()) {
            Factory.LOGGER.error("StateEnabledMessage.handle() is not server");
            return;
        }

        if (!(player.containerMenu instanceof FactoryContainer fc)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() Container not opened");
            return;
        }

        FactoryEntity fi = fc.fInventory;
        BlockPos target = pos.equals(BlockPos.ZERO) ? fi.getBlockPos() : pos;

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
        ClientPlayNetworking.send(new StateEnabledMessage(pos, enabled));
    }

    /** Fabric runs play payload handlers on the server thread. */
    public static void receiveFromClient(StateEnabledMessage message, ServerPlayNetworking.Context context) {
        message.handle(context.player());
    }
}
