package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.neoforge.network.ModNetwork;
import com.arcanelegacy.input.SpellAction;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** 魔法キー（R: 発動 / G: 切替）。操作設定から変更できる。 */
public final class ModKeys {
    private static final String CATEGORY = "key.categories.arcanelegacy";
    public static final KeyMapping CAST = new KeyMapping("key.arcanelegacy.cast",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping NEXT_SPELL = new KeyMapping("key.arcanelegacy.next_spell",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORY);

    /** 発動キーを押し続けている（離したら詠唱をやめる） */
    private static boolean holding;

    private ModKeys() {}

    static void register(RegisterKeyMappingsEvent event) {
        event.register(CAST);
        event.register(NEXT_SPELL);
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            holding = false;
            return;
        }
        // 画面を開いた時も isDown が false になるので、そこで詠唱をやめる
        if (mc.screen == null) {
            while (CAST.consumeClick()) {
                PacketDistributor.sendToServer(new ModNetwork.SpellActionPayload(SpellAction.CAST));
                holding = true;
            }
        }
        if (holding && !CAST.isDown()) {
            PacketDistributor.sendToServer(new ModNetwork.SpellActionPayload(SpellAction.CAST_CANCEL));
            holding = false;
        }
        if (mc.screen != null) return;
        while (NEXT_SPELL.consumeClick()) PacketDistributor.sendToServer(new ModNetwork.SpellActionPayload(SpellAction.NEXT_SPELL));
    }
}
