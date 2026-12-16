package com.newyear;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Летит, падает на землю и лежит; кто наступит, тот поскользнётся и упадёт на спину. */
public class BananaPeelEntity extends ThrowableItemProjectile {
    private boolean dropping, landed;
    private int life;

    public BananaPeelEntity(EntityType<? extends BananaPeelEntity> type, Level level) {
        super(type, level);
    }

    public BananaPeelEntity(Level level, LivingEntity owner) {
        super(ModEntities.PEEL.get(), owner, level);
        setGlowingTag(true);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BANANA_PEEL.get();
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (e instanceof ArmorStand) return false;
        if (e instanceof NpcEntity n && n.getVariant() != 3) return false;
        return super.canHitEntity(e);
    }

    @Override
    protected void onHit(HitResult result) {
        if (level().isClientSide) return;
        if (result.getType() == HitResult.Type.ENTITY) {
            Entity target = ((EntityHitResult) result).getEntity();
            if (target instanceof NpcEntity n && n.getVariant() == 3) Part2.onGrinchHit();
            else slip(target);
            discard();
        } else {
            dropping = true;
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void tick() {
        if (!dropping && !landed) {
            if (!level().isClientSide) {
                life++;
                if (life > 220) {
                    discard();
                    return;
                }
                Vec3 t = Part2.grinchTarget();
                if (t != null && position().distanceToSqr(t) < 100 * 100) {
                    Vec3 to = t.subtract(position()).normalize();
                    setNoGravity(true);
                    setDeltaMovement(getDeltaMovement().scale(0.75).add(to.scale(0.6)));
                }
            }
            super.tick();
            return;
        }
        life++;
        if (dropping && !landed) {
            setDeltaMovement(0, Math.max(-0.8, getDeltaMovement().y - 0.06), 0);
            move(MoverType.SELF, getDeltaMovement());
            if (onGround()) {
                landed = true;
                dropping = false;
                setDeltaMovement(Vec3.ZERO);
            }
        }
        if (level().isClientSide) return;
        if (life > 900) {
            discard();
            return;
        }
        if (landed) {
            for (Player e : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.35))) {
                if (e != getOwner() || life > 40) {
                    slip(e);
                    discard();
                    return;
                }
            }
        }
    }

    private void slip(Entity e) {
        Vec3 d = e.getLookAngle();
        e.setDeltaMovement(-d.x * 0.55, 0.38, -d.z * 0.55);
        e.hurtMarked = true;
        if (e instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, ScenePacket.of(ScenePacket.SLIP));
        level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.6F, 0.7F);
        level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_SMALL_FALL, SoundSource.PLAYERS, 1.2F, 0.6F);
    }
}
