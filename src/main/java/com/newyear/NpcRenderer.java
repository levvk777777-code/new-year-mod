package com.newyear;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Дедо Мраз и его силуэт; slim=true для эльфов (тонкие руки). */
public class NpcRenderer extends HumanoidMobRenderer<NpcEntity, PlayerModel<NpcEntity>> {
    private static final ResourceLocation SANTA = ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "textures/entity/santa.png");
    private static final ResourceLocation SILHOUETTE = ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "textures/entity/silhouette.png");
    private static final ResourceLocation ELF = ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "textures/entity/elf.png");
    private final boolean elf;

    public NpcRenderer(EntityRendererProvider.Context ctx, boolean slim) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), 0.5F);
        this.elf = slim;
    }

    @Override
    public ResourceLocation getTextureLocation(NpcEntity entity) {
        if (elf) return ELF;
        return entity.getVariant() == 1 ? SILHOUETTE : SANTA;
    }
}
