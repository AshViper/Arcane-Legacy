package com.arcanelegacy.forge.magic;

import com.arcanelegacy.forge.registry.ModEffects;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.spell.AquaVeilRules;
import com.arcanelegacy.spell.ProminenceRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * プロミネンス中、体のまわりに炎をまとわせる（サーバーからパーティクルを送るので周りのプレイヤーにも見える）。
 * 牛乳などで効果を消された場合は、その時点で演出も止める。プロミネンス中は炎ダメージを受けない（火炎耐性）。
 */
public final class AuraHandler {
    private AuraHandler() {}

    /** プロミネンス中は炎・溶岩などの火属性ダメージを無効にする */
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && event.getEntity().hasEffect(ModEffects.prominence())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player.level() instanceof ServerLevel level)) return;
        tickAquaVeil(level, event.player);
        Player player = event.player;
        long until = player.getPersistentData().getLong(ProminenceRules.AURA_UNTIL_KEY);
        if (until == 0) return;
        long now = level.getGameTime();
        if (now >= until || !player.hasEffect(ModEffects.prominence())) {
            player.getPersistentData().remove(ProminenceRules.AURA_UNTIL_KEY);
            SpellFx.prominenceEnd(Fx.server(level), player.getX(), player.getY(), player.getZ(), player.getBbHeight());
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.4F);
            return;
        }
        if (player.isInvisible()) return;

        SpellFx.prominenceAura(Fx.server(level), now, player.getX(), player.getY(), player.getZ(),
                player.getBbHeight(), player.getBbWidth() * 0.75);
        if (now % 30 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.4F, 1.0F);
        }
    }

    /** アクアヴェール中：水中呼吸・再生・消火と、体のまわりを降りる水滴の演出 */
    private static void tickAquaVeil(ServerLevel level, Player player) {
        long until = player.getPersistentData().getLong(AquaVeilRules.AURA_UNTIL_KEY);
        if (until == 0) return;
        long now = level.getGameTime();
        if (now >= until || !player.hasEffect(ModEffects.aquaVeil())) {
            player.getPersistentData().remove(AquaVeilRules.AURA_UNTIL_KEY);
            SpellFx.aquaVeilEnd(Fx.server(level), player.getX(), player.getY(), player.getZ(), player.getBbHeight());
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.6F, 1.0F);
            return;
        }
        player.setAirSupply(player.getMaxAirSupply());
        if (player.isOnFire()) player.clearFire();
        if (now % AquaVeilRules.REGEN_INTERVAL == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(AquaVeilRules.REGEN_AMOUNT);
        }
        if (player.isInvisible()) return;

        SpellFx.aquaVeilAura(Fx.server(level), now, player.getX(), player.getY(), player.getZ(),
                player.getBbHeight(), player.getBbWidth() * 0.75);
        if (now % 40 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 0.4F, 1.0F);
        }
    }
}
