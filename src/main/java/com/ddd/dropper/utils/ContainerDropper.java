package com.ddd.dropper.utils;

import com.ddd.dropper.config.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 容器物品取出核心工具类
 * 支持：
 * - 普通方块容器（通过 IItemHandler Capability，兼容所有模组）
 * - 末影箱（特殊处理，操作玩家末影箱物品栏）
 * - 雕纹书架（特殊处理，通过原版 API 取书）
 * - 实体容器：运输船、驮畜（自动排除鞍）
 */
public class ContainerDropper {
    private static final Logger LOGGER = LoggerFactory.getLogger("dropper");
    private static final String ENDER_CHEST_ID = "minecraft:ender_chest";
    private static final String CHISELED_BOOKSHELF_ID = "minecraft:chiseled_bookshelf";

    /**
     * 入口方法：根据瞄准目标（实体或方块）取出物品
     * @param player         服务端玩家
     * @param targetedEntity 玩家瞄准的实体（可能为 null）
     */
    public static void dropContainerContents(ServerPlayer player, @Nullable Entity targetedEntity) {
        // 优先处理实体容器
        if (targetedEntity != null && tryDropFromEntity(player, targetedEntity)) {
            return;
        }
        // 回退处理方块容器
        dropFromBlock(player);
    }

    // ==================== 实体容器处理 ====================

    /**
     * 尝试从实体中取出物品
     * @return true 表示成功处理了某个实体容器
     */
    private static boolean tryDropFromEntity(ServerPlayer player, Entity entity) {
        // 运输船（ChestBoat）
        if (entity instanceof ChestBoat chestBoat) {
            return processChestBoat(player, chestBoat);
        }
        // 驮畜：驴、骡、羊驼（必须已装备箱子），排除鞍
        if (entity instanceof AbstractChestedHorse horse && horse.hasChest()) {
            return processChestedHorse(player, horse);
        }
        // 其他实体：通过 Capability 获取物品处理器
        IItemHandler itemHandler = entity.getCapability(Capabilities.ItemHandler.ENTITY);
        if (itemHandler != null) {
            logDebug("通过 Capability 从实体 {} 获取物品处理器", entity.getType().getDescriptionId());
            int dropped = processAllSlots(player, itemHandler);
            if (dropped > 0 && Config.isInfoLoggingEnabled()) {
                LOGGER.info("玩家 {} 从实体 {} 中取出了 {} 个物品",
                        player.getName().getString(), entity.getType().getDescriptionId(), dropped);
            }
            return true;
        }
        return false;
    }

