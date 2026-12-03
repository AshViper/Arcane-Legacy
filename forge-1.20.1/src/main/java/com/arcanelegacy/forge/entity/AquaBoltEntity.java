package com.arcanelegacy.forge.entity;

import com.arcanelegacy.forge.registry.ModEntities;
import com.arcanelegacy.forge.registry.ModParticles;
import com.arcanelegacy.spell.AquaBoltRules;
import net.minecraft.core.BlockPos;
import com.arcanelegacy.fx.FxSprite;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.forge.magic.Fx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.arcanelegacy.forge.magic.Reactions;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 魔法の水弾。命中で魔法ダメージ＋ノックバック＋消火。火に強い相手（炎上しない mob）には倍のダメージ。
 * ブロックに当たると着弾点のまわりの火を消す。見た目は AquaBoltRenderer。殴って打ち返すことはできない。
 */
public class AquaBoltEntity extends AbstractHurtingProjectile {
    /** ランクの強さ（撃つときに設定） */
    public float power = 1F;

    public AquaBoltEntity(EntityType<? extends AquaBoltEntity> type, Level level) {
        super(type, level);
    }

    public AquaBoltEntity(Level level, LivingEntity owner, Vec3 dir) {
        super(ModEntities.AQUA_BOLT.get(), owner, dir.x, dir.y, dir.z, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 v = getDeltaMovement();
            SpellFx.aquaBoltTrail(Fx.client(level()), getX(), getY() + getBbHeight() / 2, getZ(), v.x, v.y, v.z);
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ModParticles.fx(Element.WATER, FxSprite.SPARK);
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity target = result.getEntity();
        target.clearFire();
        float damage = AquaBoltRules.DAMAGE * power;
        if (target.fireImmune()) damage *= AquaBoltRules.FIRE_IMMUNE_MULTIPLIER;
        Entity owner = getOwner();
        if (level() instanceof ServerLevel server && owner instanceof Player caster && target instanceof LivingEntity wet) {
            damage = Reactions.hit(server, caster, wet, Element.WATER, damage);
        }
        if (target.hurt(level().damageSources().indirectMagic(this, owner), damage) && target instanceof LivingEntity living) {
            Vec3 v = getDeltaMovement().normalize();
            living.knockback(AquaBoltRules.KNOCKBACK, -v.x, -v.z);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) return;
        int r = AquaBoltRules.EXTINGUISH_RADIUS;
        BlockPos center = result.getBlockPos().relative(result.getDirection());
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (level().getBlockState(pos).is(BlockTags.FIRE)) level().removeBlock(pos, false);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            Vec3 p = result.getLocation();
            SpellFx.aquaBoltImpact(Fx.server(server), p.x, p.y, p.z);
            com.arcanelegacy.fx.Flair.play(Fx.server(server), "aqua_bolt", p.x, p.y, p.z);
            server.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.8F, 1.2F);
            discard();
        }
    }
}
