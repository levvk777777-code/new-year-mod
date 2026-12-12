package com.newyear;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class NpcRenderer extends HumanoidMobRenderer<NpcEntity, PlayerModel<NpcEntity>> {
    private static final ResourceLocation SANTA = ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "textures/entity/santa.png");
    private static final ResourceLocation SILHOUETTE = ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "textures/entity/silhouette.png");
    private static final ResourceLocation ELF = ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "textures/entity/elf.png");

    public NpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(NpcEntity entity) {
        return switch (entity.getVariant()) {
            case 1 -> SILHOUETTE;
            case 2 -> ELF;
            default -> SANTA;
        };
    }
}
