package com.arcanelegacy.spell;

import java.util.HashMap;
import java.util.Map;

/** クライアント側で「誰が詠唱中か」を持つ（腕のポーズと詠唱ゲージ用）。サーバーからの通知で更新する。 */
public final class ClientCasting {
    /** 放った後も腕を出したままにする tick */
    public static final int HOLD_TICKS = 6;

    private record Cast(long start, int castTicks) {}

    private static final Map<Integer, Cast> CASTS = new HashMap<>();
    /** 通知を受けた時点ではワールド時間を持たないので、次に参照した時点を開始とする */
    private static final Map<Integer, Integer> PENDING = new HashMap<>();

    private ClientCasting() {}

    /** castTicks が 0 以下なら中断 */
    public static void set(int entityId, int castTicks) {
        CASTS.remove(entityId);
        if (castTicks > 0) PENDING.put(entityId, castTicks);
        else PENDING.remove(entityId);
    }

    private static Cast get(int entityId, long gameTime) {
        Integer pending = PENDING.remove(entityId);
        if (pending != null) CASTS.put(entityId, new Cast(gameTime, pending));
        Cast cast = CASTS.get(entityId);
        if (cast != null && (gameTime < cast.start || gameTime >= cast.start + cast.castTicks + HOLD_TICKS)) {
            CASTS.remove(entityId);
            return null;
        }
        return cast;
    }

    /** 腕を前に出すべきか（詠唱中と放った直後） */
    public static boolean isPosing(int entityId, long gameTime) {
        return get(entityId, gameTime) != null;
    }

    /** 唱え終わるまでの残り tick。詠唱中でなければ 0 */
    public static float remainingTicks(int entityId, long gameTime, float partialTick) {
        Cast cast = get(entityId, gameTime);
        if (cast == null) return 0F;
        return Math.max(0F, cast.start + cast.castTicks - gameTime - partialTick);
    }

    /** 詠唱の進み 0..1。詠唱中でなければ -1 */
    public static float progress(int entityId, long gameTime, float partialTick) {
        Cast cast = get(entityId, gameTime);
        if (cast == null || gameTime >= cast.start + cast.castTicks) return -1F;
        return Math.min(1F, (gameTime - cast.start + partialTick) / cast.castTicks);
    }
}
