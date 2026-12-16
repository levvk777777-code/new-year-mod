package com.newyear;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = NewYear.MODID)
public class Guards {
    /** В мире мода мобы не появляются вообще. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel sl && Scene.isSceneLevel(sl) && e.getEntity() instanceof Mob && !(e.getEntity() instanceof NpcEntity)) {
            e.setCanceled(true);
        }
    }

    private static void keepInModWorld(ServerPlayer sp) {
        if (Part2.onRespawn(sp)) return;
        ServerLevel sl = Scene.sceneLevel(sp.server);
        if (sl == null || Scene.isActive()) return;
        if (!Scene.nearScene(sp, sl)) Scene.toLobby(sp, sl);
    }

    /** Игрок всегда оказывается в мире мода (лобби), а не в обычном мире. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) keepInModWorld(sp);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) keepInModWorld(sp);
    }
}
