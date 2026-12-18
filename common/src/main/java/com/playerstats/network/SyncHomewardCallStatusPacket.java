package com.playerstats.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncHomewardCallStatusPacket(
        boolean isInterdimensional,
        int distance,
        int cost,
        boolean hasEnoughXp,
        boolean inRange,
        int maxRange,
        int cooldownSeconds,
        int iceActiveSeconds,
        int iceCooldownSeconds
) implements CustomPacketPayload {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("playerstats", "sync_homeward_call_status");
    public static final Type<SyncHomewardCallStatusPacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, SyncHomewardCallStatusPacket> CODEC =
            StreamCodec.of(SyncHomewardCallStatusPacket::encode, SyncHomewardCallStatusPacket::decode);

    private static void encode(FriendlyByteBuf buf, SyncHomewardCallStatusPacket msg) {
        buf.writeBoolean(msg.isInterdimensional);
        buf.writeInt(msg.distance);
        buf.writeInt(msg.cost);
        buf.writeBoolean(msg.hasEnoughXp);
        buf.writeBoolean(msg.inRange);
        buf.writeInt(msg.maxRange);
        buf.writeInt(msg.cooldownSeconds);
        buf.writeInt(msg.iceActiveSeconds);
        buf.writeInt(msg.iceCooldownSeconds);
    }

    private static SyncHomewardCallStatusPacket decode(FriendlyByteBuf buf) {
        return new SyncHomewardCallStatusPacket(
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
