package com.ddd.dropper.network;

import com.ddd.dropper.DropperMod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NetworkHandler {
    public static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(DropperMod.MOD_ID);
        registrar.playToServer(DropContainerPacket.TYPE, DropContainerPacket.STREAM_CODEC, DropContainerPacket::handle);
        registrar.playToServer(AddToWhitelistPacket.TYPE, AddToWhitelistPacket.STREAM_CODEC, AddToWhitelistPacket::handle);
    }
}