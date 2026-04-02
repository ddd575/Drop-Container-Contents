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

public record DropContainerPacket(@Nullable Integer entityId) implements CustomPacketPayload {
    public static final Type<DropContainerPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DropperMod.MOD_ID, "drop_container")
    );

    public DropContainerPacket() {
        this((Entity) null);
    }

    public DropContainerPacket(@Nullable Entity entity) {
        this(entity != null ? entity.getId() : null);
    }

    public static final StreamCodec<FriendlyByteBuf, DropContainerPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBoolean(packet.entityId != null);
                if (packet.entityId != null) buf.writeInt(packet.entityId);
            },
            buf -> new DropContainerPacket(buf.readBoolean() ? buf.readInt() : null)
    );

    @Override
    public @NotNull Type<DropContainerPacket> type() {
        return TYPE;
    }

    public static void handle(final DropContainerPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player instanceof ServerPlayer serverPlayer) {
                Entity targetEntity = packet.entityId != null ? serverPlayer.level().getEntity(packet.entityId) : null;
                ContainerDropper.dropContainerContents(serverPlayer, targetEntity);
            }
        });
    }
}