package com.arcanelegacy.neoforge.shadow;

import com.arcanelegacy.ArcaneLegacy;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 専用ボスの技の粒子。絵は ChatGPT で描かせた発光のドット絵（{@code tools/boss_particles/}）。
 *
 * <p>平らな粒子（{@link #SHOCKWAVE}・{@link #GROUND_SIGIL}）と {@link #BLADE} は
 * {@code sendParticles} の数を 0 にして送り、速さの欄に値を入れる（下の各説明）。
 */
public final class ShadowParticleTypes {

    private static final DeferredRegister<ParticleType<?>> TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ArcaneLegacy.MOD_ID);



    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_WISP = register("shadow_wisp");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_SMOKE = register("shadow_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_CIRCLE = register("shadow_circle");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_EYE = register("shadow_eye");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_SPARK = register("shadow_spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_BURST = register("shadow_burst");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_RUNE = register("shadow_rune");

    private ShadowParticleTypes() {
    }

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String name) {
        // 遠くからも見える大きな技なので、距離の制限を外す
        return TYPES.register(name, () -> new SimpleParticleType(true) {
        });
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }
}
