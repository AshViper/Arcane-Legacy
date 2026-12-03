package com.arcanelegacy.neoforge.shadow;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.shadow.ShadowFusionPlan;
import com.arcanelegacy.shadow.ShadowRules;
import com.arcanelegacy.shadow.ShadowTraits;
import com.arcanelegacy.neoforge.network.ShadowNet;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 影の合成（サーバー側）: 合成の画面を開かせ、画面から届いた「ベースと素材」で合成する。
 * 計算は common の {@link ShadowFusionPlan}（画面の見込みと同じ）。素材は軍団から消える。
 */
public final class ShadowFusion {

    /** 魔物の種類ごとの、素材としての中身（能力と元の能力値） */
    record Profile(ShadowTraits.Trait trait, double health, double damage, double armor) {
    }

    private static final Map<String, Profile> PROFILES = new ConcurrentHashMap<>();

    private ShadowFusion() {
    }

    // ------------------------------------------------------------------ コマンド /alshadows fuse [ベース]

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("fuse")
                .executes(c -> open(c.getSource().getPlayerOrException(), 0))
                .then(Commands.argument("base", IntegerArgumentType.integer(1))
                        .executes(c -> open(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "base"))));
    }

    /** 合成の画面を開かせる（base が 0 ならベースは未選択） */
    public static int open(ServerPlayer player, int base) {
        List<ShadowFusionPlan.Shadow> shadows = snapshot(player);
        if (shadows.size() < 2) {
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.fuse.too_few").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        ShadowNet.sendRoster(player, shadows, base, true);
        return 1;
    }

    /** 画面に送る軍団の中身 */
    static List<ShadowFusionPlan.Shadow> snapshot(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Map<Integer, UUID> active = ShadowArmy.ACTIVE.getOrDefault(player.getUUID(), Map.of());
        List<ShadowFusionPlan.Shadow> out = new ArrayList<>();
        for (ShadowRosterData.Entry e : ShadowRosterData.get(player.getServer()).entries(player.getUUID())) {
            out.add(shadow(level, e, active.containsKey(e.id())));
        }
        return out;
    }

    private static ShadowFusionPlan.Shadow shadow(ServerLevel level, ShadowRosterData.Entry e, boolean active) {
        Profile p = profile(level, e.type());
        return new ShadowFusionPlan.Shadow(e.id(), e.type(), e.grade(), e.level(), e.exp(), e.traits(),
                e.bonusHealth(), e.bonusDamage(), e.bonusArmor(), p.trait().id(), p.health(), p.damage(), p.armor(), active);
    }

    // ------------------------------------------------------------------ 表示の小物（/alshadows list でも使う）

    static Component shadowName(ShadowRosterData.Entry e) {
        return EntityType.byString(e.type()).map(EntityType::getDescription).orElse(Component.literal(e.type()));
    }

    /** 「 +3 (5/13)」、+10 は「 +10 (MAX)」 */
    static MutableComponent levelText(ShadowRosterData.Entry e) {
        boolean max = e.level() >= ShadowRules.MAX_LEVEL;
        String text = " +" + e.level() + (max ? " (MAX)" : " (" + e.exp() + "/" + ShadowRules.expToNext(e.level()) + ")");
        return Component.literal(text).withStyle(max ? ChatFormatting.GOLD : ChatFormatting.AQUA);
    }

    /** 「 [弓1 毒2]」（能力が無ければ空） */
    static MutableComponent traitsText(Map<String, Integer> traits) {
        MutableComponent c = Component.empty();
        if (traits.isEmpty()) {
            return c;
        }
        c.append(Component.literal(" [").withStyle(ChatFormatting.DARK_GRAY));
        boolean first = true;
        for (Map.Entry<String, Integer> t : traits.entrySet()) {
            ShadowTraits.Trait trait = ShadowTraits.Trait.parse(t.getKey());
            if (trait == null) {
                continue;
            }
            if (!first) {
                c.append(Component.literal(" "));
            }
            first = false;
            c.append(Component.translatable(trait.translationKey()).append(String.valueOf(t.getValue())).withStyle(ChatFormatting.YELLOW));
        }
        return c.append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ------------------------------------------------------------------ 計算

    /** 素材としての中身。バニラは決まった能力、他の MOD の魔物は遠くから撃つか・火に強いか・強さから */
    static Profile profile(ServerLevel level, String type) {
        return PROFILES.computeIfAbsent(type, k -> {
            var t = EntityType.byString(k);
            Entity e = t.isEmpty() ? null : t.get().create(level);
            if (!(e instanceof Mob mob)) {
                return new Profile(ShadowTraits.Trait.FURY, 0, 0, 0);
            }
            var hpAttr = mob.getAttribute(Attributes.MAX_HEALTH);
            var dmgAttr = mob.getAttribute(Attributes.ATTACK_DAMAGE);
            var armorAttr = mob.getAttribute(Attributes.ARMOR);
            var speedAttr = mob.getAttribute(Attributes.MOVEMENT_SPEED);
            double hp = hpAttr == null ? 0 : hpAttr.getBaseValue();
            double dmg = dmgAttr == null ? 0 : dmgAttr.getBaseValue();
            double armor = armorAttr == null ? 0 : armorAttr.getBaseValue();
            double speed = speedAttr == null ? 0 : speedAttr.getBaseValue();
            ShadowTraits.Trait trait = ShadowTraits.forType(k);
            if (trait == null) {
                trait = ShadowTraits.infer(mob instanceof RangedAttackMob, t.get().fireImmune(), hp, dmg, speed);
            }
            e.discard();
            return new Profile(trait, hp, dmg, armor);
        });
    }

    /** 画面から: base に materials を合成する（サーバーで確かめ直す）。終わったら画面の中身を送り直す */
    public static void fuse(ServerPlayer player, int base, List<Integer> materials) {
        MinecraftServer server = player.getServer();
        ShadowRosterData data = ShadowRosterData.get(server);
        UUID owner = player.getUUID();
        ShadowRosterData.Entry b = data.find(owner, base);
        if (b == null) {
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.no_such", base).withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        Map<Integer, UUID> activeNow = ShadowArmy.ACTIVE.getOrDefault(owner, Map.of());
        List<ShadowRosterData.Entry> mats = new ArrayList<>();
        List<ShadowFusionPlan.Shadow> plan = new ArrayList<>();
        for (int id : new LinkedHashSet<>(materials)) {
            ShadowRosterData.Entry m = id == base ? null : data.find(owner, id);
            if (m != null) {
                mats.add(m);
                plan.add(shadow(level, m, activeNow.containsKey(id)));
            }
        }
        if (mats.isEmpty()) {
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.fuse.nothing").withStyle(ChatFormatting.RED), true);
            return;
        }
        ShadowFusionPlan.Outcome o = ShadowFusionPlan.simulate(shadow(level, b, false), plan);
        for (ShadowRosterData.Entry m : mats) {
            dismiss(server, owner, m.id());
            data.remove(owner, m.id());
        }
        data.setFusion(owner, base, o.grade(), o.level(), o.exp(), o.traits(), o.health(), o.damage(), o.armor());

        // 呼び出し中のベースは、その場で強さと能力を付け直す（体力の割合は保つ）
        Map<Integer, UUID> active = ShadowArmy.ACTIVE.get(owner);
        Entity body = active == null || !active.containsKey(base) ? null : ShadowArmy.find(server, active.get(base));
        if (body instanceof Mob mob && mob.isAlive() && mob.level() instanceof ServerLevel l) {
            float ratio = mob.getHealth() / Math.max(1f, mob.getMaxHealth());
            ShadowArmy.applyPower(mob, player, b);
            mob.setHealth(Math.max(1f, mob.getMaxHealth() * ratio));
            effects(l, mob.position(), mob.getBbWidth(), o.promoted() > 0);
        } else {
            effects(level, player.position(), 0.6f, o.promoted() > 0);
        }
        player.displayClientMessage(Component.translatable(o.promoted() > 0 ? "arcanelegacy.shadow.fused_promoted" : "arcanelegacy.shadow.fused",
                "#" + base, shadowName(b), mats.size(), o.gained(), Component.translatable(o.grade().translationKey()))
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        ArcaneLegacy.LOGGER.debug("{} fused {} shadows into #{} -> {} +{} {}", player.getGameProfile().getName(), mats.size(),
                base, o.grade().id(), o.level(), o.traits());
        ShadowNet.sendRoster(player, snapshot(player), base, false);
    }

    /** 呼び出し中の素材を消して、呼び出しの記録から外す */
    private static void dismiss(MinecraftServer server, UUID owner, int id) {
        Map<Integer, UUID> active = ShadowArmy.ACTIVE.get(owner);
        if (active == null || !active.containsKey(id)) {
            return;
        }
        UUID uuid = active.get(id);
        Entity e = ShadowArmy.find(server, uuid);
        ShadowArmy.forget(owner, id, uuid);
        if (e != null) {
            if (e.level() instanceof ServerLevel level) {
                level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), e.getX(), e.getY() + 0.6, e.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
                level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_WISP.get(), e.getX(), e.getY() + 0.6, e.getZ(), 10, 0.3, 0.5, 0.3, 0.06);
            }
            ShadowArmy.leaveTeam(server, e);
            e.discard();
        }
    }

    private static void effects(ServerLevel level, Vec3 pos, float width, boolean promoted) {
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_CIRCLE.get(), pos.x, pos.y + 0.06, pos.z, 0, 1.2 + width, 40, 0, 1);
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_RUNE.get(), pos.x, pos.y + 1.0, pos.z, 4, width * 0.4, 0.5, width * 0.4, 0);
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SPARK.get(), pos.x, pos.y + 1.0, pos.z, 24, width * 0.5, 0.6, width * 0.5, 0.08);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 0.6f);
        if (promoted) {
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_BURST.get(), pos.x, pos.y + 1.0, pos.z, 2, 0.2, 0.3, 0.2, 0);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_EYE.get(), pos.x, pos.y + 2.4 + width * 0.5, pos.z, 0, 1.4 + width * 0.4, 30, 0, 1);
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6f, 0.6f);
        }
    }
}
