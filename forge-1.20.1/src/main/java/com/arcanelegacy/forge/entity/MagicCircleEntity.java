package com.arcanelegacy.forge.entity;

import com.arcanelegacy.effect.MagicCircleRules;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.forge.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import com.arcanelegacy.forge.network.ModNetwork;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * 術者の前に展開する魔法陣（演出用・保存しない）。
 * 向きは yRot/xRot（スポーンパケットで同期）、色は同期データ。
 * 詠唱時間の間は術者や標的に追従し、唱え終わったら onRelease を呼んで魔法を放つ。
 * 術者がダメージを受けた・倒れた・いなくなったら中断して消える。
 */
public class MagicCircleEntity extends Entity {
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.INT);
    /** 属性（Element の順番）。魔法陣の絵を属性ごとに変える */
    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.INT);

    /** 唱え終わる tick（詠唱時間） */
    private static final EntityDataAccessor<Integer> RELEASE =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.INT);

    /** 魔法の規模（MagicCircleRules.tier） */
    private static final EntityDataAccessor<Integer> TIER =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.INT);

    /** サーバー側のみ。術者と、詠唱中の追従処理 */
    private Player caster;
    private Consumer<MagicCircleEntity> follow;
    /** サーバー側のみ。中断した時の後始末と、直前の tick の術者の被ダメージ時間 */
    private Runnable onInterrupt;
    private int lastHurtTime;
    /** サーバー側のみ。魔法を放つ処理 */
    private Consumer<MagicCircleEntity> onRelease;

    public MagicCircleEntity(EntityType<? extends MagicCircleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        // 大きな陣は中心が画面外でも見えるので、視錐台で消さない
        this.noCulling = true;
    }

    public static MagicCircleEntity spawn(Level level, Vec3 pos, float yRot, float xRot, int color, Element element, int tier,
                                          Player caster, int castTicks, Consumer<MagicCircleEntity> follow,
                                          Consumer<MagicCircleEntity> onRelease) {
        MagicCircleEntity circle = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), level);
        circle.moveTo(pos.x, pos.y, pos.z, yRot, xRot);
        circle.entityData.set(COLOR, color);
        circle.entityData.set(ELEMENT, element.ordinal());
        circle.entityData.set(RELEASE, castTicks);
        circle.entityData.set(TIER, tier);
        circle.caster = caster;
        circle.lastHurtTime = caster.hurtTime;
        circle.follow = follow;
        circle.onRelease = onRelease;
        level.addFreshEntity(circle);
        return circle;
    }

    public Element getElement() {
        Element[] all = Element.values();
        int i = entityData.get(ELEMENT);
        return i >= 0 && i < all.length ? all[i] : Element.FIRE;
    }

    public int getTier() {
        return entityData.get(TIER);
    }

    /** この術者がまだ唱えている陣か（唱え終わる直前は離しても放つ） */
    public boolean isCastingBy(Player player) {
        return onRelease != null && caster == player && !isRemoved() && tickCount < getReleaseTick() - 1;
    }

    /** 詠唱をやめて消える */
    public void abort() {
        onRelease = null;
        if (onInterrupt != null) onInterrupt.run();
        if (caster instanceof ServerPlayer player) ModNetwork.sendCasting(player, 0);
        discard();
    }

    public void setOnInterrupt(Runnable onInterrupt) {
        this.onInterrupt = onInterrupt;
    }

    public int getReleaseTick() {
        return entityData.get(RELEASE);
    }

    public int getColor() {
        return entityData.get(COLOR);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(COLOR, 0xFFFFFF);
        entityData.define(ELEMENT, 0);
        entityData.define(RELEASE, MagicCircleRules.OPEN_TICKS);
        entityData.define(TIER, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        int release = getReleaseTick();
        if (onRelease != null) {
            // 攻撃を受けると hurtTime が増える
            boolean hurt = caster != null && caster.hurtTime > lastHurtTime;
            if (caster != null) lastHurtTime = caster.hurtTime;
            if (hurt || caster == null || !caster.isAlive() || caster.isRemoved() || caster.level() != level()) {
                abort();
                return;
            }
            if (follow != null) follow.accept(this);
            if (tickCount >= release) {
                onRelease.accept(this);
                onRelease = null;
            } else if (tickCount % 8 == 0) {
                level().playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.6F, 0.7F + 1.1F * tickCount / release);
            }
        }
        if (tickCount >= release + MagicCircleRules.AFTER_TICKS) discard();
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
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
