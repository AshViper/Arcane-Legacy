package com.arcanelegacy.forge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.entity.AquaBoltEntity;
import com.arcanelegacy.forge.entity.ArcaneFireballEntity;
import com.arcanelegacy.forge.entity.BlackHoleEntity;
import com.arcanelegacy.forge.entity.MagicCircleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ArcaneLegacy.MOD_ID);

    public static final RegistryObject<EntityType<MagicCircleEntity>> MAGIC_CIRCLE = ENTITIES.register("magic_circle",
            () -> EntityType.Builder.<MagicCircleEntity>of(MagicCircleEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave().fireImmune()
                    .build("magic_circle"));

    public static final RegistryObject<EntityType<ArcaneFireballEntity>> ARCANE_FIREBALL = ENTITIES.register("arcane_fireball",
            () -> EntityType.Builder.<ArcaneFireballEntity>of(ArcaneFireballEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F).clientTrackingRange(4).updateInterval(10).fireImmune()
                    .build("arcane_fireball"));

    public static final RegistryObject<EntityType<AquaBoltEntity>> AQUA_BOLT = ENTITIES.register("aqua_bolt",
            () -> EntityType.Builder.<AquaBoltEntity>of(AquaBoltEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F).clientTrackingRange(4).updateInterval(10).fireImmune()
                    .build("aqua_bolt"));

    public static final RegistryObject<EntityType<BlackHoleEntity>> BLACK_HOLE = ENTITIES.register("black_hole",
            () -> EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(20).noSave().fireImmune()
                    .build("black_hole"));

    private ModEntities() {}
}
