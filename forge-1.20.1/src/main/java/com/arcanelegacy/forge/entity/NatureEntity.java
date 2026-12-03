package com.arcanelegacy.forge.entity;

import com.arcanelegacy.fx.NatureMesh;
import com.arcanelegacy.forge.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 自然の魔法の立体モデル（演出用・保存しない）。見た目は NatureRenderer。 */
public class NatureEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(NatureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(NatureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(NatureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH =
            SynchedEntityData.defineId(NatureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT =
            SynchedEntityData.defineId(NatureEntity.class, EntityDataSerializers.FLOAT);
    /** 縛っている相手のエンティティ ID（0 なら動かない） */
    private static final EntityDataAccessor<Integer> FOLLOW =
            SynchedEntityData.defineId(NatureEntity.class, EntityDataSerializers.INT);

    /** サーバー側のみ */
    private LivingEntity target;

    public NatureEntity(EntityType<? extends NatureEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, NatureMesh.Kind kind, Vec3 pos, double radius, int duration) {
        level.addFreshEntity(create(level, kind, pos, radius, duration));
    }

    /** 相手に巻き付く根。相手が倒れるか鈍足が消えたら一緒に消える */
    public static void bind(ServerLevel level, LivingEntity target, int duration) {
        NatureEntity e = create(level, NatureMesh.Kind.ROOTS, target.position(), 1, duration);
        e.entityData.set(WIDTH, target.getBbWidth());
        e.entityData.set(HEIGHT, target.getBbHeight());
        e.entityData.set(FOLLOW, target.getId());
        e.target = target;
        level.addFreshEntity(e);
    }

    private static NatureEntity create(ServerLevel level, NatureMesh.Kind kind, Vec3 pos, double radius, int duration) {
        NatureEntity e = new NatureEntity(ModEntities.NATURE.get(), level);
        e.moveTo(pos.x, pos.y, pos.z, 0F, 0F);
        e.entityData.set(KIND, kind.ordinal());
        e.entityData.set(RADIUS, (float) radius);
        e.entityData.set(DURATION, duration);
        return e;
    }

    public NatureMesh.Kind getKind() {
        NatureMesh.Kind[] all = NatureMesh.Kind.values();
        int i = entityData.get(KIND);
        return i >= 0 && i < all.length ? all[i] : NatureMesh.Kind.ROOTS;
    }

    public int getDuration() {
        return entityData.get(DURATION);
    }

    public float getRadius() {
        return entityData.get(RADIUS);
    }

    public float getTargetWidth() {
        return entityData.get(WIDTH);
    }

    public float getTargetHeight() {
        return entityData.get(HEIGHT);
    }

    /** 縛っている相手。いなければ null */
    public Entity getFollowed() {
        int id = entityData.get(FOLLOW);
        return id == 0 ? null : level().getEntity(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount >= getDuration()) {
            discard();
            return;
        }
        if (target == null) return;
        if (!target.isAlive() || target.level() != level()
                || tickCount > 1 && !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            discard();
            return;
        }
        setPos(target.getX(), target.getY(), target.getZ());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(getRadius() + 4);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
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
        entityData.define(DURATION, 20);
        entityData.define(RADIUS, 1F);
        entityData.define(WIDTH, 0.6F);
        entityData.define(HEIGHT, 1.8F);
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
