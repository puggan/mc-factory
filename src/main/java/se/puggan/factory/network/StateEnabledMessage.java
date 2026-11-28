package se.puggan.factory.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;

public class StateEnabledMessage {
    private BlockPos pos;
    private final boolean enabled;

    public StateEnabledMessage(BlockPos pos, boolean enabled) {
        this.pos = pos;
        this.enabled = enabled;
    }

    public StateEnabledMessage(PacketByteBuf pb) {
        pos = pb.readBlockPos();
        enabled = pb.readBoolean();
    }

    public PacketByteBuf encode() {
        PacketByteBuf pb = new PacketByteBuf(Unpooled.buffer());
        encode(pb);
        return pb;
    }

    public void encode(PacketByteBuf pb) {
        pb.writeBlockPos(pos);
        pb.writeBoolean(enabled);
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

        if (!(player.currentScreenHandler instanceof FactoryContainer)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() Container not opened");
            return;
        }

        FactoryContainer fc = (FactoryContainer) player.currentScreenHandler;
        FactoryEntity fi = fc.fInventory;

        if (pos.equals(BlockPos.ZERO)) {
            pos = fi.getPos();
        }

        BlockState bs = world.getBlockState(pos);
        if (!bs.contains(FactoryBlock.enabledProperty)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() bad BS at " + pos.toString());
        }

        world.setBlockState(pos, bs.with(FactoryBlock.enabledProperty, enabled));

        fc.updateEnabled(false);
    }

    public static void sendToServer(BlockPos pos, boolean enabled) {
        StateEnabledMessage message = new StateEnabledMessage(pos, enabled);
        ClientPlayNetworking.send(Factory.factory_id, message.encode());
    }

    public static void receiveFromClient(MinecraftServer server, ServerPlayerEntity player, ServerPlayNetworkHandler handler, PacketByteBuf attachedData, PacketSender responseSender) {
        // Read on the network thread, act on the server thread
        StateEnabledMessage message = new StateEnabledMessage(attachedData);
        server.execute(() -> message.handle(player));
    }
}
