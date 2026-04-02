package com.ddd.dropper.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 模组配置管理类
 * 负责白名单持久化、日志开关（DEBUG / INFO）
 */
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // ==================== 配置项定义 ====================
    /**
     * 容器白名单（存储方块资源位置字符串，如 "minecraft:chest"）
     */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WHITELIST = BUILDER
            .comment("白名单列表，只有这些容器才能被取出物品",
                    "格式: modid:blockid，例如 minecraft:chest")
            .translation("config.dropper.whitelist")
            .defineList("whitelist",
                    Arrays.asList(
                            "minecraft:chest",
                            "minecraft:trapped_chest",
                            "minecraft:furnace",
                            "minecraft:blast_furnace",
                            "minecraft:smoker",
                            "minecraft:hopper",
                            "minecraft:dispenser",
                            "minecraft:dropper",
                            "minecraft:barrel",
                            "minecraft:shulker_box",
                            "minecraft:ender_chest",
                            "minecraft:brewing_stand",
                            "minecraft:chiseled_bookshelf"
                    ),
                    obj -> obj instanceof String && ((String) obj).matches("^[a-z0-9_.-]+:[a-z0-9_.-]+$"));

    /**
     * 调试日志开关（控制 DEBUG 级别输出）
     */
    public static final ModConfigSpec.BooleanValue ENABLE_DEBUG_LOGGING = BUILDER
            .comment("是否启用 DEBUG 级别日志输出")
            .translation("config.dropper.enable_debug_logging")
            .define("enableDebugLogging", false);

    /**
     * 信息日志开关（控制 INFO 级别输出）
     */
    public static final ModConfigSpec.BooleanValue ENABLE_INFO_LOGGING = BUILDER
            .comment("是否启用 INFO 级别日志输出（关键操作提示）")
            .translation("config.dropper.enable_info_logging")
            .define("enableInfoLogging", false);

    // 配置规范实例
    public static final ModConfigSpec SPEC = BUILDER.build();

    // ==================== 公共 API ====================
    /**
     * 获取白名单（不可变视图）
     */
    public static List<? extends String> getWhitelist() {
        return WHITELIST.get();
    }

    /**
     * 判断指定方块是否在白名单中
     */
    public static boolean isInWhitelist(String blockId) {
        return WHITELIST.get().contains(blockId);
    }

    /**
     * 将方块添加到白名单（若尚未存在）
     * @param blockId 方块资源位置字符串
     * @return true 表示添加成功，false 表示已存在
     */
    public static boolean addToWhitelist(String blockId) {
        List<String> current = new ArrayList<>(WHITELIST.get());
        if (!current.contains(blockId)) {
            current.add(blockId);
            WHITELIST.set(current);
            return true;
        }
        return false;
    }

    /**
     * 将方块从白名单中移除（若存在）
     * @param blockId 方块资源位置字符串
     * @return true 表示移除成功，false 表示不存在
     */
    public static boolean removeFromWhitelist(String blockId) {
        List<String> current = new ArrayList<>(WHITELIST.get());
        if (current.remove(blockId)) {
            WHITELIST.set(current);
            return true;
        }
        return false;
    }

    /**
     * 是否启用 DEBUG 日志
     */
    public static boolean isDebugLoggingEnabled() {
        return ENABLE_DEBUG_LOGGING.get();
    }

    /**
     * 是否启用 INFO 日志
     */
    public static boolean isInfoLoggingEnabled() {
        return ENABLE_INFO_LOGGING.get();
    }
}