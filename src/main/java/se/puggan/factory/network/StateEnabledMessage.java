package se.puggan.factory.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.PacketDistributor;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;

/**
 * Client to server: the player toggled the enabled button.
 */
public class StateEnabledMessage {
    private final BlockPos pos;
    private final boolean enabled;

    public StateEnabledMessage(BlockPos pos, boolean enabled) {
        this.pos = pos == null ? BlockPos.ZERO : pos;
        this.enabled = enabled;
    }

    public StateEnabledMessage(FriendlyByteBuf pb) {
        pos = pb.readBlockPos();
        enabled = pb.readBoolean();
    }

    public void encode(FriendlyByteBuf pb) {
        pb.writeBlockPos(pos);
        pb.writeBoolean(enabled);
    }

    /** Registered with consumerMainThread, so this runs on the server thread */
    public void handle(CustomPayloadEvent.Context context) {
        apply(context.getSender());
        context.setPacketHandled(true);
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
        FactoryNetwork.CHANNEL.send(new StateEnabledMessage(pos, enabled), PacketDistributor.SERVER.noArg());
    }
}
