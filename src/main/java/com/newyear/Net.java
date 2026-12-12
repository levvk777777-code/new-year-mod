package com.newyear;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = NewYear.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Net {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar reg = event.registrar("1");
        reg.playToServer(StartPacket.TYPE, StartPacket.CODEC,
                (p, ctx) -> Scene.requestStart((ServerPlayer) ctx.player(), p.withFriends()));
        reg.playToServer(ActionPacket.TYPE, ActionPacket.CODEC,
                (p, ctx) -> Part2.handleAction((ServerPlayer) ctx.player(), p));
        reg.playToClient(ScenePacket.TYPE, ScenePacket.CODEC,
                (p, ctx) -> ClientScene.handle(p));
    }
}
