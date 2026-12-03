package com.arcanelegacy.forge.entity;

import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.forge.magic.ArtCaster;
import com.arcanelegacy.forge.magic.Fx;
import com.arcanelegacy.forge.magic.Reactions;
import com.arcanelegacy.forge.registry.ModEntities;
import com.arcanelegacy.spell.ArtSpell;
import com.arcanelegacy.spell.BlackHoleRules;
import com.arcanelegacy.spell.Spell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * ブラックホール本体（保存しない）。サーバーで引力・潮汐ダメージ・蒸発を進め、
 * 見た目はクライアントの BlackHoleRenderer が描く。術者と味方は引き込まれない。
 */
public class BlackHoleEntity extends Entity {
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(BlackHoleEntity.class, EntityDataSerializers.INT);

    /** サーバー側のみ */
    private Player caster;
    private Spell spell;
    private ArtSpell art;

    public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, Player caster, Spell spell, ArtSpell art, Vec3 center) {
        BlackHoleEntity hole = new BlackHoleEntity(ModEntities.BLACK_HOLE.get(), level);
        hole.setPos(center.x, center.y, center.z);
        hole.entityData.set(DURATION, art.duration());
        hole.caster = caster;
        hole.spell = spell;
        hole.art = art;
        level.addFreshEntity(hole);
        hole.sound(SoundEvents.BEACON_ACTIVATE, 3.0F, 0.5F);
        hole.sound(SoundEvents.END_PORTAL_SPAWN, 2.0F, 0.6F);
    }

    public int getDuration() {
        return entityData.get(DURATION);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.level() != level) {
            discard();
            return;
        }
        double floor = getY() - BlackHoleRules.HEIGHT;
        if (tickCount >= getDuration()) {
            evaporate(level, floor);
            discard();
            return;
        }
        SpellFx.blackHole(Fx.farServer(level), tickCount, getDuration(), getX(), getY(), getZ(), floor, art.radius());
        if (tickCount % 20 == 5) sound(SoundEvents.BEACON_AMBIENT, 4.0F, 0.5F);
        if (tickCount % 10 == 0) sound(SoundEvents.PORTAL_AMBIENT, 2.0F, 0.5F + (float) tickCount / getDuration());
        attract(level);
    }

    private void attract(ServerLevel level) {
        Vec3 center = position();
        double radius = art.radius();
        double scale = BlackHoleRules.scale(tickCount, getDuration());
        for (Entity e : level.getEntities(this, new AABB(center, center).inflate(radius), this::pullable)) {
            Vec3 to = center.subtract(e.getBoundingBox().getCenter());
            double d = to.length();
            if (d > radius) continue;
            Vec3 in = d < 1e-3 ? Vec3.ZERO : to.scale(1 / d);
            Vec3 around = new Vec3(-in.z, 0, in.x);
            double a = BlackHoleRules.pull(d) * scale;
            Vec3 v = e.getDeltaMovement();
            if (d < BlackHoleRules.CAPTURE) {
                // 中心の近くでは勢いを失い、重力も打ち消されて抜け出せない
                v = v.scale(0.6).add(to.scale(0.12 * scale)).add(0, 0.05, 0);
            } else {
                v = v.add(in.scale(a)).add(around.scale(a * BlackHoleRules.SWIRL));
            }
            e.setDeltaMovement(v);
            e.hurtMarked = true;
            e.fallDistance = 0;

            if (e instanceof LivingEntity t && tickCount % ArtSpell.ZONE_INTERVAL == 0) {
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, BlackHoleRules.dilation(d)), caster);
                damage(level, t, art.damage() * BlackHoleRules.tidal(d));
                // ダメージのノックバックで弾き出されないようにする
                t.setDeltaMovement(v);
            }
        }
    }

    /** ホーキング放射による蒸発: 溜め込んだ分を一気に放ってはじける */
    private void evaporate(ServerLevel level, double floor) {
        Vec3 center = position();
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(BlackHoleRules.BURST_RADIUS), this::pullable)) {
            Vec3 d = t.getBoundingBox().getCenter().subtract(center);
            if (d.length() > BlackHoleRules.BURST_RADIUS) continue;
            damage(level, t, BlackHoleRules.BURST_DAMAGE * art.power());
            Vec3 flat = d.multiply(1, 0, 1);
            Vec3 dir = flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize();
            t.setDeltaMovement(dir.x * BlackHoleRules.BURST_PUSH, 0.5, dir.z * BlackHoleRules.BURST_PUSH);
            t.hurtMarked = true;
            Reactions.launched(t);
        }
        SpellFx.blackHoleBurst(Fx.farServer(level), center.x, center.y, center.z, floor);
        sound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.5F);
        sound(SoundEvents.BEACON_DEACTIVATE, 3.0F, 1.6F);
    }

    private void damage(ServerLevel level, LivingEntity t, float amount) {
        // 直前の別の攻撃の無敵時間で消えないようにする
        t.invulnerableTime = 0;
        t.hurt(level.damageSources().indirectMagic(caster, caster),
                Reactions.hit(level, caster, t, spell.element(), amount));
    }

    /** 生き物（術者・味方以外）と、落ちているアイテム、飛んでいる物 */
    private boolean pullable(Entity e) {
        if (e.isSpectator() || !e.isAlive()) return false;
        if (e instanceof LivingEntity t) {
            return ArtCaster.isTarget(caster, t) && !(t instanceof Player p && p.isCreative());
        }
        return e instanceof ItemEntity || e instanceof Projectile;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** 円盤とジェットが画面の端で消えないよう、大きめの箱で視野を判定する */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(BlackHoleRules.JET_LENGTH + 1);
    }

    /** 当たり判定は小さいので、そのままだと少し離れただけで描かれなくなる */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DURATION, 140);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
