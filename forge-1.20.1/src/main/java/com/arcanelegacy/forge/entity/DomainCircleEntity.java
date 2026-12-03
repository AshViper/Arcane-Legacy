package com.arcanelegacy.forge.entity;

import com.arcanelegacy.spell.Element;
import com.arcanelegacy.forge.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 展開型の領域の大魔法陣（演出用・保存しない）。1 人 1 つ。見た目は DomainCircleRenderer。 */
public class DomainCircleEntity extends Entity {
    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(DomainCircleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(DomainCircleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(DomainCircleEntity.class, EntityDataSerializers.INT);

    private static final Map<UUID, DomainCircleEntity> ACTIVE = new HashMap<>();

    /** サーバー側のみ。この人が倒れたら消える */
    private Player owner;

    public DomainCircleEntity(EntityType<? extends DomainCircleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, Player owner, Element element, double radius, int duration) {
        DomainCircleEntity domain = new DomainCircleEntity(ModEntities.DOMAIN_CIRCLE.get(), level);
        domain.moveTo(owner.getX(), owner.getY(), owner.getZ(), 0F, 0F);
        domain.entityData.set(ELEMENT, element.ordinal());
        domain.entityData.set(RADIUS, (float) radius);
        domain.entityData.set(DURATION, duration);
        domain.owner = owner;
        DomainCircleEntity old = ACTIVE.put(owner.getUUID(), domain);
        if (old != null) old.discard();
        level.addFreshEntity(domain);
    }

    public Element getElement() {
        Element[] all = Element.values();
        int i = entityData.get(ELEMENT);
        return i >= 0 && i < all.length ? all[i] : Element.FIRE;
    }

    public float getRadius() {
        return entityData.get(RADIUS);
    }

    public int getDuration() {
        return entityData.get(DURATION);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount >= getDuration() || owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level()) {
            discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(getRadius() * 1.5 + 14);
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
        entityData.define(ELEMENT, 0);
        entityData.define(RADIUS, 1F);
        entityData.define(DURATION, 20);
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
