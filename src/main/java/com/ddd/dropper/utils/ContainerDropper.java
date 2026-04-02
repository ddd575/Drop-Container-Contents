package com.ddd.dropper.utils;

import com.ddd.dropper.config.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;

/**
 * 容器物品取出核心工具类
 * 方块容器：通过 IItemHandler 能力，熔炉类只取出输出槽，其他取出所有槽。
 * 特殊处理：末影箱、雕纹书架。
 * 实体容器：委托给 EntityContainerHandler 处理。
 */
public class ContainerDropper {
    private static final Logger LOGGER = LoggerFactory.getLogger("dropper");
    private static final String ENDER_CHEST_ID = "minecraft:ender_chest";
    private static final String CHISELED_BOOKSHELF_ID = "minecraft:chiseled_bookshelf";

    public static void dropContainerContents(ServerPlayer player, @Nullable Entity targetedEntity) {
        // 优先处理实体容器（委托给 EntityContainerHandler）
        if (targetedEntity != null && EntityContainerHandler.tryExtractFromEntity(player, targetedEntity)) {
            return;
        }
        // 处理方块容器
        dropFromBlock(player);
    }

    // ==================== 方块容器处理 ====================

    private static void dropFromBlock(ServerPlayer player) {
        HitResult hitResult = player.pick(5.0D, 0.0F, false);
        if (!(hitResult instanceof BlockHitResult blockHit)) return;

        BlockPos pos = blockHit.getBlockPos();
        Level level = player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return;

        ResourceLocation blockId = level.getBlockState(pos).getBlock().builtInRegistryHolder().key().location();
        String blockIdStr = blockId.toString();

        if (!Config.isBlockInWhitelist(blockIdStr)) {
            logDebug("方块 {} 不在白名单中，跳过", blockIdStr);
            return;
        }

        // 特殊处理末影箱
        if (blockIdStr.equals(ENDER_CHEST_ID)) {
            processEnderChest(player);
            return;
        }
        // 特殊处理雕纹书架
        if (blockIdStr.equals(CHISELED_BOOKSHELF_ID)) {
            processChiseledBookshelf(player, level, pos);
            return;
        }

        IItemHandler itemHandler = getItemHandler(level, pos);
        if (itemHandler == null) {
            logDebug("无法获取物品处理器，方块: {}", blockIdStr);
            return;
        }

        logDebug("处理容器: {}，槽位数: {}", blockIdStr, itemHandler.getSlots());

        int itemsDropped;
        // 熔炉类容器只取出输出槽（通过方块实体类型判断，更可靠）
        if (blockEntity instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity) {
            itemsDropped = processFurnaceOutput(player, itemHandler);
        } else {
            itemsDropped = processAllSlots(player, itemHandler);
        }

        if (itemsDropped > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从 {} 中取出了 {} 个物品",
                    player.getName().getString(), blockIdStr, itemsDropped);
        }
    }

    /**
     * 处理熔炉类容器：只取出输出槽（槽位索引 2）
     */
    private static int processFurnaceOutput(ServerPlayer player, IItemHandler itemHandler) {
        final int OUTPUT_SLOT = 2;
        if (itemHandler.getSlots() <= OUTPUT_SLOT) {
            logDebug("熔炉处理器槽位数不足，实际: {}", itemHandler.getSlots());
            return 0;
        }
        ItemStack outputStack = itemHandler.getStackInSlot(OUTPUT_SLOT);
        if (outputStack.isEmpty()) {
            logDebug("输出槽为空");
            return 0;
        }
        logDebug("取出输出槽物品: {} x {}", outputStack.getItem().getDescriptionId(), outputStack.getCount());
        ItemStack taken = itemHandler.extractItem(OUTPUT_SLOT, outputStack.getCount(), false);
        if (!taken.isEmpty()) {
            dropItemAtPlayer(player, taken);
            return taken.getCount();
        }
        return 0;
    }

    /**
     * 处理普通容器：取出所有非空槽位的物品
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
        }
    }

    private static void processChiseledBookshelf(ServerPlayer player, Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ChiseledBookShelfBlockEntity bookshelf)) {
            logDebug("雕纹书架方块实体类型错误");
            return;
        }
        int totalDropped = 0;
        for (int slot = 0; slot < bookshelf.getContainerSize(); slot++) {
            ItemStack stack = bookshelf.getItem(slot);
            if (!stack.isEmpty()) {
                ItemStack taken = bookshelf.removeItem(slot, stack.getCount());
                if (!taken.isEmpty()) {
                    dropItemAtPlayer(player, taken);
                    totalDropped += taken.getCount();
                }
            }
        }
        if (totalDropped > 0 && Config.isInfoLoggingEnabled()) {
            LOGGER.info("玩家 {} 从雕纹书架中取出了 {} 本书", player.getName().getString(), totalDropped);
        }
    }

    @Nullable
    private static IItemHandler getItemHandler(Level level, BlockPos pos) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, (Direction) null);
        if (handler != null && handler.getSlots() > 0) {
            logDebug("通过无方向获取处理器成功，槽位数: {}", handler.getSlots());
            return handler;
        }
        for (Direction direction : Direction.values()) {
            handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, direction);
            if (handler != null && handler.getSlots() > 0) {
                logDebug("通过方向 {} 获取处理器成功，槽位数: {}", direction, handler.getSlots());
                return handler;
            }
        }
        return null;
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

    private static void logDebug(String message, Object... args) {
        if (Config.isDebugLoggingEnabled()) {
            LOGGER.debug(message, args);
        }
    }
}