package com.ddd.dropper.utils;

import com.ddd.dropper.config.Config;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 实体容器处理器
 * 集中管理所有支持的实体容器类型及其取出逻辑
 * 便于后续扩展新的实体容器
 */
public class EntityContainerHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger("dropper");

    /**
     * 判断实体是否为支持的容器类型
     * @param entity 目标实体
     * @return true 表示支持
     */
    public static boolean isSupportedContainer(Entity entity) {
        if (entity instanceof ChestBoat) return true;
        if (entity instanceof AbstractChestedHorse horse && horse.hasChest()) return true;
        return entity instanceof MinecartChest;
    }

    /**
     * 从实体中取出所有物品（仅对支持的实体生效）
     * @param player 玩家
     * @param entity 目标实体
     * @return true 表示执行了取出操作（无论是否有物品）
     */
    public static boolean tryExtractFromEntity(ServerPlayer player, Entity entity) {
        if (entity instanceof ChestBoat chestBoat) {
            return extractFromChestBoat(player, chestBoat);
        }
        if (entity instanceof AbstractChestedHorse horse && horse.hasChest()) {
            return extractFromChestedHorse(player, horse);
        }
        if (entity instanceof MinecartChest minecart) {
            return extractFromMinecart(player, minecart);
        }
        return false;
    }

    private static boolean extractFromChestBoat(ServerPlayer player, ChestBoat chestBoat) {
        int total = extractAllFromContainer(player, chestBoat);
        if (total > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从运输船中取出了 {} 个物品", player.getName().getString(), total);
        }
        return true;
    }

    private static boolean extractFromChestedHorse(ServerPlayer player, AbstractChestedHorse horse) {
        Container inventory = horse.getInventory();
        if (inventory == null) return false;

        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && !stack.is(Items.SADDLE)) { // 排除鞍
                ItemStack taken = inventory.removeItem(i, stack.getCount());
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    total += taken.getCount();
                }
            }
        }
        if (total > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从驮畜 {} 中取出了 {} 个物品（已排除鞍）",
                    player.getName().getString(), horse.getType().getDescriptionId(), total);
        }
        return true;
    }

    private static boolean extractFromMinecart(ServerPlayer player, MinecartChest minecart) {
        int total = extractAllFromContainer(player, minecart);
        if (total > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从运输矿车中取出了 {} 个物品", player.getName().getString(), total);
        }
        return true;
    }

    /**
     * 从任意 Container 中取出所有物品并掉落
     * @return 取出的物品总数
     */
    private static int extractAllFromContainer(ServerPlayer player, Container container) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
                ItemStack taken = container.removeItem(i, stack.getCount());
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    total += taken.getCount();
                }
            }
        }
        return total;
    }

    private static void dropItemAtPlayer(ServerPlayer player, ItemStack stack) {
        net.minecraft.world.entity.item.ItemEntity itemEntity = new net.minecraft.world.entity.item.ItemEntity(
                player.level(),
                player.getX(),
                player.getY(),
                player.getZ(),
                stack
        );
        itemEntity.setNoPickUpDelay();
        player.level().addFreshEntity(itemEntity);
    }
}