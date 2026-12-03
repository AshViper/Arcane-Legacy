package com.arcanelegacy.neoforge.magic;

import com.arcanelegacy.fx.Flair;
import net.neoforged.bus.api.SubscribeEvent;

/** common の {@link Flair} の時間差の演出をサーバー tick で進める。 */
public final class FlairTicker {
    private FlairTicker() {}

    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        Flair.tick();
    }

    @SubscribeEvent
    public static void onStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        Flair.clear();
    }
}