    /**
     * 处理运输船（ChestBoat）的容器
     */
    private static boolean processChestBoat(ServerPlayer player, ChestBoat chestBoat) {
        int totalDropped = 0;
        for (int i = 0; i < chestBoat.getContainerSize(); i++) {
            ItemStack stack = chestBoat.getItem(i);
            if (!stack.isEmpty()) {
                ItemStack taken = chestBoat.removeItem(i, stack.getCount());
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    totalDropped += taken.getCount();
                }
            }
        }
        if (totalDropped > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从运输船中取出了 {} 个物品", player.getName().getString(), totalDropped);
        }
        return true;
    }

    /**
     * 处理驮畜（驴/骡/羊驼）的箱子物品栏，自动排除鞍
     */
    private static boolean processChestedHorse(ServerPlayer player, AbstractChestedHorse horse) {
        Container inventory = horse.getInventory();
        if (inventory == null) return false;

        int totalDropped = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            // 排除鞍（马鞍不能被取出）
            if (!stack.isEmpty() && !stack.is(Items.SADDLE)) {
                ItemStack taken = inventory.removeItem(i, stack.getCount());
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    totalDropped += taken.getCount();
                }
            }
        }
        if (totalDropped > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从驮畜 {} 中取出了 {} 个物品（已排除鞍）",
                    player.getName().getString(), horse.getType().getDescriptionId(), totalDropped);
        }
        return true;
    }

    // ==================== 方块容器处理 ====================

    /**
     * 处理玩家瞄准的方块容器
     * 支持：末影箱（特殊处理）、雕纹书架（特殊处理）、以及所有具有 IItemHandler 能力的方块
     */
    private static void dropFromBlock(ServerPlayer player) {
        HitResult hitResult = player.pick(5.0D, 0.0F, false);
        if (!(hitResult instanceof BlockHitResult blockHit)) return;

        BlockPos pos = blockHit.getBlockPos();
        Level level = player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return;

        // 获取方块标识符
        ResourceLocation blockId = level.getBlockState(pos).getBlock().builtInRegistryHolder().key().location();
        String blockIdStr = blockId.toString();

        // 白名单检查
        if (!Config.isInWhitelist(blockIdStr)) {
            logDebug("方块 {} 不在白名单中，跳过", blockIdStr);
            return;
        }

        // 根据方块类型分发到不同的处理逻辑
        if (blockIdStr.equals(ENDER_CHEST_ID)) {
            processEnderChest(player);
        } else if (blockIdStr.equals(CHISELED_BOOKSHELF_ID)) {
            processChiseledBookshelf(player, level, pos);
        } else {
            // 通用处理：通过 IItemHandler 能力获取物品处理器
            IItemHandler itemHandler = getItemHandler(level, pos);
            if (itemHandler == null) {
                logDebug("无法获取物品处理器，方块: {}", blockIdStr);
                return;
            }
            logDebug("处理容器: {}，槽位数: {}", blockIdStr, itemHandler.getSlots());
            int itemsDropped = processAllSlots(player, itemHandler);
            if (itemsDropped > 0 && Config.isInfoLoggingEnabled()) {
                LOGGER.info("玩家 {} 从 {} 中取出了 {} 个物品",
                        player.getName().getString(), blockIdStr, itemsDropped);
            }
        }
    }

    /**
     * 特殊处理：末影箱
     * 末影箱的物品栏存储在玩家身上，而不是方块实体中
     */
    private static void processEnderChest(ServerPlayer player) {
        Container enderChestInventory = player.getEnderChestInventory();
        int totalDropped = 0;
        for (int i = 0; i < enderChestInventory.getContainerSize(); i++) {
            ItemStack stack = enderChestInventory.getItem(i);
            if (!stack.isEmpty()) {
                ItemStack taken = enderChestInventory.removeItem(i, stack.getCount());
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    totalDropped += taken.getCount();
                }
            }
        }
        if (totalDropped > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从末影箱中取出了 {} 个物品", player.getName().getString(), totalDropped);
        } else {
            logDebug("末影箱为空，无物品取出");
        }
    }

    /**
     * 特殊处理：雕纹书架
     * 雕纹书架没有实现 IItemHandler，需要通过原生的 ChiseledBookShelfBlockEntity API 取书
     */
    private static void processChiseledBookshelf(ServerPlayer player, Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof ChiseledBookShelfBlockEntity bookshelf)) {
            logDebug("雕纹书架方块实体类型错误");
            return;
        }

        int totalDropped = 0;
        // 获取书架的槽位数量（固定为6个槽位，对应6个布尔属性）
        int slotCount = bookshelf.getContainerSize(); // 实际返回6
        for (int slot = 0; slot < slotCount; slot++) {
            ItemStack stack = bookshelf.getItem(slot);
            if (!stack.isEmpty()) {
                // 取出整个槽位的物品
                ItemStack taken = bookshelf.removeItem(slot, stack.getCount());
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    totalDropped += taken.getCount();
                }
            }
        }

        if (totalDropped > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从雕纹书架中取出了 {} 本书", player.getName().getString(), totalDropped);
        } else {
            logDebug("雕纹书架中没有书");
        }
    }

    /**
     * 获取方块的物品处理器（通用方法）
     * 优先尝试无方向，再遍历所有方向
     * @return 物品处理器，如果没有则返回 null
     */
    @Nullable
    private static IItemHandler getItemHandler(Level level, BlockPos pos) {
        // 尝试无方向（大部分容器支持）
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, (Direction) null);
        if (handler != null && handler.getSlots() > 0) {
            logDebug("通过无方向获取处理器成功，槽位数: {}", handler.getSlots());
            return handler;
        }
        // 遍历所有方向
        for (Direction direction : Direction.values()) {
            handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, direction);
            if (handler != null && handler.getSlots() > 0) {
                logDebug("通过方向 {} 获取处理器成功，槽位数: {}", direction, handler.getSlots());
                return handler;
            }
        }
        return null;
    }

    /**
     * 处理容器的所有槽位（通过 IItemHandler）
     * @return 取出的物品总数
     */
    private static int processAllSlots(ServerPlayer player, IItemHandler itemHandler) {
        int totalDropped = 0;
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack stack = itemHandler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                ItemStack taken = itemHandler.extractItem(i, stack.getCount(), false);
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    totalDropped += taken.getCount();
                }
            }
        }
        return totalDropped;
    }

    // ==================== 辅助方法 ====================

    /**
     * 在玩家位置生成掉落物实体
     */
    private static void dropItemAtPlayer(ServerPlayer player, ItemStack stack) {
        net.minecraft.world.entity.item.ItemEntity itemEntity = new net.minecraft.world.entity.item.ItemEntity(
                player.level(),
                player.getX(),
                player.getY(),
                player.getZ(),
                stack
        );
        itemEntity.setNoPickUpDelay(); // 延迟拾取，避免立即捡回
        player.level().addFreshEntity(itemEntity);
    }

    /**
     * 条件 DEBUG 日志输出（受 config 开关控制）
     */
    private static void logDebug(String message, Object... args) {
        if (Config.isDebugLoggingEnabled()) {
            LOGGER.debug(message, args);
        }
    }
}