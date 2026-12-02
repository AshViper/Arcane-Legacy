package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.fx.FxSprite;
import com.arcanelegacy.spell.Element;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;

/** 魔法の粒子（属性 × FxSprite、ID は FxSprite.id）。見た目は client/MagicParticle。 */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ArcaneLegacy.MOD_ID);

    private static final Map<String, DeferredHolder<ParticleType<?>, SimpleParticleType>> FX = new HashMap<>();

    static {
        for (Element e : Element.values()) {
            for (FxSprite s : FxSprite.values()) {
                String id = FxSprite.id(e, s);
                // 演出の形が崩れないよう、粒子の設定（減らす）でも省かない（overrideLimiter=true）
                FX.put(id, PARTICLES.register(id, () -> new SimpleParticleType(true) {}));
            }
        }
    }

    public static SimpleParticleType fx(Element element, FxSprite sprite) {
        return FX.get(FxSprite.id(element, sprite)).get();
    }

    private ModParticles() {}
}
