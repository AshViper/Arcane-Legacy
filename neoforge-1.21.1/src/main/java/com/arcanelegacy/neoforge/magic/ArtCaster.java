package com.arcanelegacy.neoforge.magic;

import com.arcanelegacy.neoforge.shadow.ShadowArmy;
import com.arcanelegacy.fx.ArtFx;
import com.arcanelegacy.fx.ClockMesh;
import com.arcanelegacy.fx.NatureMesh;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.neoforge.entity.BlackHoleEntity;
import com.arcanelegacy.neoforge.entity.ClockEntity;
import com.arcanelegacy.neoforge.entity.MeteorEntity;
import com.arcanelegacy.neoforge.entity.NatureEntity;
import com.arcanelegacy.neoforge.entity.DomainCircleEntity;
import com.arcanelegacy.spell.ArtSpell;
import com.arcanelegacy.spell.PressRules;
import com.arcanelegacy.spell.BlackHoleRules;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.Spells;
import com.arcanelegacy.spell.TimeRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** {@link ArtSpell} の発動と、残る陣の更新（サーバー側）。 */
public final class ArtCaster {
    private static final Map<UUID, List<Zone>> ZONES = new HashMap<>();

    /** 陣・仕掛け・連続爆発・落下中の隕石・壁。side は壁が伸びる向き（壁以外は使わない） */
    private record Zone(ServerLevel level, Spell spell, ArtSpell art, Element element, Vec3 at, long start, long until, Vec3 side) {
        Zone(ServerLevel level, Spell spell, ArtSpell art, Element element, Vec3 at, long start, long until) {
            this(level, spell, art, element, at, start, until, Vec3.ZERO);
        }
    }

    /** 効果が続く間、体に付ける演出（相手の UUID とスペルごとに1つ） */
    private static final Map<String, Mark> MARKS = new HashMap<>();

    private record Mark(UUID owner, LivingEntity target, Spell spell, long start, long until) {}

    private ArtCaster() {}

