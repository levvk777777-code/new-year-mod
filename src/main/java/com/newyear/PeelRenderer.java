package com.newyear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** Кожурка лежит на земле плашмя, а в полёте вращается. */
public class PeelRenderer extends EntityRenderer<BananaPeelEntity> {
    private final ItemRenderer items;

    public PeelRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.items = ctx.getItemRenderer();
    }

    @Override
    public void render(BananaPeelEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.translate(0.0, 0.05, 0.0);
        boolean flying = e.getDeltaMovement().lengthSqr() > 0.0004;
        ps.mulPose(Axis.XP.rotationDegrees(90f));
        if (flying) ps.mulPose(Axis.ZP.rotationDegrees((e.tickCount + pt) * 25f));
        ps.scale(1.5f, 1.5f, 1.5f);
        items.renderStatic(e.getItem(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, buf, e.level(), e.getId());
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BananaPeelEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
