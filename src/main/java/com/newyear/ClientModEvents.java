package com.newyear;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.level.FoliageColor;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = NewYear.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tint) -> FoliageColor.getEvergreenColor(), ModBlocks.SOFT_LEAVES.get());
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.NPC.get(), ctx -> new NpcRenderer(ctx, false));
        e.registerEntityRenderer(ModEntities.ELF.get(), ctx -> new NpcRenderer(ctx, true));
        e.registerEntityRenderer(ModEntities.PEEL.get(), PeelRenderer::new);
    }
}
