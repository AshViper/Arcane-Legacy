package com.arcanelegacy;

import com.arcanelegacy.platform.IPlatformHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** ローダー非依存の共通エントリポイント（MC 非依存・Java 17）。各ローダーの @Mod クラスから呼ばれる。 */
public final class ArcaneLegacy {
    public static final String MOD_ID = "arcanelegacy";
    public static final String MOD_NAME = "Arcane Legacy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private static IPlatformHelper platform;

    private ArcaneLegacy() {}

    public static void init(IPlatformHelper helper) {
        platform = helper;
        LOGGER.info("{} initializing on {} (dev={})", MOD_NAME,
                helper.getPlatformName(), helper.isDevelopmentEnvironment());
    }

    public static IPlatformHelper platform() {
        return platform;
    }
}
