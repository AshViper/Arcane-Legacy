package com.arcanelegacy.neoforge.magic;

import com.arcanelegacy.fx.FxOut;
import com.arcanelegacy.neoforge.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** common の SpellFx が粒子を出す先。サーバーは周りのプレイヤーへ送り、クライアントはその場に出す。 */
public final class Fx {
    private Fx() {}

    /** 数 0 の sendParticles は 1 粒を (dx,dy,dz)×speed の速度で出す（その場に置く粒子は大きさ・寿命として読む） */
    public static FxOut server(ServerLevel level) {
        return (e, s, x, y, z, vx, vy, vz) -> level.sendParticles(ModParticles.fx(e, s), x, y, z, 0, vx, vy, vz, 1.0);
    }

    /** 核爆発のように遠くからも見せたい演出用: 遠距離でも届く強制送信で、周りの全プレイヤーへ送る */
    public static FxOut farServer(ServerLevel level) {
        double max = com.arcanelegacy.spell.ExplosionRules.FX_DISTANCE;
        return (e, s, x, y, z, vx, vy, vz) -> {
            for (net.minecraft.server.level.ServerPlayer p : level.players()) {
                if (p.distanceToSqr(x, y, z) <= max * max) {
                    level.sendParticles(p, ModParticles.fx(e, s), true, x, y, z, 0, vx, vy, vz, 1.0);
                }
            }
        };
    }

    public static FxOut client(Level level) {
        return (e, s, x, y, z, vx, vy, vz) -> level.addParticle(ModParticles.fx(e, s), x, y, z, vx, vy, vz);
    }
}
