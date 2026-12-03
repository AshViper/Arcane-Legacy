package com.arcanelegacy.neoforge.shadow;

import com.arcanelegacy.shadow.ShadowTraits;
import com.arcanelegacy.shadow.ShadowTraits.Trait;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/**
 * 合成で受け継いだ能力を影の体で使う。能力は呼び出すときに体の保存データへ書き（{@link #write}）、
 * 毎 tick（撃つ・吹き飛ばす・跳ぶ）と当たったとき（燃やす・毒・衰弱・遅く・吸う）に読む。
 * 体力・攻撃力・足の速さの能力は {@link ShadowArmy} の倍率で効く。
 */
final class ShadowAbilities {

    static final String TAG = "arcanelegacy:shadow_traits";

    private ShadowAbilities() {
    }

    static void write(Mob mob, Map<String, Integer> traits) {
        CompoundTag t = new CompoundTag();
        traits.forEach(t::putInt);
        mob.getPersistentData().put(TAG, t);
    }

    private static int lv(CompoundTag tag, Trait t) {
        return Math.max(0, Math.min(ShadowTraits.MAX_LEVEL, tag.getInt(t.id())));
    }

    /**
     * 待ち時間ごとに 1 回（影の処理は 10 tick ごとなので、次に使える時刻を体に書いておく）。
     * 使った時刻に少しずれを足して、軍団が一斉に撃たないようにする
     */
    private static boolean ready(Mob mob, long now, Trait t, int level) {
        CompoundTag data = mob.getPersistentData();
        String key = "arcanelegacy:shadow_next_" + t.id();
        if (now < data.getLong(key)) {
            return false;
        }
        data.putLong(key, now + Math.max(10, ShadowTraits.cooldown(t, level)) + mob.getRandom().nextInt(10));
        return true;
    }

    static void tick(Mob mob, ServerPlayer owner, LivingEntity target, long now) {
        if (target == null || !target.isAlive() || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        CompoundTag tag = mob.getPersistentData().getCompound(TAG);
        if (tag.isEmpty()) {
            return;
        }
        double dist = mob.distanceTo(target);
        int archer = lv(tag, Trait.ARCHER);
        if (archer > 0 && dist > 3 && dist < 24 && mob.hasLineOfSight(target) && ready(mob, now, Trait.ARCHER, archer)) {
            shootArrow(level, mob, target, archer);
        }
        int fireball = lv(tag, Trait.FIREBALL);
        if (fireball > 0 && dist > 3 && dist < 24 && mob.hasLineOfSight(target) && ready(mob, now, Trait.FIREBALL, fireball)) {
            shootFireball(level, mob, target);
        }
        int blast = lv(tag, Trait.BLAST);
        if (blast > 0 && dist < ShadowTraits.blastRadius(blast) && ready(mob, now, Trait.BLAST, blast)) {
            blast(level, mob, owner, blast);
        }
        int blink = lv(tag, Trait.BLINK);
        if (blink > 0 && dist > 6 && dist < 32 && ready(mob, now, Trait.BLINK, blink)) {
            blink(level, mob, target);
        }
    }

    private static void shootArrow(ServerLevel level, Mob mob, LivingEntity target, int lv) {
        Arrow arrow = EntityType.ARROW.create(level);
        if (arrow == null) {
            return;
        }
        arrow.setOwner(mob);
        arrow.setPos(mob.getX(), mob.getEyeY() - 0.1, mob.getZ());
        double dx = target.getX() - arrow.getX();
        double dy = target.getY(0.3333) - arrow.getY();
        double dz = target.getZ() - arrow.getZ();
        double h = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + h * 0.2, dz, 1.6f, 4f);
        arrow.setBaseDamage(1.5 + lv);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        level.addFreshEntity(arrow);
        mob.getLookControl().setLookAt(target, 30f, 30f);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SKELETON_SHOOT, SoundSource.HOSTILE, 0.8f, 0.7f);
    }

    private static void shootFireball(ServerLevel level, Mob mob, LivingEntity target) {
        double dx = target.getX() - mob.getX();
        double dy = target.getY(0.5) - mob.getY(0.5);
        double dz = target.getZ() - mob.getZ();
        SmallFireball ball = new SmallFireball(level, mob, new Vec3(dx, dy, dz).normalize());
        ball.setPos(mob.getX(), mob.getY(0.5) + 0.5, mob.getZ());
        level.addFreshEntity(ball);
        mob.getLookControl().setLookAt(target, 30f, 30f);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.8f, 0.7f);
    }

    /** 周りの敵だけを吹き飛ばす（ブロックは壊さない・味方は傷つけない） */
    private static void blast(ServerLevel level, Mob mob, ServerPlayer owner, int lv) {
        double r = ShadowTraits.blastRadius(lv);
        float damage = ShadowTraits.blastDamage(lv);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(r))) {
            if (e == mob || !ShadowArmy.valid(mob, owner, e) || e.distanceTo(mob) > r + e.getBbWidth() * 0.5) {
                continue;
            }
            if (e.hurt(mob.damageSources().mobAttack(mob), damage)) {
                e.knockback(0.6 + 0.2 * lv, mob.getX() - e.getX(), mob.getZ() - e.getZ());
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, mob.getX(), mob.getY() + 0.5, mob.getZ(), 3, r * 0.3, 0.3, r * 0.3, 0);
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), mob.getX(), mob.getY() + 0.5, mob.getZ(),
                20, r * 0.4, 0.4, r * 0.4, 0.05);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.HOSTILE, 1.0f, 0.5f);
    }

    /** 相手の後ろ（足場のある所）へ跳ぶ */
    private static void blink(ServerLevel level, Mob mob, LivingEntity target) {
        Vec3 look = target.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1.0e-4) {
            look = new Vec3(1, 0, 0);
        }
        Vec3 behind = target.position().subtract(look.normalize().scale(1.5 + target.getBbWidth()));
        Vec3 from = mob.position();
        if (mob.randomTeleport(behind.x, target.getY(), behind.z, false)) {
            mob.getNavigation().stop();
            level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + 0.8, from.z, 24, 0.3, 0.6, 0.3, 0.2);
            level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 0.8, mob.getZ(), 24, 0.3, 0.6, 0.3, 0.2);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.7f, 0.8f);
        }
    }

    /** 影が当てたとき（矢・火の玉も含む）。持ち主の味方への当たりはこの前に止まっている */
    static void onHit(Mob shadow, LivingEntity victim, float amount) {
        CompoundTag tag = shadow.getPersistentData().getCompound(TAG);
        if (tag.isEmpty() || victim == shadow) {
            return;
        }
        int flame = lv(tag, Trait.FLAME);
        if (flame > 0) {
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), ShadowTraits.effectTicks(flame)));
        }
        int venom = lv(tag, Trait.VENOM);
        if (venom > 0) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, ShadowTraits.effectTicks(venom), venom - 1), shadow);
        }
        int wither = lv(tag, Trait.WITHER);
        if (wither > 0) {
            victim.addEffect(new MobEffectInstance(MobEffects.WITHER, ShadowTraits.effectTicks(wither), wither - 1), shadow);
        }
        int frost = lv(tag, Trait.FROST);
        if (frost > 0) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ShadowTraits.effectTicks(frost), frost - 1), shadow);
        }
        int leech = lv(tag, Trait.LEECH);
        if (leech > 0 && amount > 0) {
            shadow.heal((float) (amount * ShadowTraits.leech(leech)));
        }
    }
}
