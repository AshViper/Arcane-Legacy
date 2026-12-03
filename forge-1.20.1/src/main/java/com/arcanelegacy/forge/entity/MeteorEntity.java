package com.arcanelegacy.forge.entity;

import com.arcanelegacy.fx.ScreenShock;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.forge.magic.ArtCaster;
import com.arcanelegacy.forge.magic.Fx;
import com.arcanelegacy.forge.magic.Reactions;
import com.arcanelegacy.forge.registry.ModEntities;
import com.arcanelegacy.spell.ArtSpell;
import com.arcanelegacy.spell.MeteorRules;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 落ちてくる隕石（保存しない）。位置は着弾点で、見た目は MeteorRenderer。地形は壊さない。 */
public class MeteorEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);

    /** サーバー側のみ */
    private Player caster;
    private Spell spell;
    private ArtSpell art;

    public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, Player caster, Spell spell, ArtSpell art, Vec3 target) {
        MeteorEntity meteor = new MeteorEntity(ModEntities.METEOR.get(), level);
        meteor.moveTo(target.x, target.y, target.z, caster.getYRot(), 0F);
        meteor.entityData.set(RADIUS, (float) art.radius());
        meteor.caster = caster;
        meteor.spell = spell;
        meteor.art = art;
        level.addFreshEntity(meteor);
        meteor.sound(SoundEvents.END_PORTAL_SPAWN, 3.0F, 0.6F);
    }

    public float getRadius() {
        return entityData.get(RADIUS);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (tickCount == MeteorRules.IMPACT_TICK) ScreenShock.trigger(getX(), getY(), getZ());
            return;
        }
        if (caster == null || caster.isRemoved() || caster.level() != level
                || tickCount >= MeteorRules.IMPACT_TICK + MeteorRules.AFTER_TICKS) {
            discard();
            return;
        }
        if (tickCount == MeteorRules.OPEN_TICKS) sound(SoundEvents.BLAZE_SHOOT, 6.0F, 0.5F);
        if (tickCount > MeteorRules.OPEN_TICKS && tickCount < MeteorRules.IMPACT_TICK) {
            double[] p = MeteorRules.position(tickCount, getYRot());
            SpellFx.meteorTrail(Fx.farServer(level), getX() + p[0], getY() + p[1], getZ() + p[2]);
            if (tickCount % 8 == 0) sound(SoundEvents.FIRECHARGE_USE, 5.0F, 0.5F);
        } else if (tickCount == MeteorRules.IMPACT_TICK) {
            impact(level);
        } else if (tickCount > MeteorRules.IMPACT_TICK) {
            SpellFx.meteorEmbers(Fx.farServer(level), getX(), getY(), getZ(), MeteorRules.BURN_RADIUS);
            if (tickCount % MeteorRules.BURN_INTERVAL == 0) {
                for (LivingEntity t : targets(level, MeteorRules.BURN_RADIUS)) {
                    t.setSecondsOnFire(3);
                    damage(level, t, MeteorRules.BURN_DAMAGE * art.power());
                }
            }
        }
    }

    private void impact(ServerLevel level) {
        double radius = art.radius();
        for (LivingEntity t : targets(level, radius)) {
            Vec3 d = t.position().subtract(position());
            float k = MeteorRules.falloff(d.length(), radius);
            t.setSecondsOnFire(art.burn());
            damage(level, t, art.damage() * k);
            Vec3 flat = d.multiply(1, 0, 1);
            Vec3 dir = flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize();
            t.setDeltaMovement(dir.x * art.push() * k, art.lift() * k, dir.z * art.push() * k);
            t.hurtMarked = true;
            Reactions.launched(t);
        }
        SpellFx.meteorImpact(Fx.farServer(level), getX(), getY(), getZ(), radius);
        sound(SoundEvents.GENERIC_EXPLODE, 8.0F, 0.5F);
        sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 6.0F, 0.6F);
    }

    private java.util.List<LivingEntity> targets(ServerLevel level, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(radius),
                t -> ArtCaster.isTarget(caster, t) && t.distanceToSqr(position()) <= radius * radius);
    }

    private void damage(ServerLevel level, LivingEntity t, float amount) {
        // 直前の別の攻撃の無敵時間で消えないようにする
        t.invulnerableTime = 0;
        t.hurt(level.damageSources().indirectMagic(caster, caster),
                Reactions.hit(level, caster, t, spell.element(), amount));
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** 空の隕石や火柱が画面の端で消えないよう、大きめの箱で視野を判定する */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(MeteorRules.HEIGHT + MeteorRules.SLANT);
    }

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
        entityData.define(RADIUS, 10F);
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
