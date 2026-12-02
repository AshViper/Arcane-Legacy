package com.arcanelegacy.forge.effect;

import com.arcanelegacy.spell.ProminenceRules;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * プロミネンス：火炎耐性・攻撃力上昇・移動速度上昇を1つのアイコンにまとめた効果。
 * 攻撃力と移動速度は属性修正、火炎耐性は AuraHandler で炎ダメージを打ち消す。
 */
public class ProminenceEffect extends MobEffect {
    public ProminenceEffect() {
        super(MobEffectCategory.BENEFICIAL, ProminenceRules.EFFECT_COLOR);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, "6a1f3c2e-5b7d-4e1a-9c3f-2d8b4a6e7f01",
                ProminenceRules.ATTACK_BONUS, AttributeModifier.Operation.ADDITION);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "3e9d7b1a-2c4f-4a8e-b6d2-5f1c3a7e9b02",
                ProminenceRules.SPEED_BONUS, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}
