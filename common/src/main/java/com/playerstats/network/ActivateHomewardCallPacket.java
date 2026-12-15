package com.playerstats.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ActivateHomewardCallPacket() implements CustomPacketPayload {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("playerstats", "activate_homeward_call");
    public static final Type<ActivateHomewardCallPacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, ActivateHomewardCallPacket> CODEC =
            StreamCodec.of((buf, val) -> {}, buf -> new ActivateHomewardCallPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
