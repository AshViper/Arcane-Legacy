package com.arcanelegacy.forge.magic;

import com.arcanelegacy.fx.Flair;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** common の {@link Flair} の時間差の演出をサーバー tick で進める。 */
public final class FlairTicker {
    private FlairTicker() {}

    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END) Flair.tick();
    }

    @SubscribeEvent
    public static void onStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        Flair.clear();
    }
}
