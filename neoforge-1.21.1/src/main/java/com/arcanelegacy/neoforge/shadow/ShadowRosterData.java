package com.arcanelegacy.neoforge.shadow;

import com.arcanelegacy.shadow.ShadowRules;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 各プレイヤーの影の軍団（ワールドに保存。死んでも消えない） */
public final class ShadowRosterData extends SavedData {

    private static final String NAME = "arcanelegacy_shadows";

    /** 軍団の 1 体。gear は手と防具の持ち物（ItemStack の NBT） */
    public static final class Entry {
        final int id;
        final String type;
        ShadowRules.Grade grade;
        final CompoundTag gear;
        /** 合成の段階（+0〜+10）と、次の段階までにたまった経験 */
        int level;
        int exp;
        /** 合成で受け継いだ能力（能力の id → 段階 1〜3） */
        final Map<String, Integer> traits = new java.util.LinkedHashMap<>();
        /** 合成で上がった基礎能力（素材の体力・攻撃力・防御から。格や段階の倍率の前に足す） */
        double bonusHealth;
        double bonusDamage;
        double bonusArmor;
        /** 倒されたあと、再び呼べるようになるゲーム時間 */
        long readyAt;

        Entry(int id, String type, ShadowRules.Grade grade, CompoundTag gear, long readyAt) {
            this.id = id;
            this.type = type;
            this.grade = grade;
            this.gear = gear;
            this.readyAt = readyAt;
        }

        public int id() {
            return id;
        }

        public String type() {
            return type;
        }

        public ShadowRules.Grade grade() {
            return grade;
        }

        public int level() {
            return level;
        }

        public int exp() {
            return exp;
        }

        public double bonusHealth() {
            return bonusHealth;
        }

        public double bonusDamage() {
            return bonusDamage;
        }

        public double bonusArmor() {
            return bonusArmor;
        }

        public Map<String, Integer> traits() {
            return java.util.Collections.unmodifiableMap(traits);
        }
    }

    private static final class Army {
        int nextId = 1;
        final List<Entry> entries = new ArrayList<>();
    }

    private final Map<UUID, Army> armies = new HashMap<>();

    public static ShadowRosterData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ShadowRosterData::new, ShadowRosterData::load, null), NAME);
    }

    public List<Entry> entries(UUID owner) {
        Army army = armies.get(owner);
        return army == null ? List.of() : List.copyOf(army.entries);
    }

    public Entry add(UUID owner, String type, ShadowRules.Grade grade, CompoundTag gear) {
        Army army = armies.computeIfAbsent(owner, k -> new Army());
        Entry e = new Entry(army.nextId++, type, grade, gear, 0);
        army.entries.add(e);
        setDirty();
        return e;
    }

    public Entry find(UUID owner, int id) {
        Army army = armies.get(owner);
        if (army != null) {
            for (Entry e : army.entries) {
                if (e.id == id) {
                    return e;
                }
            }
        }
        return null;
    }

    public boolean remove(UUID owner, int id) {
        Army army = armies.get(owner);
        if (army != null && army.entries.removeIf(e -> e.id == id)) {
            setDirty();
            return true;
        }
        return false;
    }

    /** 合成の結果を書き込む */
    public void setFusion(UUID owner, int id, ShadowRules.Grade grade, int level, int exp, Map<String, Integer> traits,
                          double bonusHealth, double bonusDamage, double bonusArmor) {
        Entry e = find(owner, id);
        if (e != null) {
            e.grade = grade;
            e.level = level;
            e.exp = exp;
            e.traits.clear();
            e.traits.putAll(traits);
            e.bonusHealth = bonusHealth;
            e.bonusDamage = bonusDamage;
            e.bonusArmor = bonusArmor;
            setDirty();
        }
    }

    public void markFallen(UUID owner, int id, long readyAt) {
        Entry e = find(owner, id);
        if (e != null) {
            e.readyAt = readyAt;
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        armies.forEach((owner, army) -> {
            CompoundTag a = new CompoundTag();
            a.putUUID("owner", owner);
            a.putInt("next", army.nextId);
            ListTag es = new ListTag();
            for (Entry e : army.entries) {
                CompoundTag t = new CompoundTag();
                t.putInt("id", e.id);
                t.putString("type", e.type);
                t.putString("grade", e.grade.id());
                t.put("gear", e.gear);
                t.putLong("ready", e.readyAt);
                t.putInt("level", e.level);
                t.putInt("exp", e.exp);
                CompoundTag tr = new CompoundTag();
                e.traits.forEach(tr::putInt);
                t.put("traits", tr);
                t.putDouble("bonusHealth", e.bonusHealth);
                t.putDouble("bonusDamage", e.bonusDamage);
                t.putDouble("bonusArmor", e.bonusArmor);
                es.add(t);
            }
            a.put("entries", es);
            list.add(a);
        });
        tag.put("armies", list);
        return tag;
    }

    private static ShadowRosterData load(CompoundTag tag, HolderLookup.Provider registries) {
        ShadowRosterData data = new ShadowRosterData();
        for (Tag raw : tag.getList("armies", Tag.TAG_COMPOUND)) {
            CompoundTag a = (CompoundTag) raw;
            Army army = new Army();
            army.nextId = Math.max(1, a.getInt("next"));
            for (Tag r : a.getList("entries", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) r;
                Entry e = new Entry(t.getInt("id"), t.getString("type"),
                        ShadowRules.Grade.parse(t.getString("grade")), t.getCompound("gear"), t.getLong("ready"));
                e.level = Math.max(0, Math.min(ShadowRules.MAX_LEVEL, t.getInt("level")));
                e.exp = Math.max(0, t.getInt("exp"));
                e.bonusHealth = Math.max(0, t.getDouble("bonusHealth"));
                e.bonusDamage = Math.max(0, t.getDouble("bonusDamage"));
                e.bonusArmor = Math.max(0, t.getDouble("bonusArmor"));
                CompoundTag tr = t.getCompound("traits");
                for (String k : tr.getAllKeys()) {
                    com.arcanelegacy.shadow.ShadowTraits.add(e.traits, k, tr.getInt(k));
                }
                army.entries.add(e);
            }
            data.armies.put(a.getUUID("owner"), army);
        }
        return data;
    }
}
