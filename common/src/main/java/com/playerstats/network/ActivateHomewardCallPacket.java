package com.playerstats.network;

import net.minecraft.network.FriendlyByteBuf;

public class ActivateHomewardCallPacket {

    public ActivateHomewardCallPacket() {
    }

    public static void encode(ActivateHomewardCallPacket msg, FriendlyByteBuf buf) {
    }

    public static ActivateHomewardCallPacket decode(FriendlyByteBuf buf) {
        return new ActivateHomewardCallPacket();
    }
}
