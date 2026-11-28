package se.puggan.factory.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;

/**
 * Client to server: the player toggled the enabled button.
 */
public record StateEnabledMessage(BlockPos pos, boolean enabled) implements CustomPayload {
    public static final CustomPayload.Id<StateEnabledMessage> ID = new CustomPayload.Id<>(Factory.factory_id);
    public static final PacketCodec<RegistryByteBuf, StateEnabledMessage> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, StateEnabledMessage::pos,
            PacketCodecs.BOOL, StateEnabledMessage::enabled,
            StateEnabledMessage::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public void handle(PlayerEntity player) {
        if (player == null) {
            Factory.LOGGER.error("StateEnabledMessage.handle() no sender");
            return;
        }

        World world = player.getWorld();
        if (world.isClient) {
            Factory.LOGGER.error("StateEnabledMessage.handle() is not server");
            return;
        }

        if (!(player.currentScreenHandler instanceof FactoryContainer fc)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() Container not opened");
            return;
        }

        FactoryEntity fi = fc.fInventory;
        BlockPos target = pos.equals(BlockPos.ZERO) ? fi.getPos() : pos;

        BlockState bs = world.getBlockState(target);
        if (!bs.contains(FactoryBlock.enabledProperty)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() bad BS at " + target);
            return;
        }

        world.setBlockState(target, bs.with(FactoryBlock.enabledProperty, enabled));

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
