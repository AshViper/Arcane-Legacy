package com.arcanelegacy.platform;

/** ローダー固有処理の抽象。実装は各ローダー側にあり、@Mod クラスが ArcaneLegacy.init に渡す。 */
public interface IPlatformHelper {
    String getPlatformName();
    boolean isModLoaded(String modId);
    boolean isDevelopmentEnvironment();
}