    static void release(ServerLevel level, Player player, Spell spell, ArtSpell art, Vec3 at) {
        if (!player.isAlive()) return;
        Element element = spell.element();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        long now = level.getGameTime();
        switch (art.shape()) {
            case SELF -> {
                if (art.heal() > 0) player.heal(art.heal());
                if (element == Element.WATER) {
                    player.clearFire();
                    List<MobEffectInstance> bad = new ArrayList<>();
                    for (MobEffectInstance i : player.getActiveEffects()) {
                        if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) bad.add(i);
                    }
                    bad.forEach(i -> player.removeEffect(i.getEffect()));
                }
                apply(player, player, art.statuses());
                if (element == Element.TIME) {
                    // 効果の続く間、足元で時計が回り続ける
                    ClockEntity.spawn(level, player, ClockMesh.Kind.HASTE, player.position(), 1.7,
                            art.statuses().get(0).ticks(), true);
                }
                ArtFx.self(Fx.server(level), spell, player.getX(), player.getY(), player.getZ(), player.getBbHeight());
                mark(level, player, player, spell, art);
                sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
            }
            case CONE -> {
                for (LivingEntity t : around(level, player, player.position(), art.range())) {
                    Vec3 to = t.getBoundingBox().getCenter().subtract(eye);
                    if (to.length() > art.range() || to.normalize().dot(look) < 0.7 || !player.hasLineOfSight(t)) continue;
                    hit(level, player, t, spell, art, player.position());
                }
                ArtFx.cone(Fx.server(level), spell, eye.x + look.x, eye.y + look.y - 0.3, eye.z + look.z,
                        look.x, look.y, look.z, art.range());
                sound(level, eye, SoundEvents.BLAZE_SHOOT, 0.7F);
            }
            case LINE -> {
                Vec3 end = clip(level, player, eye, eye.add(look.scale(art.range())));
                along(level, player, eye, end, art.radius()).forEach(t -> hit(level, player, t, spell, art, eye));
                ArtFx.beam(Fx.server(level), spell, eye.x + look.x, eye.y + look.y - 0.2, eye.z + look.z, end.x, end.y, end.z);
                sound(level, eye, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F);
            }
            case DASH -> {
                // 少しずつ進めて、体が入る一番遠い場所へ跳ぶ（壁は抜けない）
                Vec3 from = player.position();
                Vec3 to = from;
                for (double d = 0.5; d <= art.range(); d += 0.5) {
                    // 下を向いていても足元の地面で止まらないよう、下向きの分は使わない
                    Vec3 next = from.add(look.x * d, Math.max(0, look.y) * d, look.z * d);
                    if (!level.noCollision(player, player.getBoundingBox().move(next.subtract(from)))) break;
                    to = next;
                }
                Vec3 mid = new Vec3(0, player.getBbHeight() * 0.5, 0);
                along(level, player, from.add(mid), to.add(mid), art.radius()).forEach(t -> hit(level, player, t, spell, art, from));
                player.stopRiding();
                player.teleportTo(to.x, to.y, to.z);
                player.fallDistance = 0;
                ArtFx.beam(Fx.server(level), spell, from.x, from.y + 1, from.z, to.x, to.y + 1, to.z);
                sound(level, to, SoundEvents.ENDER_DRAGON_FLAP, 1.8F);
            }
            case STRIKE -> {
                if (element == Element.TIME) {
                    ClockEntity.spawn(level, player, ClockMesh.Kind.DECAY, at.add(0, 2.0, 0), 1.8, 36, false);
                }
                // 隕石は落ちてきてから当たる
                if (spell == Spells.METEOR) {
                    addZone(player, new Zone(level, spell, art, element, at, now, now + ArtFx.METEOR_FALL_TICKS + 1));
                    sound(level, at, SoundEvents.BLAZE_SHOOT, 0.5F);
                } else {
                    strike(level, player, spell, art, at);
                }
            }
            case CHAIN -> {
                Set<LivingEntity> done = new HashSet<>();
                Vec3 from = eye.add(look);
                LivingEntity t = nearest(level, player, at, 2.0, done);
                for (int i = 0; i < art.count() && t != null; i++) {
                    done.add(t);
                    Vec3 c = t.getBoundingBox().getCenter();
                    ArtFx.beam(Fx.server(level), spell, from.x, from.y, from.z, c.x, c.y, c.z);
                    hit(level, player, t, spell, art, from);
                    from = c;
                    t = nearest(level, player, c, art.radius(), done);
                }
                sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.8F);
            }
            case ZONE_SELF -> addZone(player, new Zone(level, spell, art, element, player.position(), now, now + art.duration()));
            case ZONE_AIM, MINE -> {
                if (element == Element.TIME) {
                    ClockEntity.spawn(level, player, ClockMesh.Kind.STASIS, at, art.radius(), art.duration(), false);
                }
                if (spell == Spells.THORN_FIELD) {
                    NatureEntity.spawn(level, NatureMesh.Kind.ROSES, at, art.radius(), art.duration());
                }
                addZone(player, new Zone(level, spell, art, element, at, now, now + art.duration()));
            }
            case WALL -> {
                // 術者の向きと直交する向き（上下は無視）
                double yaw = Math.toRadians(player.getYRot());
                addZone(player, new Zone(level, spell, art, element, at, now, now + art.duration(),
                        new Vec3(Math.cos(yaw), 0, Math.sin(yaw))));
                sound(level, at, SoundEvents.BLAZE_SHOOT, 0.7F);
            }
            case PRESS -> {
                strike(level, player, spell, art, at);
                ClockEntity.spawn(level, player, ClockMesh.Kind.PRESS, at, art.radius(), art.duration(), false);
                addZone(player, new Zone(level, spell, art, element, at, now, now + art.duration()));
            }
            case METEOR -> MeteorEntity.spawn(level, player, spell, art, at);
            case CLUSTER -> addZone(player, new Zone(level, spell, art, element, at, now, now + art.count() * 5L));
            case BLACK_HOLE -> BlackHoleEntity.spawn(level, player, spell, art, at.add(0, BlackHoleRules.HEIGHT, 0));
            case FIELD -> {
                List<Zone> zones = ZONES.get(player.getUUID());
                if (zones != null) zones.removeIf(z -> z.art().shape() == ArtSpell.Shape.FIELD);
                addZone(player, new Zone(level, spell, art, element, player.position(), now, now + art.duration()));
                DomainCircleEntity.spawn(level, player, element, art.radius(), art.duration());
                // 刻界は音も無し
                if (element != Element.TIME) {
                    sound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.6F);
                    sound(level, player.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F);
                }
            }
        }
    }

    /** プレイヤーの tick ごとに、その人の陣を進める */
    static void tick(ServerLevel level, Player player) {
        tickMarks(level, player, level.getGameTime());
        List<Zone> zones = ZONES.get(player.getUUID());
        if (zones == null) return;
        long now = level.getGameTime();
        for (Zone z : new ArrayList<>(zones)) {
            if (z.level() != level || !player.isAlive() || now >= z.until() || now < z.start()) {
                zones.remove(z);
                continue;
            }
            ArtSpell art = z.art();
            Spell spell = z.spell();
            Vec3 at = z.at();
            long age = now - z.start();
            if (art.shape() == ArtSpell.Shape.STRIKE) {
                // 落下中の隕石
                if (age < ArtFx.METEOR_FALL_TICKS) {
                    ArtFx.meteorFall(Fx.farServer(level), age, at.x, at.y, at.z, art.radius());
                } else {
                    strike(level, player, spell, art, at);
                    zones.remove(z);
                }
                continue;
            }
            if (art.shape() == ArtSpell.Shape.CLUSTER) {
                if (age % 5 == 0) {
                    double r = art.radius() * 1.5;
                    strike(level, player, spell, art,
                            at.add((level.random.nextDouble() * 2 - 1) * r, 0, (level.random.nextDouble() * 2 - 1) * r));
                }
                continue;
            }
            if (art.shape() == ArtSpell.Shape.FIELD) {
                field(level, player, z, now, age);
                continue;
            }
            if (art.shape() == ArtSpell.Shape.PRESS) {
                press(level, player, z, now, age);
                continue;
            }
            if (art.shape() == ArtSpell.Shape.WALL) {
                wall(level, player, z, age);
                continue;
            }
            ArtFx.zone(Fx.server(level), spell, now, age, at.x, at.y, at.z,
                    art.shape() == ArtSpell.Shape.MINE ? 0.8 : art.radius());
            if (art.shape() == ArtSpell.Shape.MINE) {
                // 設置直後の 1 秒は起爆しない。プレイヤーには反応しない
                if (age >= 20 && around(level, player, at, 1.0).stream().anyMatch(t -> !(t instanceof Player))) {
                    strike(level, player, spell, art, at);
                    zones.remove(z);
                }
                continue;
            }
            if (age % ArtSpell.ZONE_INTERVAL != 0) continue;
            if (art.heal() > 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(art.radius(), 3, art.radius()),
                        e -> e.isAlive() && (e instanceof Player
                                || e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())))) {
                    e.heal(art.heal());
                    e.clearFire();
                }
            }
            if (art.damage() > 0) {
                for (LivingEntity t : around(level, player, at, art.radius())) {
                    if (z.element() == Element.LIGHTNING) {
                        SpellFx.thunderbolt(Fx.server(level), t.getX(), t.getY(), t.getZ(), t.getBbHeight());
                    }
                    hit(level, player, t, spell, art, at);
                }
            }
        }
        if (zones.isEmpty()) ZONES.remove(player.getUUID());
    }

    private static void mark(ServerLevel level, Player owner, LivingEntity target, Spell spell, ArtSpell art) {
        int ticks = ArtFx.markTicks(spell, art);
        if (ticks <= 0 || !target.isAlive()) return;
        long now = level.getGameTime();
        MARKS.put(target.getUUID() + spell.name(), new Mark(owner.getUUID(), target, spell, now, now + ticks));
    }

    /** 体に付いた演出を進める。効果が消えたら（浄化・牛乳など）そこで終わる */
    private static void tickMarks(ServerLevel level, Player player, long now) {
        MARKS.values().removeIf(m -> {
            if (!m.owner().equals(player.getUUID())) return false;
            LivingEntity t = m.target();
            if (!t.isAlive() || t.level() != level || now >= m.until() || now < m.start()) return true;
            ArtSpell art = Spells.art(m.spell());
            // 燃焼の演出は火が消えたら終わる
            if (art.burn() > 0 && now > m.start() && !t.isOnFire()) return true;
            if (!art.statuses().isEmpty() && t.getActiveEffects().isEmpty()) return true;
            ArtFx.mark(Fx.server(level), m.spell(), now - m.start(), t.getX(), t.getY(), t.getZ(), t.getBbWidth(), t.getBbHeight());
            return false;
        });
    }

    /** 重圧のエリア：中の敵を毎 tick 地面へ押さえつける。外へは歩いても跳んでも出られない */
    private static void press(ServerLevel level, Player player, Zone z, long now, long age) {
        Vec3 at = z.at();
        double r = z.art().radius();
        SpellFx.pressZone(Fx.server(level), z.element(), now, at.x, at.y, at.z, r);
        for (LivingEntity t : around(level, player, at, r)) {
            t.getPersistentData().putLong(PressRules.PINNED_KEY, now + 2);
            t.setDeltaMovement(0, Math.min(t.getDeltaMovement().y, -PressRules.DOWN_SPEED), 0);
            // プレイヤーの動きはクライアント側なので、速度を送り直す
            if (t instanceof Player) t.hurtMarked = true;
            if (age % ArtSpell.ZONE_INTERVAL == 0) {
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ArtSpell.ZONE_INTERVAL + 2,
                        PressRules.SLOW_AMPLIFIER), player);
            }
        }
    }

    /** 火の壁：触れた敵を {@link ArtSpell#WALL_INTERVAL} ごとに焼く */
    private static void wall(ServerLevel level, Player player, Zone z, long age) {
        Vec3 at = z.at();
        Vec3 side = z.side();
        double half = z.art().radius();
        ArtFx.wall(Fx.server(level), z.spell(), age, at.x, at.y, at.z, side.x, side.z, half, ArtSpell.WALL_HEIGHT);
        if (age % 20 == 0) sound(level, at, SoundEvents.FIRE_AMBIENT, 1.0F);
        if (age % ArtSpell.WALL_INTERVAL != 0) return;
        AABB area = new AABB(at, at).inflate(half + 1, 0, half + 1).expandTowards(0, ArtSpell.WALL_HEIGHT, 0).expandTowards(0, -0.5, 0);
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, area, e -> isTarget(player, e))) {
            double dx = t.getX() - at.x, dz = t.getZ() - at.z, w = t.getBbWidth() * 0.5;
            double along = dx * side.x + dz * side.z, across = dz * side.x - dx * side.z;
            if (Math.abs(along) <= half + w && Math.abs(across) <= ArtSpell.WALL_HALF_THICKNESS + w) {
                hit(level, player, t, z.spell(), z.art(), at);
            }
        }
    }

    /** 展開型の領域：味方には回復と強化、敵には属性ごとの効果を {@link ArtSpell#ZONE_INTERVAL} ごとに掛ける */
    private static void field(ServerLevel level, Player player, Zone z, long now, long age) {
        ArtSpell art = z.art();
        Spell spell = z.spell();
        Element element = z.element();
        Vec3 at = z.at();
        double r = art.radius();
        SpellFx.field(Fx.server(level), element, age, at.x, at.y, at.z, r);
        if (age % ArtSpell.ZONE_INTERVAL != 0) return;

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r),
                e -> e.isAlive() && (e == player || ShadowArmy.isAlly(player, e))
                        && e.getBoundingBox().getCenter().distanceToSqr(at) <= (r + 1) * (r + 1))) {
            if (art.heal() > 0) e.heal(art.heal());
            if (element == Element.WATER || element == Element.FIRE) e.clearFire();
            apply(e, player, art.allies());
        }

        List<LivingEntity> enemies = around(level, player, at, r);
        if (element == Element.EXPLOSION) {
            // 敵がいればその足元、残りは領域内のでたらめな場所で爆発
            for (int i = 0; i < ArtSpell.FIELD_BLASTS; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, d = Math.sqrt(level.random.nextDouble()) * r;
                Vec3 spot = i == 0 && !enemies.isEmpty()
                        ? enemies.get(level.random.nextInt(enemies.size())).position()
                        : at.add(Math.cos(a) * d, 0, Math.sin(a) * d);
                around(level, player, spot, ArtSpell.FIELD_BLAST_RADIUS).forEach(t -> hit(level, player, t, spell, art, spot));
                SpellFx.fieldBlast(Fx.server(level), element, spot.x, spot.y, spot.z, ArtSpell.FIELD_BLAST_RADIUS);
                sound(level, spot, SoundEvents.FIREWORK_ROCKET_BLAST, 0.7F);
            }
            return;
        }
        int drained = 0;
        for (LivingEntity t : enemies) {
            if (element == Element.LIGHTNING) {
                SpellFx.thunderbolt(Fx.server(level), t.getX(), t.getY(), t.getZ(), t.getBbHeight());
            }
            if (element == Element.TIME && !(t instanceof Player)) {
                // 次の判定まで止める。時間停止で長く止まっている相手は短くしない
                long until = Math.max(t.getPersistentData().getLong(TimeRules.FROZEN_KEY), now + ArtSpell.ZONE_INTERVAL + 2);
                t.getPersistentData().putLong(TimeRules.FROZEN_KEY, until);
            }
            hit(level, player, t, spell, art, at);
            // 聖光はアンデッドにもう一度同じだけ当てる
            if (element == Element.LIGHT && t.isInvertedHealAndHarm()) hit(level, player, t, spell, art, at);
            drained++;
        }
        if (element == Element.DARK && drained > 0) player.heal(Math.min(drained, 4));
    }

    private static void addZone(Player player, Zone zone) {
        ZONES.computeIfAbsent(player.getUUID(), k -> new ArrayList<>()).add(zone);
    }

    private static void strike(ServerLevel level, Player player, Spell spell, ArtSpell art, Vec3 at) {
        Element element = spell.element();
        List<LivingEntity> targets = around(level, player, at, art.radius());
        targets.forEach(t -> hit(level, player, t, spell, art, at));
        if (spell == Spells.ROOT_BIND) {
            int ticks = art.statuses().get(0).ticks();
            targets.stream().filter(LivingEntity::isAlive).forEach(t -> NatureEntity.bind(level, t, ticks));
            // 空振りでも狙った場所に根が生える
            if (targets.isEmpty()) NatureEntity.spawn(level, NatureMesh.Kind.ROOTS, at, 1, 40);
        }
        if (spell == Spells.POISON_SPORE) {
            NatureEntity.spawn(level, NatureMesh.Kind.MUSHROOM, at, art.radius(), 100);
        }
        ArtFx.strike(spell == Spells.METEOR ? Fx.farServer(level) : Fx.server(level), spell, at.x, at.y, at.z, art.radius());
        boolean boom = element == Element.EXPLOSION || element == Element.FIRE;
        sound(level, at, boom ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.AMETHYST_BLOCK_CHIME, boom ? 1.1F : 0.7F);
    }

    private static void hit(ServerLevel level, Player player, LivingEntity t, Spell spell, ArtSpell art, Vec3 origin) {
        Element element = spell.element();
        if (art.damage() > 0) {
            // 直前の別の攻撃の無敵時間で消えないようにする
            t.invulnerableTime = 0;
            t.hurt(level.damageSources().indirectMagic(player, player),
                    Reactions.hit(level, player, t, element, art.damage()));
        }
        if (art.burn() > 0) t.igniteForSeconds(art.burn());
        if (art.push() != 0 || art.lift() != 0) {
            Vec3 d = t.position().subtract(origin).multiply(1, 0, 1);
            Vec3 dir = d.lengthSqr() < 1e-4 ? Vec3.ZERO : d.normalize();
            Vec3 v = t.getDeltaMovement();
            t.setDeltaMovement(v.x + dir.x * art.push(), art.lift() < 0 ? art.lift() : Math.max(v.y, art.lift()), v.z + dir.z * art.push());
            t.hurtMarked = true;
            if (art.lift() > 0) Reactions.launched(t);
        }
        apply(t, player, art.statuses());
        mark(level, player, t, spell, art);
    }

    private static void apply(LivingEntity target, Player source, List<ArtSpell.Status> statuses) {
        for (ArtSpell.Status s : statuses) {
            var effect = switch (s.effect()) {
                case SPEED -> MobEffects.MOVEMENT_SPEED;
                case HASTE -> MobEffects.DIG_SPEED;
                case SLOW -> MobEffects.MOVEMENT_SLOWDOWN;
                case RESISTANCE -> MobEffects.DAMAGE_RESISTANCE;
                case POISON -> MobEffects.POISON;
                case WEAKNESS -> MobEffects.WEAKNESS;
                case REGEN -> MobEffects.REGENERATION;
                case WITHER -> MobEffects.WITHER;
                case BLINDNESS -> MobEffects.BLINDNESS;
                case JUMP -> MobEffects.JUMP;
                case SLOW_FALLING -> MobEffects.SLOW_FALLING;
            };
            target.addEffect(new MobEffectInstance(effect, s.ticks(), s.amplifier()), source);
        }
    }

    /** 術者と自分の召喚獣・ペットを除く、範囲内の生き物 */
    private static List<LivingEntity> around(ServerLevel level, Player player, Vec3 at, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r),
                e -> isTarget(player, e) && e.getBoundingBox().getCenter().distanceToSqr(at) <= (r + 1) * (r + 1));
    }

    public static boolean isTarget(Player player, LivingEntity e) {
        return e != player && e.isAlive() && !e.isSpectator() && !ShadowArmy.isAlly(player, e);
    }

    private static List<LivingEntity> along(ServerLevel level, Player player, Vec3 from, Vec3 to, double width) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width + 1), e -> {
            AABB box = e.getBoundingBox().inflate(width);
            return isTarget(player, e) && (box.contains(from) || box.clip(from, to).isPresent());
        });
    }

    private static LivingEntity nearest(ServerLevel level, Player player, Vec3 at, double r, Set<LivingEntity> skip) {
        LivingEntity best = null;
        for (LivingEntity e : around(level, player, at, r)) {
            if (!skip.contains(e) && (best == null || e.distanceToSqr(at) < best.distanceToSqr(at))) best = e;
        }
        return best;
    }

    private static Vec3 clip(ServerLevel level, Player player, Vec3 from, Vec3 to) {
        HitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return block.getType() == HitResult.Type.MISS ? to : block.getLocation();
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
