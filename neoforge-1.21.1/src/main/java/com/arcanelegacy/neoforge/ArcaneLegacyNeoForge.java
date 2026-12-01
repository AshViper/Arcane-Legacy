package com.arcanelegacy.neoforge;

import com.arcanelegacy.ArcaneLegacy;
import net.neoforged.fml.common.Mod;

@Mod(ArcaneLegacy.MOD_ID)
public final class ArcaneLegacyNeoForge {
    public ArcaneLegacyNeoForge() {
        ArcaneLegacy.init(new NeoForgePlatformHelper());
    }
}
