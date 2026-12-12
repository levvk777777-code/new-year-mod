package com.newyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Действия игрока: 1 = взять деталь (a,b,c = координаты блока), 2 = мини-игра пройдена (a = номер). */
public record ActionPacket(int kind, int a, int b, int c) implements CustomPacketPayload {
    public static final Type<ActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionPacket::kind,
            ByteBufCodecs.VAR_INT, ActionPacket::a,
            ByteBufCodecs.VAR_INT, ActionPacket::b,
            ByteBufCodecs.VAR_INT, ActionPacket::c,
            ActionPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
