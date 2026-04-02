package com.ddd.dropper.network;

import com.ddd.dropper.DropperMod;
import com.ddd.dropper.config.Config;
import com.ddd.dropper.utils.CapabilityHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 切换方块白名单的网络包
 * 聊天消息带有颜色区分：添加（绿色）、移除（红色）、非容器（黄色）
 */
public record AddToWhitelistPacket() implements CustomPacketPayload {
    private static final Logger LOGGER = LoggerFactory.getLogger("dropper");
    public static final Type<AddToWhitelistPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DropperMod.MOD_ID, "toggle_block_whitelist")
    );
    public static final StreamCodec<FriendlyByteBuf, AddToWhitelistPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {},
            buf -> new AddToWhitelistPacket()
    );

    @Override
    public @NotNull Type<AddToWhitelistPacket> type() {
        return TYPE;
    }

    public static void handle(final AddToWhitelistPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player instanceof ServerPlayer serverPlayer) {
                toggleBlockWhitelist(serverPlayer);
            }
        });
    }

    private static void toggleBlockWhitelist(ServerPlayer player) {
        HitResult hitResult = player.pick(5.0D, 0.0F, false);
        if (!(hitResult instanceof BlockHitResult blockHit)) return;

        BlockPos pos = blockHit.getBlockPos();
        Level level = player.level();
        Block block = level.getBlockState(pos).getBlock();
        ResourceLocation blockId = block.builtInRegistryHolder().key().location();
        String blockIdStr = blockId.toString();

        boolean hasCapability = CapabilityHelper.hasItemHandlerCapability(level, pos);
        if (!hasCapability) {
            // 黄色提示：目标不是容器
            player.sendSystemMessage(
                    Component.translatable("message.dropper.not_a_container")
                            .withStyle(ChatFormatting.YELLOW)
            );
            return;
        }

        Component displayName = block.getName();
        boolean success;
        if (Config.isBlockInWhitelist(blockIdStr)) {
            success = Config.removeBlockFromWhitelist(blockIdStr);
            if (success) {
                if (Config.isInfoLoggingEnabled()) {
                    LOGGER.info("从方块白名单移除: {}", blockIdStr);
                }
                // 红色消息：已移除
                player.sendSystemMessage(
                        Component.translatable("message.dropper.removed_from_whitelist", displayName)
                                .withStyle(ChatFormatting.RED)
                );
            }
        } else {
            success = Config.addBlockToWhitelist(blockIdStr);
            if (success) {
                if (Config.isInfoLoggingEnabled()) {
                    LOGGER.info("向方块白名单添加: {}", blockIdStr);
                }
                // 绿色消息：已添加
                player.sendSystemMessage(
                        Component.translatable("message.dropper.added_to_whitelist", displayName)
                                .withStyle(ChatFormatting.GREEN)
                );
            }
        }
    }
}