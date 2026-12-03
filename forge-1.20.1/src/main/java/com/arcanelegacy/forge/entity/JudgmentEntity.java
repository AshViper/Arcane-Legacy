package com.arcanelegacy.forge.entity;

import com.arcanelegacy.fx.ScreenShock;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.forge.magic.Fx;
import com.arcanelegacy.forge.registry.ModEntities;
import com.arcanelegacy.spell.JudgmentRules;
import com.arcanelegacy.spell.LightRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 裁きの光（保存しない）。位置は着弾点で、見た目は JudgmentRenderer。光線が届いた時点でダメージと地形破壊。 */
public class JudgmentEntity extends Entity {
    /** サーバー側のみ。着弾時のダメージ処理 */
    private Runnable strike;

    public JudgmentEntity(EntityType<? extends JudgmentEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, Vec3 at, Runnable strike) {
        JudgmentEntity judgment = new JudgmentEntity(ModEntities.JUDGMENT.get(), level);
        judgment.moveTo(at.x, at.y, at.z, 0F, 0F);
        judgment.strike = strike;
        level.addFreshEntity(judgment);
        judgment.sound(SoundEvents.BEACON_ACTIVATE, 4.0F, 0.7F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (tickCount == JudgmentRules.IMPACT_TICK) ScreenShock.trigger(getX(), getY(), getZ());
            return;
        }
        if (strike == null || tickCount >= JudgmentRules.END_TICK) {
            discard();
            return;
        }
        if (tickCount < JudgmentRules.BEAM_TICK && tickCount % JudgmentRules.CIRCLE_STEP == 1) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 4.0F, 0.6F + tickCount * 0.03F);
        }
        if (tickCount == JudgmentRules.BEAM_TICK) sound(SoundEvents.BEACON_POWER_SELECT, 6.0F, 0.8F);
        if (tickCount == JudgmentRules.IMPACT_TICK) {
            strike.run();
            crater(level);
            SpellFx.judgment(Fx.farServer(level), getX(), getY(), getZ(), LightRules.JUDGMENT_RADIUS, LightRules.JUDGMENT_HEIGHT);
            com.arcanelegacy.fx.Flair.play(Fx.farServer(level), "judgment", getX(), getY(), getZ());
            sound(SoundEvents.GENERIC_EXPLODE, 6.0F, 0.7F);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 6.0F, 1.4F);
        }
    }

    /** mobGriefing が有効なら浅いクレーターを開ける（硬いブロックは壊さない） */
    private void crater(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        // 着弾点の少し下のブロック（地面）を基準にする
        BlockPos origin = BlockPos.containing(getX(), getY() - 0.1, getZ());
        BlockState air = Blocks.AIR.defaultBlockState();
        int r = JudgmentRules.CRATER_RADIUS;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) for (int dy = -JudgmentRules.CRATER_DEPTH; dy <= 1; dy++) for (int dz = -r; dz <= r; dz++) {
            if (!JudgmentRules.inCrater(dx, dy, dz)) continue;
            pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0F || hardness >= JudgmentRules.MAX_BREAKABLE_HARDNESS) continue;
            level.setBlock(pos, air, 2 | 16);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** 空の魔法陣が画面の端で消えないよう、大きめの箱で視野を判定する */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(JudgmentRules.TOP);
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
    protected void defineSynchedData() {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
