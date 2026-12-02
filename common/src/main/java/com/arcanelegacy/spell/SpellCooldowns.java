package com.arcanelegacy.spell;

import java.util.HashMap;
import java.util.Map;

/**
 * スペルごとのクールダウン（MC 非依存）。
 * サーバーではプレイヤー永続データの TAG_KEY に「スペル ID → 終了時刻（ゲーム時間）」を保存する。
 * クライアントはサーバーから送られた終了時刻と長さを CLIENT に持ち、HUD の表示だけに使う。
 */
public final class SpellCooldowns {
    /** プレイヤー永続データ内のキー（中身は スペル ID → 終了時刻 の CompoundTag） */
    public static final String TAG_KEY = "arcanelegacy.cooldowns";

    /** クライアント側の表示用の状態 */
    public static final SpellCooldowns CLIENT = new SpellCooldowns();

    private record Entry(long endTime, int duration) {}

    private final Map<String, Entry> entries = new HashMap<>();

    public void set(String spellId, long endTime, int duration) {
        if (duration <= 0) entries.remove(spellId);
        else entries.put(spellId, new Entry(endTime, duration));
    }

    public void clear() {
        entries.clear();
    }

    /** 残りの割合 1..0（クールダウン中でなければ 0） */
    public float percent(String spellId, long gameTime, float partialTick) {
        Entry e = entries.get(spellId);
        if (e == null) return 0F;
        float remaining = e.endTime() - gameTime - partialTick;
        if (remaining <= 0) return 0F;
        return Math.min(1F, remaining / e.duration());
    }
}
