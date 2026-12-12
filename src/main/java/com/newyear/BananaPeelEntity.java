package com.newyear;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Летит, падает на землю и лежит; кто наступит, тот поскользнётся. */
public class BananaPeelEntity extends ThrowableItemProjectile {
    private boolean landed;
    private int life;

    public BananaPeelEntity(EntityType<? extends BananaPeelEntity> type, Level level) {
        super(type, level);
    }

    public BananaPeelEntity(Level level, LivingEntity owner) {
        super(ModEntities.PEEL.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BANANA_PEEL.get();
    }

    @Override
    protected void onHit(HitResult result) {
        if (level().isClientSide) return;
        if (result.getType() == HitResult.Type.ENTITY) {
            slip(((EntityHitResult) result).getEntity());
            discard();
        } else {
            landed = true;
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(true);
        }
    }

    @Override
    public void tick() {
        if (!landed) {
            super.tick();
            return;
        }
        life++;
        if (level().isClientSide) return;
        if (life > 600) {
            discard();
            return;
        }
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3))) {
            if (e != getOwner() || life > 30) {
                slip(e);
                discard();
                return;
            }
        }
    }

    private static void slip(Entity e) {
        Vec3 d = e.getLookAngle();
        e.setDeltaMovement(d.x * 1.1, 0.45, d.z * 1.1);
        e.hurtMarked = true;
    }
}
