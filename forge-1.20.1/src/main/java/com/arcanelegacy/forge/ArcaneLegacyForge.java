package com.arcanelegacy.forge;

import com.arcanelegacy.ArcaneLegacy;
import net.minecraftforge.fml.common.Mod;

@Mod(ArcaneLegacy.MOD_ID)
public final class ArcaneLegacyForge {
    public ArcaneLegacyForge() {
        ArcaneLegacy.init(new ForgePlatformHelper());
    }
}
