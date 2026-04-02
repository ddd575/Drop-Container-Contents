package com.ddd.dropper.network;

import com.ddd.dropper.DropperMod;
import com.ddd.dropper.utils.ContainerDropper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 触发容器取出的网络包
 * 可携带玩家瞄准的实体ID（用于实体容器），若为null则处理方块容器
 */
public record DropContainerPacket(@Nullable Integer entityId) implements CustomPacketPayload {
    public static final Type<DropContainerPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DropperMod.MOD_ID, "drop_container")
    );

    /**
     * 无参构造器，用于处理方块容器（向后兼容）
     */
    public DropContainerPacket() {
        this((Entity) null);
    }

    /**
     * 从实体构造包
     */
    public DropContainerPacket(@Nullable Entity entity) {
        this(entity != null ? entity.getId() : null);
    }

    public static final StreamCodec<FriendlyByteBuf, DropContainerPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBoolean(packet.entityId != null);
                if (packet.entityId != null) {
                    buf.writeInt(packet.entityId);
                }
            },
            buf -> {
                boolean hasEntity = buf.readBoolean();
                return new DropContainerPacket(hasEntity ? buf.readInt() : null);
            }
    );

    @Override
    public @NotNull Type<DropContainerPacket> type() {
        return TYPE;
    }

    /**
     * 服务端处理：根据携带的实体ID获取目标实体，并调用核心工具类
     */
    public static void handle(final DropContainerPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player instanceof ServerPlayer serverPlayer) {
                Entity targetEntity = null;
                if (packet.entityId != null) {
                    targetEntity = serverPlayer.level().getEntity(packet.entityId);
                }
                ContainerDropper.dropContainerContents(serverPlayer, targetEntity);
            }
        });
    }
}