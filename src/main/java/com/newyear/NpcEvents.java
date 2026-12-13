package com.newyear;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = NewYear.MODID)
public class NpcEvents {
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (e.getHand() == InteractionHand.MAIN_HAND && e.getTarget() instanceof NpcEntity n
                && e.getEntity() instanceof ServerPlayer sp && Part2.onNpcInteract(sp, n)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        if (e.getTarget() instanceof NpcEntity n && e.getEntity() instanceof ServerPlayer sp) {
            e.setCanceled(true);
            Part2.onNpcHit(sp, n);
        }
    }
}
