package se.puggan.factory.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class FactoryNetwork {
    public final static String VERSION = "3";

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(StateEnabledMessage.TYPE, StateEnabledMessage.STREAM_CODEC, StateEnabledMessage::handle);
    }
}
