package com.arcanelegacy.neoforge.effect;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.spell.AquaVeilRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * アクアヴェール：水中呼吸・再生・泳ぐ速さ上昇・燃えないを1つのアイコンにまとめた効果。
 * 泳ぐ速さは属性修正、水中呼吸・再生・消火は AuraHandler で毎 tick 処理する。
 */
public class AquaVeilEffect extends MobEffect {
    public AquaVeilEffect() {
        super(MobEffectCategory.BENEFICIAL, AquaVeilRules.EFFECT_COLOR);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED,
                ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "effect.aqua_veil.swim"),
                AquaVeilRules.SWIM_SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
