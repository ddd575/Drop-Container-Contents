package com.ddd.dropper;

import com.ddd.dropper.network.NetworkHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import com.ddd.dropper.config.Config;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * 模组主类
 * 注意：不指定 dist，模组需要同时在客户端和服务端加载
 */
@Mod(DropperMod.MOD_ID)
public class DropperMod {
    public static final String MOD_ID = "dropper";

    public DropperMod(IEventBus modEventBus, ModContainer container) {
        // 注册网络包处理器（监听模组总线）
        modEventBus.addListener(NetworkHandler::onRegisterPayloadHandlers);
        // 注册配置界面（客户端）
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        // 注册通用配置
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}