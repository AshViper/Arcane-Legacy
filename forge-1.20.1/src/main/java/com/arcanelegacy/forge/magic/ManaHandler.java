package com.arcanelegacy.forge.magic;

import com.arcanelegacy.mana.ManaRules;
import net.minecraft.nbt.CompoundTag;
import com.arcanelegacy.forge.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** プレイヤーの魔力。永続データに保存し、サーバー側で自然回復する。変わるたびにクライアントのゲージへ同期する。 */
public final class ManaHandler {
    private ManaHandler() {}

    public static int getMana(Player player) {
        CompoundTag tag = player.getPersistentData();
        return tag.contains(ManaRules.MANA_KEY) ? ManaRules.clamp(tag.getInt(ManaRules.MANA_KEY)) : ManaRules.MAX_MANA;
    }

    public static void setMana(Player player, int mana) {
        int value = ManaRules.clamp(mana);
        player.getPersistentData().putInt(ManaRules.MANA_KEY, value);
        if (player instanceof ServerPlayer sp) ModNetwork.sendMana(sp, value, ManaRules.MAX_MANA);
    }

    /** ログイン時にゲージ表示用の魔力を送る */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) ModNetwork.sendMana(sp, getMana(sp), ManaRules.MAX_MANA);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide) return;
        if (!ManaRules.shouldRegen(player.level().getGameTime())) return;
        int mana = getMana(player);
        if (mana >= ManaRules.MAX_MANA) return;
        mana = ManaRules.regen(mana);
        setMana(player, mana);
    }

    /** リスポーン・ディメンション移動で魔力を引き継ぐ */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        setMana(event.getEntity(), getMana(event.getOriginal()));
    }
}
