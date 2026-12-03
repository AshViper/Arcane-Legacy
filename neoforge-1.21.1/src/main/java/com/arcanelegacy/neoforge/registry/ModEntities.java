package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.entity.AquaBoltEntity;
import com.arcanelegacy.neoforge.entity.ArcaneFireballEntity;
import com.arcanelegacy.neoforge.entity.BlackHoleEntity;
import com.arcanelegacy.neoforge.entity.ClockEntity;
import com.arcanelegacy.neoforge.entity.DomainCircleEntity;
import com.arcanelegacy.neoforge.entity.JudgmentEntity;
import com.arcanelegacy.neoforge.entity.MeteorEntity;
import com.arcanelegacy.neoforge.entity.NatureEntity;
import com.arcanelegacy.neoforge.entity.MagicCircleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ArcaneLegacy.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MagicCircleEntity>> MAGIC_CIRCLE = ENTITIES.register("magic_circle",
            () -> EntityType.Builder.<MagicCircleEntity>of(MagicCircleEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave().fireImmune()
                    .build("magic_circle"));

    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneFireballEntity>> ARCANE_FIREBALL = ENTITIES.register("arcane_fireball",
            () -> EntityType.Builder.<ArcaneFireballEntity>of(ArcaneFireballEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F).clientTrackingRange(4).updateInterval(10).fireImmune()
                    .build("arcane_fireball"));

    public static final DeferredHolder<EntityType<?>, EntityType<AquaBoltEntity>> AQUA_BOLT = ENTITIES.register("aqua_bolt",
            () -> EntityType.Builder.<AquaBoltEntity>of(AquaBoltEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F).clientTrackingRange(4).updateInterval(10).fireImmune()
                    .build("aqua_bolt"));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackHoleEntity>> BLACK_HOLE = ENTITIES.register("black_hole",
            () -> EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(16).updateInterval(20).noSave().fireImmune()
                    .build("black_hole"));

    public static final DeferredHolder<EntityType<?>, EntityType<ClockEntity>> CLOCK = ENTITIES.register("clock",
            () -> EntityType.Builder.<ClockEntity>of(ClockEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(2).noSave().fireImmune()
                    .build("clock"));

    public static final DeferredHolder<EntityType<?>, EntityType<DomainCircleEntity>> DOMAIN_CIRCLE = ENTITIES.register("domain_circle",
            () -> EntityType.Builder.<DomainCircleEntity>of(DomainCircleEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(2).noSave().fireImmune()
                    .build("domain_circle"));

    public static final DeferredHolder<EntityType<?>, EntityType<JudgmentEntity>> JUDGMENT = ENTITIES.register("judgment",
            () -> EntityType.Builder.<JudgmentEntity>of(JudgmentEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(16).updateInterval(2).noSave().fireImmune()
                    .build("judgment"));

    public static final DeferredHolder<EntityType<?>, EntityType<MeteorEntity>> METEOR = ENTITIES.register("meteor",
            () -> EntityType.Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(16).updateInterval(2).noSave().fireImmune()
                    .build("meteor"));

    public static final DeferredHolder<EntityType<?>, EntityType<NatureEntity>> NATURE = ENTITIES.register("nature",
            () -> EntityType.Builder.<NatureEntity>of(NatureEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(2).noSave().fireImmune()
                    .build("nature"));

    private ModEntities() {}
}
