package com.playerstats.fabric.network;

import com.playerstats.PlayerStats;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncConfigPacket(String configJson) implements CustomPacketPayload {

    public static final Type<SyncConfigPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlayerStats.MODID, "sync_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncConfigPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SyncConfigPacket::configJson,
            SyncConfigPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
