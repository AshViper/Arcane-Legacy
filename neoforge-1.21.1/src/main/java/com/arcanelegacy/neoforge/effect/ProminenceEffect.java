package com.arcanelegacy.neoforge.effect;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.spell.ProminenceRules;
import net.minecraft.resources.ResourceLocation;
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
        addAttributeModifier(Attributes.ATTACK_DAMAGE,
                ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "effect.prominence.attack"),
                ProminenceRules.ATTACK_BONUS, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "effect.prominence.speed"),
                ProminenceRules.SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
