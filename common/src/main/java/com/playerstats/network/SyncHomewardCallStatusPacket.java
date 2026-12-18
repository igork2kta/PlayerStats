package com.playerstats.network;

import net.minecraft.network.FriendlyByteBuf;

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
) {
    public static void encode(SyncHomewardCallStatusPacket msg, FriendlyByteBuf buf) {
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

    public static SyncHomewardCallStatusPacket decode(FriendlyByteBuf buf) {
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
}
