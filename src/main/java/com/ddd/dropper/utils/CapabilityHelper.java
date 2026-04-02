package com.ddd.dropper.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 能力检测辅助类
 * 确保所有容器检测逻辑一致
 */
public class CapabilityHelper {

    /**
     * 判断方块是否具有物品处理器能力（任意方向）
     * @param level 世界
     * @param pos   方块位置
     * @return true 表示存在物品处理器
     */
    public static boolean hasItemHandlerCapability(Level level, BlockPos pos) {
        return getItemHandler(level, pos) != null;
    }

    /**
     * 获取方块的物品处理器（优先无方向，再遍历所有方向）
     * @param level 世界
     * @param pos   方块位置
     * @return 物品处理器，如果没有则返回 null
     */
    public static IItemHandler getItemHandler(Level level, BlockPos pos) {
        // 先尝试无方向（大部分容器支持）
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, (Direction) null);
        if (handler != null) return handler;
        // 遍历所有方向
        for (Direction direction : Direction.values()) {
            handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, direction);
            if (handler != null) return handler;
        }
        return null;
    }
}