package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.effect.AquaVeilEffect;
import com.arcanelegacy.neoforge.effect.ProminenceEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, ArcaneLegacy.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> PROMINENCE = EFFECTS.register("prominence", ProminenceEffect::new);

    /** addEffect / hasEffect に渡す形（1.21.1 は Holder） */
    public static Holder<MobEffect> prominence() {
        return PROMINENCE;
    }

    public static final DeferredHolder<MobEffect, MobEffect> AQUA_VEIL = EFFECTS.register("aqua_veil", AquaVeilEffect::new);

    public static Holder<MobEffect> aquaVeil() {
        return AQUA_VEIL;
    }

    private ModEffects() {}
}
