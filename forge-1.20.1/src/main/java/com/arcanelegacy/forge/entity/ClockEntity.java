package com.arcanelegacy.forge.entity;

import com.arcanelegacy.fx.ClockMesh;
import com.arcanelegacy.forge.registry.ModEntities;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 時間の魔法の時計（演出用・保存しない）。サーバーは追従と時を刻む音、見た目は ClockRenderer。 */
public class ClockEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(ClockEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ClockEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(ClockEntity.class, EntityDataSerializers.INT);
    /** 追いかける相手のエンティティ ID（0 なら動かない） */
    private static final EntityDataAccessor<Integer> FOLLOW =
            SynchedEntityData.defineId(ClockEntity.class, EntityDataSerializers.INT);

    /** 刻界領域は 1 人 1 つ。張り直したら前の時計を消す */
    private static final Map<UUID, ClockEntity> DOMAINS = new HashMap<>();

    /** サーバー側のみ。この人が倒れたら消える */
    private Player owner;

    public ClockEntity(EntityType<? extends ClockEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, Player owner, ClockMesh.Kind kind, Vec3 pos, double radius, int duration,
                             boolean follow) {
        ClockEntity clock = new ClockEntity(ModEntities.CLOCK.get(), level);
        clock.moveTo(pos.x, pos.y, pos.z, owner.getYRot(), 0F);
        clock.entityData.set(KIND, kind.ordinal());
        clock.entityData.set(RADIUS, (float) radius);
        clock.entityData.set(DURATION, duration);
        if (follow) clock.entityData.set(FOLLOW, owner.getId());
        clock.owner = owner;
        if (kind == ClockMesh.Kind.DOMAIN) {
            ClockEntity old = DOMAINS.put(owner.getUUID(), clock);
            if (old != null) old.discard();
        }
        level.addFreshEntity(clock);
    }

    public ClockMesh.Kind getKind() {
        ClockMesh.Kind[] all = ClockMesh.Kind.values();
        int i = entityData.get(KIND);
        return i >= 0 && i < all.length ? all[i] : ClockMesh.Kind.STOP;
    }

    public float getRadius() {
        return entityData.get(RADIUS);
    }

    public int getDuration() {
        return entityData.get(DURATION);
    }

    /** 追いかけている相手。いなければ null */
    public Entity getFollowed() {
        int id = entityData.get(FOLLOW);
        return id == 0 ? null : level().getEntity(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount >= getDuration() || owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level()) {
            discard();
            return;
        }
        if (entityData.get(FOLLOW) != 0) setPos(owner.getX(), owner.getY(), owner.getZ());
        sounds();
    }

    /** 時を刻む音。時間停止は止まった後は静まり返り、解ける時に鐘が鳴る */
    private void sounds() {
        SoundEvent tick = SoundEvents.NOTE_BLOCK_HAT.value();
        int left = getDuration() - tickCount;
        switch (getKind()) {
            case STOP -> {
                if (tickCount < ClockMesh.FREEZE_TICK) {
                    if (tickCount % 2 == 0) sound(tick, 1.0F, 0.8F + tickCount * 0.08F);
                } else if (tickCount == ClockMesh.FREEZE_TICK) {
                    sound(SoundEvents.BELL_BLOCK, 2.0F, 0.5F);
                } else if (left == 10) {
                    sound(SoundEvents.BELL_BLOCK, 1.5F, 1.0F);
                }
            }
            case REWIND -> {
                if (tickCount % 2 == 0) sound(tick, 0.8F, Math.max(0.5F, 2.0F - tickCount * 0.04F));
            }
            case HASTE -> {
                if (tickCount < 30 && tickCount % 3 == 0) sound(tick, 0.6F, 1.8F);
            }
            case STASIS -> {
                if (tickCount % 30 == 1) sound(tick, 1.2F, 0.5F);
            }
            case DECAY -> {
                if (left == ClockMesh.SHATTER_TICKS) {
                    sound(SoundEvents.GLASS_BREAK, 1.5F, 0.7F);
                } else if (left > ClockMesh.SHATTER_TICKS && tickCount % Math.max(1, 6 - tickCount / 5) == 0) {
                    sound(tick, 1.0F, 0.8F + tickCount * 0.04F);
                }
            }
            case DOMAIN -> {
                // チク・タクを交互に
                if (tickCount % 20 == 1) sound(tick, 2.0F, tickCount % 40 == 1 ? 1.0F : 0.7F);
                if (tickCount == 8) sound(SoundEvents.BELL_BLOCK, 2.0F, 0.6F);
            }
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(getRadius() + 8);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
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
        entityData.define(KIND, 0);
        entityData.define(RADIUS, 1F);
        entityData.define(DURATION, 20);
        entityData.define(FOLLOW, 0);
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
