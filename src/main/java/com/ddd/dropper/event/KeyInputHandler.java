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

@EventBusSubscriber(modid = DropperMod.MOD_ID, value = Dist.CLIENT)
public class KeyInputHandler {
    private static final Lazy<KeyMapping> DROP_CONTAINER_KEY = Lazy.of(() -> new KeyMapping(
            "key.dropper.drop_container",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.dropper"
    ));
    private static final Lazy<KeyMapping> TOGGLE_WHITELIST_KEY = Lazy.of(() -> new KeyMapping(
            "key.dropper.toggle_whitelist",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.dropper"
    ));

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(DROP_CONTAINER_KEY.get());
        event.register(TOGGLE_WHITELIST_KEY.get());
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        // 取出按键 G：无论是方块还是实体，都发送包（由服务端决定是否支持）
        if (DROP_CONTAINER_KEY.get().consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            Entity targetedEntity = mc.crosshairPickEntity;
            PacketDistributor.sendToServer(new DropContainerPacket(targetedEntity));
        }
        // 白名单切换按键 H：仅用于方块白名单（实体不再需要白名单）
        if (TOGGLE_WHITELIST_KEY.get().consumeClick()) {
            PacketDistributor.sendToServer(new AddToWhitelistPacket());
        }
    }
}