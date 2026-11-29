package se.puggan.factory.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.SimpleChannel;
import se.puggan.factory.Factory;

public class FactoryNetwork {
    public final static int VERSION = 3;

    public final static SimpleChannel CHANNEL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(Factory.MOD_ID, "factory"))
            .networkProtocolVersion(VERSION)
            .simpleChannel()
            .messageBuilder(StateEnabledMessage.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(StateEnabledMessage::encode)
            .decoder(StateEnabledMessage::new)
            .consumerMainThread(StateEnabledMessage::handle)
            .add();

    /** Loads the class, so the channel is created during mod construction */
    public static void init() {
    }
}
