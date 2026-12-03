package com.arcanelegacy.neoforge.magic;

import com.arcanelegacy.spell.SpellRank;
import com.arcanelegacy.spell.ShadowSpellRules;
import com.arcanelegacy.shadow.ShadowConfig;
import com.arcanelegacy.neoforge.shadow.ShadowArmy;
import com.arcanelegacy.effect.MagicCircleRules;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.neoforge.entity.AquaBoltEntity;
import com.arcanelegacy.neoforge.entity.ArcaneFireballEntity;
import com.arcanelegacy.neoforge.entity.JudgmentEntity;
import com.arcanelegacy.neoforge.entity.MagicCircleEntity;
import com.arcanelegacy.neoforge.registry.ModEntities;
import com.arcanelegacy.neoforge.registry.ModEffects;
import com.arcanelegacy.spell.ArtSpell;
import com.arcanelegacy.spell.AquaVeilRules;
import com.arcanelegacy.spell.BlastRules;
import com.arcanelegacy.spell.ExplosionRules;
import com.arcanelegacy.spell.BurningRules;
import com.arcanelegacy.spell.WindRules;
import com.arcanelegacy.spell.GeyserRules;
import com.arcanelegacy.spell.LightRules;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.spell.ElementSpellRules;
import com.arcanelegacy.spell.ProminenceRules;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.Spells;
import com.arcanelegacy.mana.ManaRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.arcanelegacy.neoforge.network.ModNetwork;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * スペルごとの発動処理（サーバー側）。
 * 魔法陣を展開して詠唱し、詠唱時間（Spell.castTicks）が経った時点で魔法を放つ。
 * 攻撃魔法は視線の先、自己強化魔法は足元に魔法陣を出す。
 */
public final class SpellCaster {
    private static final net.minecraft.sounds.SoundEvent SOUND_EXPLODE = SoundEvents.GENERIC_EXPLODE.value();

    private SpellCaster() {}

