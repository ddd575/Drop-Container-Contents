package com.ddd.dropper.network;

import com.ddd.dropper.DropperMod;
import com.ddd.dropper.config.Config;
import com.ddd.dropper.utils.CapabilityHelper;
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
 * 切换白名单状态的网络包（添加/移除）
 * 使用统一的能力检测（任意方向），兼容所有模组容器
 */
public record AddToWhitelistPacket() implements CustomPacketPayload {
    private static final Logger LOGGER = LoggerFactory.getLogger("dropper");
    public static final Type<AddToWhitelistPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DropperMod.MOD_ID, "toggle_whitelist")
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
                toggleWhitelist(serverPlayer);
            }
        });
    }

    /**
     * 切换白名单的核心逻辑
     * 使用 CapabilityHelper 检测任意方向上的物品处理器能力
     */
    private static void toggleWhitelist(ServerPlayer player) {
        HitResult hitResult = player.pick(5.0D, 0.0F, false);
        if (!(hitResult instanceof BlockHitResult blockHit)) return;

        BlockPos pos = blockHit.getBlockPos();
        Level level = player.level();
        Block block = level.getBlockState(pos).getBlock();
        ResourceLocation blockId = block.builtInRegistryHolder().key().location();
        String blockIdStr = blockId.toString();

        // 统一检测：任意方向上有物品处理器即视为容器
        boolean hasCapability = CapabilityHelper.hasItemHandlerCapability(level, pos);
        if (!hasCapability) {
            player.sendSystemMessage(Component.translatable("message.dropper.not_a_container"));
            return;
        }

        // 获取方块的显示名称（本地化名称）
        Component blockDisplayName = block.getName();
        
        boolean success;
        if (Config.isInWhitelist(blockIdStr)) {
            success = Config.removeFromWhitelist(blockIdStr);
            if (success && Config.isInfoLoggingEnabled()) {
                LOGGER.info("从白名单移除容器: {}", blockIdStr);
            }
            player.sendSystemMessage(Component.translatable("message.dropper.removed_from_whitelist", blockDisplayName));
        } else {
            success = Config.addToWhitelist(blockIdStr);
            if (success && Config.isInfoLoggingEnabled()) {
                LOGGER.info("向白名单添加容器: {}", blockIdStr);
            }
            player.sendSystemMessage(Component.translatable("message.dropper.added_to_whitelist", blockDisplayName));
        }
    }
}