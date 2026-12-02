package com.arcanelegacy.neoforge.magic;

import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.spell.ReactionRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/** 属性の反応（サーバー側）。ダメージを与える直前に呼ぶ。 */
public final class Reactions {
    private Reactions() {}

    /**
     * 相手の状態に反応し、この一撃のダメージを返す。水と闇はあとの反応のために印を残す。
     * 反応は無敵時間で消えないよう、本人への分はこの一撃に上乗せする。
     */
    public static float hit(ServerLevel level, Player caster, LivingEntity target, Element element, float damage) {
        switch (element) {
            case WATER -> mark(target, ReactionRules.WET_KEY, ReactionRules.MARK_TICKS);
            case DARK -> mark(target, ReactionRules.DARK_KEY, ReactionRules.MARK_TICKS);
            case LIGHTNING -> {
                if (consume(target, ReactionRules.WET_KEY)) {
                    notify(caster, "shock");
                    for (LivingEntity other : around(level, caster, target, ReactionRules.SHOCK_RADIUS)) {
                        if (!marked(other, ReactionRules.WET_KEY)) continue;
                        consume(other, ReactionRules.WET_KEY);
                        SpellFx.thunderbolt(Fx.server(level), other.getX(), other.getY(), other.getZ(), other.getBbHeight());
                        other.hurt(level.damageSources().indirectMagic(caster, caster), ReactionRules.SHOCK_SPREAD_DAMAGE);
                    }
                    return damage * ReactionRules.SHOCK_MULTIPLIER;
                }
            }
            case FIRE -> {
                if (target.isOnFire()) damage *= ReactionRules.BURNING_FIRE_MULTIPLIER;
                if (consume(target, ReactionRules.WET_KEY)) {
                    notify(caster, "steam");
                    SpellFx.geyser(Fx.server(level), target.getX(), target.getY(), target.getZ(),
                            ReactionRules.STEAM_RADIUS, 2.0);
                    List<LivingEntity> caught = around(level, caster, target, ReactionRules.STEAM_RADIUS);
                    caught.add(target);
                    for (LivingEntity e : caught) {
                        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ReactionRules.STEAM_TICKS, 0), caster);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ReactionRules.STEAM_TICKS, 2), caster);
                    }
                }
            }
            case WIND -> {
                if (target.isOnFire()) {
                    notify(caster, "wildfire");
                    for (LivingEntity other : around(level, caster, target, ReactionRules.SPREAD_RADIUS)) {
                        other.igniteForSeconds(ReactionRules.SPREAD_BURN_SECONDS);
                        SpellFx.burning(Fx.server(level), other.getX(), other.getY(), other.getZ(), 0.8, 2.0);
                    }
                }
            }
            case EXPLOSION -> {
                if (!target.onGround() && consume(target, ReactionRules.LAUNCHED_KEY)) {
                    notify(caster, "airburst");
                    return damage * ReactionRules.AIRBURST_MULTIPLIER;
                }
            }
            case LIGHT -> {
                if (consume(target, ReactionRules.DARK_KEY)) {
                    notify(caster, "purify");
                    List<LivingEntity> others = around(level, caster, target, ReactionRules.PURIFY_RADIUS);
                    SpellFx.radiance(Fx.server(level), target.getX(), target.getY(), target.getZ(), target.getBbHeight(),
                            ReactionRules.PURIFY_RADIUS, List.of());
                    for (LivingEntity other : others) {
                        other.hurt(level.damageSources().indirectMagic(caster, caster), ReactionRules.PURIFY_SPLASH_DAMAGE);
                    }
                    return damage * ReactionRules.PURIFY_MULTIPLIER;
                }
            }
            default -> {
            }
        }
        return damage;
    }

    /** 打ち上げた相手に印を付ける（空中にいる間の爆発が強くなる） */
    public static void launched(LivingEntity target) {
        mark(target, ReactionRules.LAUNCHED_KEY, ReactionRules.LAUNCHED_TICKS);
    }

    private static void mark(LivingEntity target, String key, int ticks) {
        target.getPersistentData().putLong(key, target.level().getGameTime() + ticks);
    }

    private static boolean marked(LivingEntity target, String key) {
        return target.level().getGameTime() < target.getPersistentData().getLong(key);
    }

    private static boolean consume(LivingEntity target, String key) {
        boolean active = marked(target, key);
        target.getPersistentData().remove(key);
        return active;
    }

    private static List<LivingEntity> around(ServerLevel level, Player caster, LivingEntity center, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(r),
                e -> e != center && e != caster && e.isAlive() && !e.isSpectator() && e.distanceToSqr(center) <= r * r);
    }

    private static void notify(Player caster, String reaction) {
        caster.displayClientMessage(Component.translatable("message.arcanelegacy.reaction." + reaction), true);
    }
}
