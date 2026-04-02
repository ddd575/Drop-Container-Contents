package com.ddd.dropper.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // ==================== 方块白名单 ====================
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLOCK_WHITELIST = BUILDER
            .comment("方块白名单，只有这些容器才能被取出物品", "格式: modid:blockid")
            .defineList("blockWhitelist",
                    Arrays.asList(
                            "minecraft:chest", "minecraft:trapped_chest", "minecraft:furnace",
                            "minecraft:blast_furnace", "minecraft:smoker", "minecraft:hopper",
                            "minecraft:dispenser", "minecraft:dropper", "minecraft:barrel",
                            "minecraft:shulker_box", "minecraft:ender_chest", "minecraft:brewing_stand",
                            "minecraft:chiseled_bookshelf"
                    ),
                    obj -> obj instanceof String && ((String) obj).matches("^[a-z0-9_.-]+:[a-z0-9_.-]+$"));

    // ==================== 日志开关 ====================
    public static final ModConfigSpec.BooleanValue ENABLE_DEBUG_LOGGING = BUILDER
            .comment("是否启用 DEBUG 级别日志输出")
            .define("enableDebugLogging", false);

    public static final ModConfigSpec.BooleanValue ENABLE_INFO_LOGGING = BUILDER
            .comment("是否启用 INFO 级别日志输出（关键操作）")
            .define("enableInfoLogging", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    // ==================== 方块白名单 API ====================
    public static List<? extends String> getBlockWhitelist() {
        return BLOCK_WHITELIST.get();
    }

    public static boolean isBlockInWhitelist(String blockId) {
        return BLOCK_WHITELIST.get().contains(blockId);
    }

    public static boolean addBlockToWhitelist(String blockId) {
        List<String> current = new ArrayList<>(BLOCK_WHITELIST.get());
        if (!current.contains(blockId)) {
            current.add(blockId);
            BLOCK_WHITELIST.set(current);
            return true;
        }
        return false;
    }

    public static boolean removeBlockFromWhitelist(String blockId) {
        List<String> current = new ArrayList<>(BLOCK_WHITELIST.get());
        if (current.remove(blockId)) {
            BLOCK_WHITELIST.set(current);
            return true;
        }
        return false;
    }

    // ==================== 日志 API ====================
    public static boolean isDebugLoggingEnabled() {
        return ENABLE_DEBUG_LOGGING.get();
    }

    public static boolean isInfoLoggingEnabled() {
        return ENABLE_INFO_LOGGING.get();
    }
}