package com.arcanelegacy.forge.magic;

import com.arcanelegacy.spell.SpellRank;
import com.arcanelegacy.fx.ExplosionFx;
import com.arcanelegacy.spell.ExplosionRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** 進行中のエクスプロージョン。溜め → 起爆 → 余韻を毎 tick 進める（演出は common の ExplosionFx）。 */
public final class ExplosionSequence {
    private static final List<Running> RUNNING = new ArrayList<>();

    private static final class Running {
        final ServerLevel level;
        final Player player;
        final Vec3 at;
        final SpellRank rank;
        int age;

        Running(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
            this.level = level;
            this.player = player;
            this.at = at;
            this.rank = rank;
        }
    }

    private ExplosionSequence() {}

    static void start(ServerLevel level, Player player, Vec3 at, SpellRank rank) {
        RUNNING.add(new Running(level, player, at, rank));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) advance();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RUNNING.clear();
    }

    private static void advance() {
        for (Iterator<Running> it = RUNNING.iterator(); it.hasNext(); ) {
            Running run = it.next();
            int t = run.age++;
            // 溜めの間に術者が倒れた・抜けたら不発
            if (t <= ExplosionFx.CHARGE_TICKS && (!run.player.isAlive() || run.player.isRemoved())) {
                it.remove();
                continue;
            }
            ExplosionFx.tick(Fx.farServer(run.level), t, run.at.x, run.at.y, run.at.z, ExplosionRules.RADIUS);
            if (t == ExplosionFx.CHARGE_TICKS) SpellCaster.detonateExplosion(run.level, run.player, run.at, run.rank);
            sounds(run, t);
            if (t >= ExplosionFx.DURATION_TICKS) it.remove();
        }
    }

    private static void sounds(Running run, int t) {
        int d = t - ExplosionFx.CHARGE_TICKS;
        if (t == 0) play(run, SoundEvents.BEACON_ACTIVATE, 4.0F, 0.5F);
        else if (d < 0 && t % 6 == 0) play(run, SoundEvents.BEACON_AMBIENT, 4.0F, 0.6F + 1.4F * t / ExplosionFx.CHARGE_TICKS);
        else if (d == 8 || d == 22 || d == 45) play(run, SoundEvents.LIGHTNING_BOLT_THUNDER, 7.0F, 0.5F);
    }

    private static void play(Running run, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        run.level.playSound(null, run.at.x, run.at.y, run.at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
