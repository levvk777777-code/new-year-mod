package com.newyear;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = NewYear.MODID)
public class Guards {
    /** В измерении New Year мобы не появляются вообще. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel sl && sl.dimension() == Scene.DIM && e.getEntity() instanceof Mob) {
            e.setCanceled(true);
        }
    }

    /** Если игрок остался в измерении сцены (вышел во время неё), вернуть его в обычный мир. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && sp.level().dimension() == Scene.DIM && !Scene.isActive()) {
            ServerLevel ow = sp.server.overworld();
            BlockPos top = ow.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, ow.getSharedSpawnPos());
            sp.teleportTo(ow, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0.0F, 0.0F);
        }
    }
}
