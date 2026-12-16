package com.newyear;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** Бездумный персонаж-актёр: Дед Мороз, эльфы. Вид задаётся вариантом, движется по сценарию. */
public class NpcEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(NpcEntity.class, EntityDataSerializers.INT);

    public NpcEntity(EntityType<? extends NpcEntity> type, Level level) {
        super(type, level);
        setNoAi(true);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
    }

    public int getVariant() {
        return entityData.get(VARIANT);
    }

    public void setVariant(int v) {
        entityData.set(VARIANT, v);
    }

    public void setBodyScale(double s) {
        var attr = getAttribute(Attributes.SCALE);
        if (attr != null) attr.setBaseValue(s);
    }

    public void faceTo(double x, double z) {
        float yaw = (float) (Mth.atan2(-(x - getX()), z - getZ()) * (180.0 / Math.PI));
        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
    }

    /** Один шаг к точке; true, если дошёл. */
    public boolean stepTo(double x, double z, double speed) {
        double dx = x - getX(), dz = z - getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < speed) {
            setPos(x, getY(), z);
            return true;
        }
        faceTo(x, z);
        double nx = dx / d * speed, nz = dz / d * speed;
        net.minecraft.world.phys.AABB box = getBoundingBox().move(nx, 0.1, nz);
        if (!level().noCollision(this, box)) return true;
        setPos(getX() + nx, getY(), getZ() + nz);
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
