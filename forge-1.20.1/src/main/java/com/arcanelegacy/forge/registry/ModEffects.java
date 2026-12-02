package com.arcanelegacy.forge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.effect.AquaVeilEffect;
import com.arcanelegacy.forge.effect.ProminenceEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ArcaneLegacy.MOD_ID);

    public static final RegistryObject<MobEffect> PROMINENCE = EFFECTS.register("prominence", ProminenceEffect::new);

    /** addEffect / hasEffect に渡す形（1.20.1 は MobEffect そのもの） */
    public static MobEffect prominence() {
        return PROMINENCE.get();
    }

    public static final RegistryObject<MobEffect> AQUA_VEIL = EFFECTS.register("aqua_veil", AquaVeilEffect::new);

    public static MobEffect aquaVeil() {
        return AQUA_VEIL.get();
    }

    private ModEffects() {}
}
