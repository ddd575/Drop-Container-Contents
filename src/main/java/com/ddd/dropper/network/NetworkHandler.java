package com.ddd.dropper.network;

import com.ddd.dropper.DropperMod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 网络包注册中心
 */
public class NetworkHandler {
    public static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(DropperMod.MOD_ID);
        // 注册取出包（客户端 → 服务端）
        registrar.playToServer(DropContainerPacket.TYPE, DropContainerPacket.STREAM_CODEC, DropContainerPacket::handle);
        // 注册白名单切换包（客户端 → 服务端）
        registrar.playToServer(AddToWhitelistPacket.TYPE, AddToWhitelistPacket.STREAM_CODEC, AddToWhitelistPacket::handle);
    }
}