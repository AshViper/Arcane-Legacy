package com.arcanelegacy.neoforge.magic;

import com.arcanelegacy.neoforge.shadow.ShadowArmy;
import com.arcanelegacy.spell.SpellRank;
import com.arcanelegacy.fx.ClockMesh;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.neoforge.entity.ClockEntity;
import com.arcanelegacy.spell.TimeRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 時間停止と時戻し（サーバー側）。 */
public final class TimeHandler {
    private record Snapshot(String dimension, long time, Vec3 pos, float health) {}

    private static final Map<UUID, Deque<Snapshot>> HISTORY = new HashMap<>();

    private TimeHandler() {}

    /** 周りの生き物の時間を止める。プレイヤーと自分の召喚獣・ペットは止めない */
    static void stop(ServerLevel level, Player caster, SpellRank rank) {
        if (!caster.isAlive()) return;
        double r = TimeRules.STOP_RADIUS;
        int ticks = rank.scaleTicks(TimeRules.STOP_TICKS);
        long until = level.getGameTime() + ticks;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(r),
                e -> !(e instanceof Player) && e.isAlive() && e.distanceToSqr(caster) <= r * r && !ShadowArmy.isAlly(caster, e))) {
            e.getPersistentData().putLong(TimeRules.FROZEN_KEY, until);
        }
        SpellFx.timeStop(Fx.farServer(level), caster.getX(), caster.getY(), caster.getZ(), r);
        ClockEntity.spawn(level, caster, ClockMesh.Kind.STOP, caster.position(), r, ticks, false);
        sound(level, caster, SoundEvents.BELL_RESONATE, 0.6F);
        sound(level, caster, SoundEvents.BEACON_DEACTIVATE, 0.5F);
    }

    /** 記録の中で一番古い時点（最大 REWIND_TICKS 前）の位置と体力に戻る。体力は減らさない */
    static void rewind(ServerLevel level, Player player, SpellRank rank) {
        if (!player.isAlive()) return;
        Deque<Snapshot> history = HISTORY.get(player.getUUID());
        Snapshot past = history == null ? null : history.peekFirst();
        if (past == null || !past.dimension().equals(level.dimension().location().toString())) return;
        Vec3 from = player.position();
        Vec3 to = past.pos();
        player.stopRiding();
        player.teleportTo(to.x, to.y, to.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0;
        player.clearFire();
        if (past.health() > player.getHealth()) player.setHealth(Math.min(past.health(), player.getMaxHealth()));
        history.clear();
        // コモンより上は、戻ったあとに追加で回復する
        player.heal((rank.power() - 1) * TimeRules.REWIND_BONUS_HEAL);
        SpellFx.timeRewind(Fx.server(level), from.x, from.y, from.z, to.x, to.y, to.z, player.getBbHeight());
        com.arcanelegacy.fx.Flair.play(Fx.server(level), "time_rewind", to.x, to.y, to.z);
        // 戻った先に大きな逆回りの時計、元いた場所に小さな残像
        ClockEntity.spawn(level, player, ClockMesh.Kind.REWIND, to, 3.5, 50, false);
        ClockEntity.spawn(level, player, ClockMesh.Kind.REWIND, from, 1.8, 30, false);
        sound(level, player, SoundEvents.BELL_RESONATE, 1.6F);
        sound(level, player, SoundEvents.ENDERMAN_TELEPORT, 0.7F);
    }

    /** 止まっている相手は tick そのものを飛ばす */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof LivingEntity living && holdFrozen(living)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level() instanceof ServerLevel level) record(level, event.getEntity());
    }

    /** 停止中なら true。無敵時間だけは進めて、止まった相手を続けて攻撃できるようにする */
    private static boolean holdFrozen(LivingEntity e) {
        if (e.level().isClientSide() || e instanceof Player) return false;
        var data = e.getPersistentData();
        long until = data.getLong(TimeRules.FROZEN_KEY);
        if (until == 0) return false;
        long left = until - e.level().getGameTime();
        // 倒れた相手は死亡の動きを進める。長すぎる値は別の世界の時刻なので捨てる
        if (left <= 0 || left > SpellRank.LEGEND.scaleTicks(TimeRules.STOP_TICKS) || e.isDeadOrDying()) {
            data.remove(TimeRules.FROZEN_KEY);
            return false;
        }
        if (e.invulnerableTime > 0) e.invulnerableTime--;
        if (e.hurtTime > 0) e.hurtTime--;
        return true;
    }

    private static void record(ServerLevel level, Player player) {
        if (!player.isAlive()) {
            HISTORY.remove(player.getUUID());
            return;
        }
        long now = level.getGameTime();
        if (now % TimeRules.RECORD_INTERVAL != 0) return;
        Deque<Snapshot> history = HISTORY.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        String dimension = level.dimension().location().toString();
        // 別のディメンション・別の世界・古すぎる記録は捨てる
        history.removeIf(s -> !s.dimension().equals(dimension) || s.time() > now || now - s.time() > TimeRules.REWIND_TICKS);
        history.addLast(new Snapshot(dimension, now, player.position(), player.getHealth()));
    }

    private static void sound(ServerLevel level, Player at, net.minecraft.sounds.SoundEvent sound, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
