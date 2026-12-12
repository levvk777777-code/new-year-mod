package com.newyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ScenePacket(int kind, String text, int a, int b, int c) implements CustomPacketPayload {
    public static final int BLACK = 1, FADE_IN = 2, FADE_OUT = 3, SUBTITLE = 4, WALK_ON = 5,
            WALK_OFF = 6, TITLE = 7, RESET = 8, MENU = 9, LETTER = 10,
            LOOK = 11, SLIP = 20, CAM = 12, CAM_OFF = 13, TASK = 14, FLASH = 15, CUTSCENE = 16, GAME = 17, BACKSTEP = 18, FLICKER = 19;

    public static final Type<ScenePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "scene"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScenePacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScenePacket::kind,
            ByteBufCodecs.STRING_UTF8, ScenePacket::text,
            ByteBufCodecs.VAR_INT, ScenePacket::a,
            ByteBufCodecs.VAR_INT, ScenePacket::b,
            ByteBufCodecs.VAR_INT, ScenePacket::c,
            ScenePacket::new);

    public static ScenePacket of(int kind) {
        return new ScenePacket(kind, "", 0, 0, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
