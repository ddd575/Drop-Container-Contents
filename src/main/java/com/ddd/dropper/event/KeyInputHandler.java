package com.ddd.dropper.event;

import com.ddd.dropper.DropperMod;
import com.ddd.dropper.network.AddToWhitelistPacket;
import com.ddd.dropper.network.DropContainerPacket;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端按键绑定与事件处理
 * 支持对实体容器（运输船、驮畜）和方块容器的操作
 */
@EventBusSubscriber(modid = DropperMod.MOD_ID, value = Dist.CLIENT)
public class KeyInputHandler {
    // 取出容器物品按键（默认 G）
    private static final Lazy<KeyMapping> DROP_CONTAINER_KEY = Lazy.of(() -> new KeyMapping(
            "key.dropper.drop_container",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.dropper"
    ));
    // 添加/移除白名单按键（默认 H，仅作用于方块容器）
    private static final Lazy<KeyMapping> TOGGLE_WHITELIST_KEY = Lazy.of(() -> new KeyMapping(
            "key.dropper.toggle_whitelist",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.dropper"
    ));

    /**
     * 注册按键绑定
     */
    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(DROP_CONTAINER_KEY.get());
        event.register(TOGGLE_WHITELIST_KEY.get());
    }

    /**
     * 游戏内按键监听（仅在客户端生效）
     * 同时获取玩家瞄准的实体和方块，并分别处理
     */
    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        // 取出按键
        if (DROP_CONTAINER_KEY.get().consumeClick()) {
            // 获取玩家当前瞄准的实体（可为 null）
            Minecraft mc = Minecraft.getInstance();
            Entity targetedEntity = mc.crosshairPickEntity;
            PacketDistributor.sendToServer(new DropContainerPacket(targetedEntity));
        }
        // 白名单切换按键（仅作用于方块，实体容器暂不支持白名单）
        if (TOGGLE_WHITELIST_KEY.get().consumeClick()) {
            PacketDistributor.sendToServer(new AddToWhitelistPacket());
        }
    }
}