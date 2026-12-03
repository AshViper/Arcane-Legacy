package com.arcanelegacy.forge.entity;

import com.arcanelegacy.forge.registry.ModEntities;
import net.minecraft.core.BlockPos;
import com.arcanelegacy.fx.FxSprite;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.forge.registry.ModParticles;
import com.arcanelegacy.forge.magic.Fx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.arcanelegacy.forge.magic.Reactions;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 魔法のファイアーボール。挙動は小さな火の玉と同じ（命中で 5 ダメージ＋5 秒炎上、ブロックに当たると着火）。
 * 見た目は ArcaneFireballRenderer、軌跡と着弾の火花はここで出す。殴って打ち返すことはできない。
 */
public class ArcaneFireballEntity extends AbstractHurtingProjectile {
    /** ランクの強さ（撃つときに設定） */
    public float power = 1F;

    public static final float DAMAGE = 5.0F;
    public static final int BURN_SECONDS = 5;

    public ArcaneFireballEntity(EntityType<? extends ArcaneFireballEntity> type, Level level) {
        super(type, level);
    }

    public ArcaneFireballEntity(Level level, LivingEntity owner, Vec3 dir) {
        super(ModEntities.ARCANE_FIREBALL.get(), owner, dir.x, dir.y, dir.z, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 v = getDeltaMovement();
            SpellFx.fireballTrail(Fx.client(level()), getX(), getY() + getBbHeight() / 2, getZ(), v.x, v.y, v.z);
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ModParticles.fx(Element.FIRE, FxSprite.MOTE);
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
        int fireTicks = target.getRemainingFireTicks();
        target.setSecondsOnFire(BURN_SECONDS);
        float damage = DAMAGE * power;
        if (level() instanceof ServerLevel server && getOwner() instanceof Player caster && target instanceof LivingEntity hit) {
            damage = Reactions.hit(server, caster, hit, Element.FIRE, damage);
        }
        if (!target.hurt(fireballDamage(), damage)) {
            target.setRemainingFireTicks(fireTicks);
        }
    }

    /** バニラの火の玉と同じ「fireball」ダメージ（死亡メッセージ・耐性も同じ扱い） */
    private DamageSource fireballDamage() {
        return new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.FIREBALL), this, getOwner());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) return;
        BlockPos pos = result.getBlockPos().relative(result.getDirection());
        if (level().isEmptyBlock(pos)) level().setBlockAndUpdate(pos, BaseFireBlock.getState(level(), pos));
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            Vec3 p = result.getLocation();
            SpellFx.fireballImpact(Fx.server(server), p.x, p.y, p.z);
            com.arcanelegacy.fx.Flair.play(Fx.server(server), "fireball", p.x, p.y, p.z);
            server.playSound(null, p.x, p.y, p.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
            discard();
        }
    }
}