    /**
     * 詠唱している間は再詠唱を拒否し（クールダウン表示は出さない）、
     * 魔法を放った時点でそのスペルだけに spell.cooldownTicks() のクールダウンを掛ける（スペルごとに独立）。
     *
     * @return 発動できたら true（呼び出し側で魔力を消費する）
     */
    public static boolean cast(ServerLevel level, Player player, Spell spell, SpellRank rank) {
        long now = level.getGameTime();
        if (now < player.getPersistentData().getLong(MagicCircleRules.CASTING_UNTIL_KEY)) return false;

        Consumer<MagicCircleEntity> release;
        if (spell == Spells.FIREBALL) {
            Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(MagicCircleRules.DISTANCE));
            release = circle -> releaseFireball(level, player, circle, rank);
            openCircle(level, spell, player, followAim(player), pos, player.getYRot(), player.getXRot(), withCooldown(player, spell, release));
        } else if (spell == Spells.PROMINENCE) {
            // 足元に水平な魔法陣（下向き＝xRot 90）
            Vec3 pos = player.position().add(0, 0.05, 0);
            release = circle -> releaseProminence(level, player, rank);
            openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.BURNING) {
            // 視線の先の mob を狙い、その足元に水平な魔法陣を出す。狙えなければ発動しない（魔力も消費しない）
            LivingEntity target = findTarget(level, player, BurningRules.RANGE);
            if (target == null) return false;
            Vec3 pos = target.position().add(0, 0.05, 0);
            release = circle -> releaseBurning(level, player, circle.position(), rank);
            openCircle(level, spell, player, followEntity(target), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.THUNDERBOLT || spell == Spells.SHADOW_BIND) {
            // 視線の先の mob の足元に魔法陣。狙えなければ発動しない
            LivingEntity target = findTarget(level, player, ElementSpellRules.TARGET_RANGE);
            if (target == null) return false;
            Vec3 pos = target.position().add(0, 0.05, 0);
            release = spell == Spells.THUNDERBOLT
                    ? circle -> releaseThunderbolt(level, player, target, rank)
                    : circle -> releaseShadowBind(level, player, target, rank);
            openCircle(level, spell, player, followEntity(target), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.REGROWTH || spell == Spells.RADIANCE) {
            Vec3 pos = player.position().add(0, 0.05, 0);
            release = spell == Spells.REGROWTH
                    ? circle -> releaseRegrowth(level, player, rank)
                    : circle -> releaseRadiance(level, player, rank);
            openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.HOLY_LANCE) {
            Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(MagicCircleRules.DISTANCE));
            release = circle -> releaseHolyLance(level, player, circle, rank);
            openCircle(level, spell, player, followAim(player), pos, player.getYRot(), player.getXRot(), withCooldown(player, spell, release));
        } else if (spell == Spells.JUDGMENT) {
            // 視線の先の相手か、ブロックの位置が着弾点。空を向いていて狙えなければ発動しない
            LivingEntity target = findTarget(level, player, LightRules.JUDGMENT_RANGE);
            Vec3 pos;
            if (target != null) {
                pos = target.position();
            } else {
                HitResult hit = player.pick(LightRules.JUDGMENT_RANGE, 1.0F, false);
                if (hit.getType() == HitResult.Type.MISS) return false;
                pos = hit.getLocation();
            }
            pos = pos.add(0, 0.05, 0);
            release = circle -> releaseJudgment(level, player, circle.position(), rank);
            openCircle(level, spell, player, null, pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.SANCTUARY || spell == Spells.LIGHT_SHIELD) {
            Vec3 pos = player.position().add(0, 0.05, 0);
            release = spell == Spells.SANCTUARY
                    ? circle -> releaseSanctuary(level, player, rank)
                    : circle -> releaseLightShield(level, player, rank);
            openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.AQUA_BOLT) {
            Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(MagicCircleRules.DISTANCE));
            release = circle -> releaseAquaBolt(level, player, circle, rank);
            openCircle(level, spell, player, followAim(player), pos, player.getYRot(), player.getXRot(), withCooldown(player, spell, release));
        } else if (spell == Spells.AQUA_VEIL) {
            Vec3 pos = player.position().add(0, 0.05, 0);
            release = circle -> releaseAquaVeil(level, player, rank);
            openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.GEYSER) {
            LivingEntity target = findTarget(level, player, GeyserRules.RANGE);
            if (target == null) return false;
            Vec3 pos = target.position().add(0, 0.05, 0);
            release = circle -> releaseGeyser(level, player, circle.position(), rank);
            openCircle(level, spell, player, followEntity(target), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.BLAST) {
            LivingEntity target = findTarget(level, player, BlastRules.RANGE);
            if (target == null) return false;
            Vec3 pos = target.position().add(0, 0.05, 0);
            release = circle -> releaseBlast(level, player, circle.position(), rank);
            openCircle(level, spell, player, followEntity(target), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.EXPLOSION) {
            // 視線の先の相手か、ブロックの位置が爆心。空を向いていて狙えなければ発動しない（魔力も消費しない）
            LivingEntity target = findTarget(level, player, ExplosionRules.RANGE);
            Vec3 pos;
            if (target != null) {
                pos = target.position();
            } else {
                HitResult hit = player.pick(ExplosionRules.RANGE, 1.0F, false);
                if (hit.getType() == HitResult.Type.MISS) return false;
                pos = hit.getLocation();
            }
            pos = pos.add(0, 0.05, 0);
            release = circle -> ExplosionSequence.start(level, player, circle.position(), rank);
            openCircle(level, spell, player, null, pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.GALE) {
            LivingEntity target = findTarget(level, player, WindRules.GALE_RANGE);
            if (target == null) return false;
            Vec3 pos = target.position().add(0, 0.05, 0);
            release = circle -> releaseGale(level, player, circle.position(), rank);
            openCircle(level, spell, player, followEntity(target), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.TAILWIND) {
            Vec3 pos = player.position().add(0, 0.05, 0);
            release = circle -> releaseTailwind(level, player, rank);
            openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.TIME_STOP || spell == Spells.TIME_REWIND) {
            Vec3 pos = player.position().add(0, 0.05, 0);
            release = spell == Spells.TIME_STOP
                    ? circle -> TimeHandler.stop(level, player, rank)
                    : circle -> TimeHandler.rewind(level, player, rank);
            openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (spell == Spells.SHADOW_EXTRACTION || spell == Spells.SHADOW_SUMMON
                || spell == Spells.SHADOW_RECALL || spell == Spells.SHADOW_EMPOWERMENT) {
            if (!(player instanceof ServerPlayer caster)) return false;
            // しゃがんで「影の抽出」: 合成の画面（魔力は使わない）
            if (spell == Spells.SHADOW_EXTRACTION && caster.isShiftKeyDown()) {
                ShadowArmy.openFusion(caster);
                return false;
            }
            if (!shadowReady(caster, spell)) return false;
            Vec3 pos = player.position().add(0, 0.05, 0);
            release = circle -> releaseShadow(caster, spell, rank);
            openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
        } else if (Spells.art(spell) != null) {
            ArtSpell art = Spells.art(spell).scaled(rank);
            ArtSpell.Shape shape = art.shape();
            boolean aimed = shape == ArtSpell.Shape.METEOR || shape == ArtSpell.Shape.PRESS || shape == ArtSpell.Shape.STRIKE || shape == ArtSpell.Shape.CHAIN || shape == ArtSpell.Shape.ZONE_AIM
                    || shape == ArtSpell.Shape.MINE || shape == ArtSpell.Shape.CLUSTER || shape == ArtSpell.Shape.BLACK_HOLE
                    || shape == ArtSpell.Shape.WALL;
            if (aimed) {
                // 視線の先の相手か、ブロックの位置を狙う（連鎖は相手が必要）。狙えなければ発動しない
                LivingEntity target = findTarget(level, player, art.range());
                Vec3 at;
                if (target != null) {
                    at = target.position();
                } else {
                    HitResult hit = player.pick(art.range(), 1.0F, false);
                    if (shape == ArtSpell.Shape.CHAIN || hit.getType() == HitResult.Type.MISS) return false;
                    at = hit.getLocation();
                }
                Vec3 pos = at.add(0, 0.05, 0);
                Vec3 aim = shape == ArtSpell.Shape.CHAIN ? target.getBoundingBox().getCenter() : at;
                release = circle -> ArtCaster.release(level, player, spell, art, aim);
                openCircle(level, spell, player, null, pos, player.getYRot(), 90F, withCooldown(player, spell, release));
            } else {
                Vec3 pos = player.position().add(0, 0.05, 0);
                release = circle -> ArtCaster.release(level, player, spell, art, player.position());
                openCircle(level, spell, player, followEntity(player), pos, player.getYRot(), 90F, withCooldown(player, spell, release));
            }
        } else {
            return false;
        }
        player.getPersistentData().putLong(MagicCircleRules.CASTING_UNTIL_KEY, now + spell.castTicks());
        if (player instanceof ServerPlayer serverPlayer) ModNetwork.sendCasting(serverPlayer, spell.castTicks());
        return true;
    }

    /** 唱えられないときは理由を出して止める（魔力も減らない） */
    private static boolean shadowReady(ServerPlayer player, Spell spell) {
        if (!ShadowConfig.get().enabled()) return refuse(player, "arcanelegacy.shadow.disabled");
        if (spell == Spells.SHADOW_EXTRACTION) {
            return ShadowArmy.hasRemnantNear(player) || refuse(player, "arcanelegacy.shadow.no_remnant");
        }
        if (spell == Spells.SHADOW_SUMMON) {
            return ShadowArmy.hasReady(player) || refuse(player, "arcanelegacy.shadow.none_ready");
        }
        return ShadowArmy.hasActive(player) || refuse(player, "arcanelegacy.shadow.no_active");
    }

    private static boolean refuse(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        return false;
    }

    private static void releaseShadow(ServerPlayer player, Spell spell, SpellRank rank) {
        if (spell == Spells.SHADOW_EXTRACTION) {
            ShadowArmy.castExtract(player, ShadowSpellRules.extractBonus(rank));
        } else if (spell == Spells.SHADOW_SUMMON) {
            player.getPersistentData().putFloat(ShadowSpellRules.POWER_KEY, rank.power());
            ShadowArmy.castSummon(player);
        } else if (spell == Spells.SHADOW_RECALL) {
            ShadowArmy.castRecall(player);
        } else {
            ShadowArmy.castEmpower(player, ShadowSpellRules.empowerSeconds(rank),
                    ShadowSpellRules.empowerAmplifier(rank), ShadowSpellRules.empowerHeal(rank));
        }
    }

    private static Consumer<MagicCircleEntity> withCooldown(Player player, Spell spell,
                                                            Consumer<MagicCircleEntity> release) {
        return circle -> {
            release.accept(circle);
            CooldownHandler.start(player, spell);
        };
    }

    /** 発動キーを離した：唱え終わっていない魔法陣があれば詠唱をやめる */
    public static void cancel(ServerLevel level, Player player) {
        level.getEntities(ModEntities.MAGIC_CIRCLE.get(), circle -> circle.isCastingBy(player))
                .forEach(MagicCircleEntity::abort);
    }

    /** 詠唱中、魔法陣を視線の先に保つ（飛び道具は唱え終わった時の向きに飛ぶ） */
    private static Consumer<MagicCircleEntity> followAim(Player player) {
        return circle -> {
            Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(MagicCircleRules.DISTANCE));
            circle.moveTo(pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
        };
    }

    /** 詠唱中、魔法陣を相手（自分）の足元に保つ。相手が倒れたら最後の位置に残る */
    private static Consumer<MagicCircleEntity> followEntity(LivingEntity target) {
        return circle -> {
            if (!target.isAlive() || target.level() != circle.level()) return;
            circle.moveTo(target.getX(), target.getY() + 0.05, target.getZ(), circle.getYRot(), circle.getXRot());
        };
    }

    private static void openCircle(ServerLevel level, Spell spell, Player player, Consumer<MagicCircleEntity> follow,
                                   Vec3 pos, float yRot, float xRot, Consumer<MagicCircleEntity> release) {
        boolean ground = xRot >= 89F;
        SpellFx.circleOpen(Fx.server(level), spell.element(), pos.x, pos.y, pos.z, ground);
        MagicCircleEntity circleEntity = MagicCircleEntity.spawn(level, pos, yRot, xRot, spell.color(), spell.element(), MagicCircleRules.tier(spell.manaCost()), player, spell.castTicks(), follow, circle -> {
            SpellFx.circleRelease(Fx.server(level), spell.element(), circle.getX(), circle.getY(), circle.getZ(), ground);
            release.accept(circle);
        });
        circleEntity.setOnInterrupt(() -> interrupt(level, spell, player));
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.5F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5F, 2.0F);
    }

    /** 詠唱の中断：すぐ唱え直せるようにして、消費した魔力を戻す */
    private static void interrupt(ServerLevel level, Spell spell, Player player) {
        player.getPersistentData().remove(MagicCircleRules.CASTING_UNTIL_KEY);
        if (!player.isAlive() || !(player instanceof ServerPlayer serverPlayer)) return;
        if (!player.getAbilities().instabuild) {
            ManaHandler.setMana(serverPlayer, Math.min(ManaRules.MAX_MANA, ManaHandler.getMana(serverPlayer) + spell.manaCost()));
        }
        player.displayClientMessage(Component.translatable("message.arcanelegacy.interrupted"), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH,
                SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    private static void releaseFireball(ServerLevel level, Player player, MagicCircleEntity circle, SpellRank rank) {
        if (!player.isAlive()) return;
        Vec3 dir = circle.getLookAngle();
        Vec3 from = circle.position().add(dir.scale(0.3));
        ArcaneFireballEntity fireball = new ArcaneFireballEntity(level, player, dir);
        fireball.power = rank.power();
        fireball.setPos(from.x, from.y, from.z);
        fireball.setDeltaMovement(dir.scale(1.5));
        level.addFreshEntity(fireball);
        SpellFx.fireballLaunch(Fx.server(level), from.x, from.y, from.z, dir.x, dir.y, dir.z);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** プロミネンス：効果（火炎耐性・攻撃力上昇・移動速度上昇をまとめたもの）を付け、炎をまとう演出を始める */
    private static void releaseProminence(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        int duration = rank.scaleTicks(ProminenceRules.DURATION_TICKS);
        player.addEffect(new MobEffectInstance(ModEffects.prominence(), duration, 0, false, false, true));
        player.getPersistentData().putLong(ProminenceRules.AURA_UNTIL_KEY, level.getGameTime() + duration);

        double x = player.getX(), y = player.getY(), z = player.getZ();
        SpellFx.prominenceRelease(Fx.server(level), x, y, z, player.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "prominence", x, y, z);
        level.playSound(null, x, y, z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.playSound(null, x, y, z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** 視線の先（ブロックに遮られない範囲）にいる生きた mob を探す */
    private static LivingEntity findTarget(ServerLevel level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, area,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.isPickable());
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    /** バーニング：魔法陣の位置に火柱を立て、範囲内の相手にダメージ・燃焼・鈍足 */
    private static void releaseBurning(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        if (!player.isAlive()) return;
        double r = BurningRules.PILLAR_RADIUS;
        AABB pillar = new AABB(at.x - r, at.y, at.z - r, at.x + r, at.y + BurningRules.PILLAR_HEIGHT, at.z + r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, pillar,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.FIRE, rank.scale(BurningRules.DAMAGE)));
            target.igniteForSeconds(BurningRules.BURN_SECONDS);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    BurningRules.SLOW_TICKS, BurningRules.SLOW_AMPLIFIER), player);
        }

        SpellFx.burning(Fx.server(level), at.x, at.y, at.z, r, BurningRules.PILLAR_HEIGHT);
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "burning", at.x, at.y, at.z);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    /** サンダーボルト：見た目だけの落雷＋ダメージ・鈍足（火事は起こさない） */
    private static void releaseThunderbolt(ServerLevel level, Player player, LivingEntity target, SpellRank rank) {
        if (!player.isAlive() || !target.isAlive()) return;
        SpellFx.thunderbolt(Fx.server(level), target.getX(), target.getY(), target.getZ(), target.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "thunderbolt", target.getX(), target.getY(), target.getZ());
        target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.LIGHTNING, rank.scale(ElementSpellRules.THUNDER_DAMAGE)));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                ElementSpellRules.THUNDER_SLOW_TICKS, ElementSpellRules.THUNDER_SLOW_AMPLIFIER), player);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** シャドウバインド：影で縛り、ダメージ・ウィザー・盲目・鈍足 */
    private static void releaseShadowBind(ServerLevel level, Player player, LivingEntity target, SpellRank rank) {
        if (!player.isAlive() || !target.isAlive()) return;
        target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.DARK, rank.scale(ElementSpellRules.SHADOW_DAMAGE)));
        target.addEffect(new MobEffectInstance(MobEffects.WITHER,
                ElementSpellRules.SHADOW_WITHER_TICKS, ElementSpellRules.SHADOW_WITHER_AMPLIFIER), player);
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ElementSpellRules.SHADOW_BLIND_TICKS, 0), player);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                ElementSpellRules.SHADOW_SLOW_TICKS, ElementSpellRules.SHADOW_SLOW_AMPLIFIER), player);
        double x = target.getX(), y = target.getY(), z = target.getZ();
        SpellFx.shadowBind(Fx.server(level), x, y, z, target.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "shadow_bind", x, y, z);
        level.playSound(null, x, y, z, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.7F, 0.6F);
    }

    /** リグロウス：即時回復＋再生 */
    private static void releaseRegrowth(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        player.heal(rank.scale(ElementSpellRules.REGROWTH_HEAL));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                rank.scaleTicks(ElementSpellRules.REGROWTH_REGEN_TICKS), ElementSpellRules.REGROWTH_REGEN_AMPLIFIER));
        double x = player.getX(), y = player.getY(), z = player.getZ();
        SpellFx.regrowth(Fx.server(level), x, y, z, player.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "regrowth", x, y, z);
        level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.playSound(null, x, y, z, SoundEvents.GRASS_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** レディアンス：周囲の mob に発光、アンデッドには大ダメージ */
    private static void releaseRadiance(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        double r = ElementSpellRules.RADIANCE_RADIUS;
        java.util.List<double[]> lit = new java.util.ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r),
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player))) {
            if (target.distanceToSqr(player) > r * r) continue;
            float damage = target.isInvertedHealAndHarm()
                    ? rank.scale(ElementSpellRules.RADIANCE_UNDEAD_DAMAGE) : rank.scale(ElementSpellRules.RADIANCE_DAMAGE);
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.LIGHT, damage));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, ElementSpellRules.RADIANCE_GLOW_TICKS, 0), player);
            lit.add(new double[]{target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ()});
        }
        double x = player.getX(), y = player.getY(), z = player.getZ();
        SpellFx.radiance(Fx.server(level), x, y, z, player.getBbHeight(), r, lit);
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "radiance", x, y, z);
        level.playSound(null, x, y, z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.6F);
    }

    /** 光の槍：ブロックに当たるまでの直線上にいる相手をすべて貫く */
    private static void releaseHolyLance(ServerLevel level, Player player, MagicCircleEntity circle, SpellRank rank) {
        if (!player.isAlive()) return;
        Vec3 dir = circle.getLookAngle();
        // 目の位置から調べる（魔法陣が壁にめり込んでいても壁の向こうに届かないように）
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(dir.scale(LightRules.LANCE_RANGE));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = new AABB(eye, end).inflate(LightRules.LANCE_WIDTH + 1.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            AABB box = target.getBoundingBox().inflate(LightRules.LANCE_WIDTH);
            if (!box.contains(eye) && box.clip(eye, end).isEmpty()) continue;
            float damage = target.isInvertedHealAndHarm() ? rank.scale(LightRules.LANCE_UNDEAD_DAMAGE) : rank.scale(LightRules.LANCE_DAMAGE);
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.LIGHT, damage));
        }
        Vec3 from = circle.position();
        SpellFx.holyLance(Fx.server(level), from.x, from.y, from.z, end.x, end.y, end.z);
        com.arcanelegacy.fx.Flair.beam(Fx.server(level), Element.LIGHT, from.x, from.y, from.z, end.x, end.y, end.z);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.8F);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    /** 裁きの光：天の魔法陣を展開する。ダメージと地形破壊は光線が届いた時点（entity/JudgmentEntity） */
    private static void releaseJudgment(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        if (!player.isAlive()) return;
        JudgmentEntity.spawn(level, at, () -> strikeJudgment(level, player, at, rank));
    }

    /** 光の柱の中の相手に大ダメージ */
    private static void strikeJudgment(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        if (!player.isAlive()) return;
        double r = LightRules.JUDGMENT_RADIUS;
        AABB area = new AABB(at.x - r, at.y - 1, at.z - r, at.x + r, at.y + LightRules.JUDGMENT_HEIGHT, at.z + r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            double dx = target.getX() - at.x, dz = target.getZ() - at.z;
            if (dx * dx + dz * dz > r * r) continue;
            float damage = target.isInvertedHealAndHarm() ? rank.scale(LightRules.JUDGMENT_UNDEAD_DAMAGE) : rank.scale(LightRules.JUDGMENT_DAMAGE);
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.LIGHT, damage));
        }
    }

    /** 聖域：唱えた場所を記録する。効果は {@link AuraHandler} が毎 tick 掛ける */
    private static void releaseSanctuary(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        var data = player.getPersistentData();
        data.putLong(LightRules.SANCTUARY_UNTIL_KEY, level.getGameTime() + LightRules.SANCTUARY_TICKS);
        data.putDouble(LightRules.SANCTUARY_X_KEY, player.getX());
        data.putDouble(LightRules.SANCTUARY_Y_KEY, player.getY());
        data.putDouble(LightRules.SANCTUARY_Z_KEY, player.getZ());
        data.putString(LightRules.SANCTUARY_DIM_KEY, level.dimension().location().toString());
        data.putFloat(LightRules.SANCTUARY_POWER_KEY, rank.power());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "sanctuary", player.getX(), player.getY(), player.getZ());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** 光の盾：衝撃吸収の障壁を張る */
    private static void releaseLightShield(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, rank.scaleTicks(LightRules.SHIELD_TICKS), LightRules.SHIELD_AMPLIFIER));
        player.getPersistentData().putLong(LightRules.SHIELD_UNTIL_KEY, level.getGameTime() + rank.scaleTicks(LightRules.SHIELD_TICKS));
        double x = player.getX(), y = player.getY(), z = player.getZ();
        SpellFx.lightShield(Fx.server(level), x, y, z, player.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "light_shield", x, y, z);
        level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.9F);
        level.playSound(null, x, y, z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.8F);
    }

    private static void releaseAquaBolt(ServerLevel level, Player player, MagicCircleEntity circle, SpellRank rank) {
        if (!player.isAlive()) return;
        Vec3 dir = circle.getLookAngle();
        Vec3 from = circle.position().add(dir.scale(0.3));
        AquaBoltEntity bolt = new AquaBoltEntity(level, player, dir);
        bolt.power = rank.power();
        bolt.setPos(from.x, from.y, from.z);
        bolt.setDeltaMovement(dir.scale(1.5));
        level.addFreshEntity(bolt);
        SpellFx.aquaBoltLaunch(Fx.server(level), from.x, from.y, from.z, dir.x, dir.y, dir.z);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    /** アクアヴェール：効果（水中呼吸・再生・泳ぐ速さ上昇・燃えないをまとめたもの）を付け、水をまとう演出を始める */
    private static void releaseAquaVeil(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        int duration = rank.scaleTicks(AquaVeilRules.DURATION_TICKS);
        player.addEffect(new MobEffectInstance(ModEffects.aquaVeil(), duration, 0, false, false, true));
        player.getPersistentData().putLong(AquaVeilRules.AURA_UNTIL_KEY, level.getGameTime() + duration);
        player.clearFire();

        double x = player.getX(), y = player.getY(), z = player.getZ();
        SpellFx.aquaVeilRelease(Fx.server(level), x, y, z, player.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "aqua_veil", x, y, z);
        level.playSound(null, x, y, z, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, x, y, z, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /** ガイザー：魔法陣の位置に間欠泉を噴き上げ、範囲内の相手にダメージ・打ち上げ・鈍足 */
    private static void releaseGeyser(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        if (!player.isAlive()) return;
        double r = GeyserRules.PILLAR_RADIUS;
        AABB pillar = new AABB(at.x - r, at.y, at.z - r, at.x + r, at.y + GeyserRules.PILLAR_HEIGHT, at.z + r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, pillar,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            target.clearFire();
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.WATER, rank.scale(GeyserRules.DAMAGE)));
            Reactions.launched(target);
            Vec3 v = target.getDeltaMovement();
            target.setDeltaMovement(v.x, Math.max(v.y, GeyserRules.LAUNCH_SPEED), v.z);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    GeyserRules.SLOW_TICKS, GeyserRules.SLOW_AMPLIFIER), player);
        }

        SpellFx.geyser(Fx.server(level), at.x, at.y, at.z, r, GeyserRules.PILLAR_HEIGHT);
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "geyser", at.x, at.y, at.z);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.2F, 0.7F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** ブラスト：魔法陣の位置で爆発し、範囲内の相手に距離に応じたダメージと吹き飛ばし（地形は壊さない） */
    private static void releaseBlast(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        if (!player.isAlive()) return;
        double r = BlastRules.RADIUS;
        Vec3 center = at.add(0, 0.5, 0);
        AABB area = new AABB(at.x - r, at.y - 1, at.z - r, at.x + r, at.y + r, at.z + r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            Vec3 d = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(center);
            float dmg = rank.scale(BlastRules.damageAt(d.length()));
            if (dmg <= 0F) continue;
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.EXPLOSION, dmg));
            Vec3 dir = new Vec3(d.x, 0, d.z);
            dir = dir.lengthSqr() < 1e-4 ? Vec3.ZERO : dir.normalize();
            Vec3 v = target.getDeltaMovement();
            target.setDeltaMovement(v.x + dir.x * BlastRules.KNOCKBACK, Math.max(v.y, BlastRules.LIFT), v.z + dir.z * BlastRules.KNOCKBACK);
            target.hurtMarked = true;
        }
        SpellFx.blast(Fx.server(level), at.x, at.y, at.z, r);
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "blast", at.x, at.y, at.z);
        level.playSound(null, at.x, at.y, at.z, SOUND_EXPLODE, SoundSource.PLAYERS, 1.5F, 0.9F);
    }

    /**
     * エクスプロージョンの起爆（溜めの後に {@link ExplosionSequence} が呼ぶ）。半径 {@link ExplosionRules#RADIUS} 内の相手に距離に応じた大ダメージ・燃焼・
     * 強烈な吹き飛ばし。mobGriefing が有効なら地形に浅いクレーターを開ける（硬いブロックは壊さない）。
     */
    static void detonateExplosion(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        if (!player.isAlive()) return;
        double r = ExplosionRules.RADIUS;
        Vec3 center = at.add(0, 1.0, 0);
        AABB area = new AABB(at.x - r, at.y - r, at.z - r, at.x + r, at.y + r, at.z + r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            Vec3 d = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(center);
            double dist = d.length();
            float dmg = rank.scale(ExplosionRules.damageAt(dist));
            if (dmg <= 0F) continue;
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.EXPLOSION, dmg));
            target.igniteForSeconds(ExplosionRules.BURN_SECONDS);
            double power = 1.0 - 0.7 * dist / r;
            Vec3 dir = new Vec3(d.x, 0, d.z);
            dir = dir.lengthSqr() < 1e-4 ? Vec3.ZERO : dir.normalize();
            Vec3 v = target.getDeltaMovement();
            target.setDeltaMovement(v.x + dir.x * ExplosionRules.KNOCKBACK * power,
                    Math.max(v.y, ExplosionRules.LIFT * power), v.z + dir.z * ExplosionRules.KNOCKBACK * power);
            target.hurtMarked = true;
        }
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) {
            int cr = ExplosionRules.CRATER_RADIUS;
            net.minecraft.core.BlockPos origin = net.minecraft.core.BlockPos.containing(at);
            net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
            net.minecraft.world.level.block.state.BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            for (int dx = -cr; dx <= cr; dx++) for (int dy = -cr; dy <= cr; dy++) for (int dz = -cr; dz <= cr; dz++) {
                if (!ExplosionRules.inCrater(dx, dy, dz)) continue;
                pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                float hardness = state.getDestroySpeed(level, pos);
                if (hardness < 0F || hardness >= ExplosionRules.MAX_BREAKABLE_HARDNESS) continue;
                level.setBlock(pos, air, 2 | 16);
            }
        }
        level.playSound(null, at.x, at.y, at.z, SOUND_EXPLODE, SoundSource.PLAYERS, 8.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SOUND_EXPLODE, SoundSource.PLAYERS, 8.0F, 0.8F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 8.0F, 0.6F);
    }

    /** ゲイル：魔法陣の位置から突風が吹き抜け、範囲内の相手にダメージ・外への吹き飛ばし・打ち上げ */
    private static void releaseGale(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        if (!player.isAlive()) return;
        double r = WindRules.GALE_RADIUS;
        AABB area = new AABB(at.x - r, at.y - 1, at.z - r, at.x + r, at.y + 3, at.z + r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            target.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, target, Element.WIND, rank.scale(WindRules.GALE_DAMAGE)));
            Reactions.launched(target);
            Vec3 d = target.position().subtract(at);
            Vec3 dir = new Vec3(d.x, 0, d.z);
            dir = dir.lengthSqr() < 1e-4 ? player.getLookAngle().multiply(1, 0, 1).normalize() : dir.normalize();
            Vec3 v = target.getDeltaMovement();
            target.setDeltaMovement(v.x + dir.x * WindRules.GALE_PUSH, Math.max(v.y, WindRules.GALE_LIFT), v.z + dir.z * WindRules.GALE_PUSH);
            target.hurtMarked = true;
        }
        SpellFx.gale(Fx.server(level), at.x, at.y, at.z, r, 3.0);
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "gale", at.x, at.y, at.z);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.2F, 1.3F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    /** テイルウィンド：移動速度上昇・跳躍力上昇・落下速度低下を付ける */
    private static void releaseTailwind(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, rank.scaleTicks(WindRules.TAILWIND_TICKS), WindRules.TAILWIND_SPEED_AMPLIFIER));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, rank.scaleTicks(WindRules.TAILWIND_TICKS), WindRules.TAILWIND_JUMP_AMPLIFIER));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, rank.scaleTicks(WindRules.TAILWIND_TICKS), 0));
        double x = player.getX(), y = player.getY(), z = player.getZ();
        SpellFx.tailwind(Fx.server(level), x, y, z, player.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "tailwind", x, y, z);
        level.playSound(null, x, y, z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 1.6F);
        level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
    }
}
