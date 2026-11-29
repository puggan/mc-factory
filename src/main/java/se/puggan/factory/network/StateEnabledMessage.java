package se.puggan.factory.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.network.ClientSidePacketRegistry;
import net.fabricmc.fabric.api.network.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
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

    public void handle(PacketContext context) {
        Player player = context.getPlayer();

        if (player == null) {
            Factory.LOGGER.error("StateEnabledMessage.handle() no sender");
            return;
        }

        Level world = player.level;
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
        ClientSidePacketRegistry.INSTANCE.sendToServer(Factory.factory_id, message.encode());
    }

    public static void receiveFromClient(PacketContext packetContext, FriendlyByteBuf attachedData) {
        StateEnabledMessage message = new StateEnabledMessage(attachedData);
        message.handle(packetContext);
    }
}
