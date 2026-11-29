package se.puggan.factory.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

    public StateEnabledMessage(FriendlyByteBuf pb) {
        pos = pb.readBlockPos();
        enabled = pb.readBoolean();
    }

    public FriendlyByteBuf encode() {
        FriendlyByteBuf pb = new FriendlyByteBuf(Unpooled.buffer());
        encode(pb);
        return pb;
    }

    public void encode(FriendlyByteBuf pb) {
        pb.writeBlockPos(pos);
        pb.writeBoolean(enabled);
    }

    public void handle(Player player) {

        if (player == null) {
            Factory.LOGGER.error("StateEnabledMessage.handle() no sender");
            return;
        }

        Level world = player.getLevel();
        if (world.isClientSide) {
            Factory.LOGGER.error("StateEnabledMessage.handle() is not server");
            return;
        }

        if (!(player.containerMenu instanceof FactoryContainer)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() Container not opened");
            return;
        }

        FactoryContainer fc = (FactoryContainer) player.containerMenu;
        FactoryEntity fi = fc.fInventory;

        if (pos.equals(BlockPos.ZERO)) {
            pos = fi.getBlockPos();
        }

        BlockState bs = world.getBlockState(pos);
        if (!bs.hasProperty(FactoryBlock.enabledProperty)) {
            Factory.LOGGER.error("StateEnabledMessage.handle() bad BS at " + pos.toString());
        }

        // A factory without a recipe can't be enabled (the client refuses too)
        boolean value = enabled && fi.hasRecipe();
        world.setBlockAndUpdate(pos, bs.setValue(FactoryBlock.enabledProperty, value));

        fc.updateEnabled(false);
    }

    public static void sendToServer(BlockPos pos, boolean enabled) {
        StateEnabledMessage message = new StateEnabledMessage(pos, enabled);
        ClientPlayNetworking.send(Factory.factory_id, message.encode());
    }

    public static void receiveFromClient(MinecraftServer server, ServerPlayer player, ServerGamePacketListenerImpl handler, FriendlyByteBuf attachedData, PacketSender responseSender) {
        // Read on the network thread, act on the server thread
        StateEnabledMessage message = new StateEnabledMessage(attachedData);
        server.execute(() -> message.handle(player));
    }
}
