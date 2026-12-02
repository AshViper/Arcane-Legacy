package com.arcanelegacy.neoforge.magic;

import com.arcanelegacy.neoforge.network.ModNetwork;
import com.arcanelegacy.neoforge.registry.ModEffects;
import com.arcanelegacy.spell.AquaVeilRules;
import com.arcanelegacy.spell.ProminenceRules;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.SpellCooldowns;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;

/** スペルごとのクールダウン（サーバー側）。永続データに終了時刻を保存し、クライアントへ同期する。 */
public final class CooldownHandler {
    private CooldownHandler() {}

    private static CompoundTag tag(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(SpellCooldowns.TAG_KEY)) root.put(SpellCooldowns.TAG_KEY, new CompoundTag());
        return root.getCompound(SpellCooldowns.TAG_KEY);
    }

    public static boolean isReady(Player player, Spell spell) {
        return player.level().getGameTime() >= tag(player).getLong(spell.id());
    }

    public static void start(Player player, Spell spell) {
        int duration = AquaVeilRules.cooldownFor(spell,
                ProminenceRules.cooldownFor(spell, isProminenceActive(player)), isAquaVeilActive(player));
        if (duration <= 0) return;
        long end = player.level().getGameTime() + duration;
        tag(player).putLong(spell.id(), end);
        if (player instanceof ServerPlayer sp) ModNetwork.sendCooldown(sp, spell.id(), end, duration);
    }

    /** プロミネンス効果中か（終了時刻前で、火炎耐性が残っている） */
    public static boolean isProminenceActive(Player player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(ProminenceRules.AURA_UNTIL_KEY)
                && player.hasEffect(ModEffects.prominence());
    }

    /** アクアヴェール効果中か（終了時刻前で、効果が残っている） */
    public static boolean isAquaVeilActive(Player player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(AquaVeilRules.AURA_UNTIL_KEY)
                && player.hasEffect(ModEffects.aquaVeil());
    }

    /** ログイン時：クライアントの表示をリセットし、残っているクールダウンを送り直す */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ModNetwork.sendCooldown(player, "", 0, 0);
        CompoundTag tag = tag(player);
        long now = player.level().getGameTime();
        for (String id : tag.getAllKeys()) {
            long end = tag.getLong(id);
            if (end > now) ModNetwork.sendCooldown(player, id, end, (int) (end - now));
        }
    }

    /** 死亡・ディメンション移動でもクールダウンを引き継ぐ */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        event.getEntity().getPersistentData().put(SpellCooldowns.TAG_KEY, tag(event.getOriginal()).copy());
    }
}
