package com.newyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record StartPacket(boolean withFriends) implements CustomPacketPayload {
    public static final Type<StartPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "start"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StartPacket> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, StartPacket::withFriends, StartPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
