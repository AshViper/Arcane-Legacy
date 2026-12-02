package com.arcanelegacy.forge.effect;

import com.arcanelegacy.spell.AquaVeilRules;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

/**
 * アクアヴェール：水中呼吸・再生・泳ぐ速さ上昇・燃えないを1つのアイコンにまとめた効果。
 * 泳ぐ速さは属性修正（ForgeMod.SWIM_SPEED は登録順の都合でコンストラクタでは参照できないため、付与時に足す）。
 * 水中呼吸・再生・消火は AuraHandler で毎 tick 処理する。
 */
public class AquaVeilEffect extends MobEffect {
    private static final UUID SWIM_ID = UUID.fromString("8b2d4f6a-1c3e-4a5b-9d7f-0e2c4a6b8d03");

    public AquaVeilEffect() {
        super(MobEffectCategory.BENEFICIAL, AquaVeilRules.EFFECT_COLOR);
    }

    @Override
    public void addAttributeModifiers(LivingEntity entity, AttributeMap map, int amplifier) {
        super.addAttributeModifiers(entity, map, amplifier);
        AttributeInstance swim = map.getInstance(ForgeMod.SWIM_SPEED.get());
        if (swim != null) {
            swim.removeModifier(SWIM_ID);
            swim.addTransientModifier(new AttributeModifier(SWIM_ID, "arcanelegacy.aqua_veil.swim",
                    AquaVeilRules.SWIM_SPEED_BONUS, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap map, int amplifier) {
        super.removeAttributeModifiers(entity, map, amplifier);
        AttributeInstance swim = map.getInstance(ForgeMod.SWIM_SPEED.get());
        if (swim != null) swim.removeModifier(SWIM_ID);
    }
}
