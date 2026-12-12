package com.newyear;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, NewYear.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<NpcEntity>> NPC = ENTITIES.register("npc",
            () -> EntityType.Builder.<NpcEntity>of(NpcEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).build("npc"));

    public static final DeferredHolder<EntityType<?>, EntityType<NpcEntity>> ELF = ENTITIES.register("elf",
            () -> EntityType.Builder.<NpcEntity>of(NpcEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).build("elf"));

    public static final DeferredHolder<EntityType<?>, EntityType<BananaPeelEntity>> PEEL = ENTITIES.register("banana_peel",
            () -> EntityType.Builder.<BananaPeelEntity>of(BananaPeelEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.2F).clientTrackingRange(8).updateInterval(5).build("banana_peel"));
}
