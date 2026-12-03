package com.arcanelegacy.neoforge.shadow;

import com.arcanelegacy.neoforge.item.SpellBookItem;
import com.arcanelegacy.neoforge.magic.BookLocator;
import com.arcanelegacy.spell.ShadowSpellRules;
import com.arcanelegacy.spell.Spells;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.shadow.ShadowConfig;
import com.arcanelegacy.shadow.ShadowRules;
import com.arcanelegacy.shadow.ShadowTraits;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

/**
 * 影の軍団（サーバー側の全部）。
 *
 * <ul>
 *   <li>影の抽出の呪文を魔導書に入れた人（またはその人の影）が魔物を倒すと、その場に「影の残り火」が残る</li>
 *   <li>呪文「影の抽出」で近くの残り火から抽出を試みる。成功で軍団に加わる</li>
 *   <li>呪文「影の召喚」「影の回収」「影の強化」で軍団を扱う。しゃがんで「影の抽出」で合成の画面</li>
 *   <li>影は元の魔物そのもの（同じ種類のエンティティ）を呼び出し、狙う相手を差し替える。見た目はクライアントで
 *       影の色に染める（チーム {@link #TEAM} に入れてあるので、通信を足さずに見分けられる）</li>
 *   <li>影はワールドに保存しない。持ち主が抜けた・ディメンションを移った・死んだら戻す。読み込みで残っていた影は消す</li>
 * </ul>
 */
public final class ShadowArmy {

    /** 影のエンティティの永続データ: 持ち主 */
    public static final String TAG_OWNER = "arcanelegacy:shadow_owner";
    /** 影のエンティティの永続データ: 軍団の中の番号 */
    public static final String TAG_ID = "arcanelegacy:shadow_id";
    /** クライアントで影を見分けるためのチーム */
    public static final String TEAM = "al_shadows";

    private static final ResourceLocation HEALTH_MOD = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_health");
    private static final ResourceLocation DAMAGE_MOD = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_damage");
    private static final ResourceLocation ARMOR_MOD = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_armor");
    private static final ResourceLocation TOUGHNESS_MOD = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_toughness");
    private static final ResourceLocation SPEED_MOD = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_speed");
    private static final ResourceLocation HEALTH_BONUS = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_health_bonus");
    private static final ResourceLocation DAMAGE_BONUS = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_damage_bonus");
    private static final ResourceLocation ARMOR_BONUS = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_armor_bonus");

    private static final double EXTRACT_RANGE = 8.0;
    private static final double FOLLOW_START = 7.0;
    private static final double TELEPORT_DISTANCE = 28.0;
    private static final double LEASH = 36.0;
    private static final double AUTO_TARGET_RANGE = 14.0;
    /** ボスの印（NeoForge: c:bosses） */
    private static final net.minecraft.tags.TagKey<EntityType<?>> BOSS_TAG = net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES;

    /** 倒された魔物の影の残り火 */
    private static final class Remnant {
        final ResourceKey<Level> dimension;
        final Vec3 pos;
        final UUID owner;
        final String type;
        final Component name;
        final double maxHealth;
        final boolean boss;
        /** 元の魔物の幅（大きいボスは少し離れていても抽出できる） */
        final double width;
        final CompoundTag gear;
        final long expiresAt;
        int attemptsLeft;

        Remnant(ResourceKey<Level> dimension, Vec3 pos, UUID owner, String type, Component name, double maxHealth,
                boolean boss, double width, CompoundTag gear, long expiresAt, int attempts) {
            this.dimension = dimension;
            this.pos = pos;
            this.owner = owner;
            this.type = type;
            this.name = name;
            this.maxHealth = maxHealth;
            this.boss = boss;
            this.width = width;
            this.gear = gear;
            this.expiresAt = expiresAt;
            this.attemptsLeft = attempts;
        }
    }

    private static final List<Remnant> REMNANTS = new ArrayList<>();
    /** 呼び出し中の影: 持ち主 → (番号 → エンティティの UUID) */
    static final Map<UUID, Map<Integer, UUID>> ACTIVE = new HashMap<>();
    /** 呼び出し中の影のエンティティの UUID → 持ち主 */
    private static final Map<UUID, UUID> ACTIVE_OWNER = new HashMap<>();
    /** 影のボスが呼んだ手下（軍団には入らない一時的な影）: 持ち主 → エンティティの UUID */
    private static final Map<UUID, Set<UUID>> TEMP = new HashMap<>();
    /** 一時的な影の番号 */
    private static final int TEMP_ID = -1;
    /** 影が最後に相手を傷つけたゲーム時間（補いの一撃の判断） */
    private static final Map<UUID, Long> LAST_HIT = new HashMap<>();
    /** これだけの間（tick）目の前の相手に当たっていなければ、影が自分で一撃を入れる */
    private static final int ASSIST_AFTER = 30;
    /** 手下として引き取る距離（影からのブロック数） */
    private static final double MINION_RANGE = 6.0;

    /** クラスごとの、ボスバー（ServerBossEvent）を持つフィールド */
    private static final Map<Class<?>, List<Field>> BAR_FIELDS = new ConcurrentHashMap<>();

    private ShadowArmy() {
    }

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOW, ShadowArmy::onLivingDeath);
        bus.addListener(EventPriority.HIGH, ShadowArmy::onLivingAttack);
        bus.addListener(ShadowArmy::onDrops);
        bus.addListener(ShadowArmy::onExperience);
        bus.addListener(ShadowArmy::onChangeTarget);
        bus.addListener(ShadowArmy::onJoin);
        bus.addListener(ShadowArmy::onGriefing);
        bus.addListener(ShadowArmy::onServerTick);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> recallAll(e.getEntity(), false));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> recallAll(e.getEntity(), false));
        bus.addListener((ServerStoppingEvent e) -> clear(e.getServer()));
        bus.addListener((RegisterCommandsEvent e) -> registerCommands(e.getDispatcher()));
    }

    // ------------------------------------------------------------------ 見分ける

    public static boolean isShadow(Entity e) {
        return e != null && e.getPersistentData().hasUUID(TAG_OWNER);
    }

    /** プレイヤーなら本人、影なら持ち主。それ以外は null */
    private static UUID side(Entity e) {
        if (e instanceof Player p) {
            return p.getUUID();
        }
        return isShadow(e) ? e.getPersistentData().getUUID(TAG_OWNER) : null;
    }

    /**
     * 味方どうしか: プレイヤーの側（プレイヤーと、誰かの影）どうしは、持ち主が違っても味方。
     * 影はほかのプレイヤーやその影を狙わず、当てもしない（プレイヤー同士のやり合いは影の攻撃のきっかけにならない）
     */
    static boolean friendly(Entity a, Entity b) {
        return side(a) != null && side(b) != null;
    }

    /** 残っている影の残り火の数（確認用） */
    public static int remnantCount() {
        return REMNANTS.size();
    }

    /** 呼び出し中の影の数（確認用） */
    public static int activeCount() {
        return ACTIVE_OWNER.size();
    }

    /** 呪文「影の抽出」: 近くの残り火から抽出する。残り火が無ければ false（マナを使わせない） */
    public static boolean castExtract(ServerPlayer player, double bonusChance) {
        Remnant remnant = nearestRemnant(player);
        if (remnant == null) {
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.no_remnant")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        extract(player, remnant, bonusChance);
        return true;
    }

    public static boolean hasRemnantNear(ServerPlayer player) {
        return nearestRemnant(player) != null;
    }

    /** 呼び出している影がいるか */
    public static boolean hasActive(Player player) {
        Map<Integer, UUID> active = ACTIVE.get(player.getUUID());
        return active != null && !active.isEmpty();
    }

    /** 呼べる影（倒れて再生中でなく、まだ呼んでいない）がいるか */
    public static boolean hasReady(ServerPlayer player) {
        long now = player.getServer().overworld().getGameTime();
        Map<Integer, UUID> active = ACTIVE.getOrDefault(player.getUUID(), Map.of());
        for (ShadowRosterData.Entry e : ShadowRosterData.get(player.getServer()).entries(player.getUUID())) {
            if (!active.containsKey(e.id()) && e.readyAt <= now) {
                return true;
            }
        }
        return false;
    }

    /** 呪文「影の召喚」: 呼んでいない影を全部呼び出す。足もとに大きな魔法陣 */
    public static void castSummon(ServerPlayer player) {
        player.serverLevel().sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_CIRCLE.get(), player.getX(), player.getY() + 0.06, player.getZ(),
                0, 3.0, 50, 0, 1);
        summonAll(player);
    }

    /** 呪文「影の回収」: 呼び出している影を全部戻す */
    public static void castRecall(ServerPlayer player) {
        recallAll(player, true);
    }

    /**
     * 呪文「影の強化」: 呼び出している影（ボスの手下の一時的な影も）を癒し、力・速さ（段が高ければ守り）を与える。
     *
     * @return 強化した影の数
     */
    public static int castEmpower(ServerPlayer player, int seconds, int amplifier, float healFraction) {
        List<UUID> ids = new ArrayList<>(ACTIVE.getOrDefault(player.getUUID(), Map.of()).values());
        ids.addAll(TEMP.getOrDefault(player.getUUID(), Set.of()));
        ServerLevel level = player.serverLevel();
        int n = 0;
        int ticks = Math.max(20, seconds * 20);
        for (UUID id : ids) {
            if (!(level.getEntity(id) instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            mob.heal(mob.getMaxHealth() * healFraction);
            mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, ticks, amplifier));
            mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, ticks, 0));
            if (amplifier >= 1) {
                mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, ticks, amplifier - 1));
            }
            double y = mob.getY() + mob.getBbHeight() * 0.5;
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_BURST.get(), mob.getX(), y, mob.getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_RUNE.get(), mob.getX(), y, mob.getZ(), 3, mob.getBbWidth() * 0.4, 0.4,
                    mob.getBbWidth() * 0.4, 0);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SPARK.get(), mob.getX(), y, mob.getZ(), 16, mob.getBbWidth() * 0.5,
                    mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.5, 0.06);
            n++;
        }
        if (n > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_PREPARE_ATTACK,
                    SoundSource.PLAYERS, 1.0f, 0.7f);
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.empowered", n, seconds)
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return n;
    }

    /** 影の抽出の呪文を魔導書に入れている人だけ、倒した魔物が残り火を残す */
    private static boolean knowsExtraction(Player player) {
        return SpellBookItem.getSpells(BookLocator.find(player)).contains(Spells.SHADOW_EXTRACTION);
    }

    /** 影の強さの倍率: 最後に唱えた「影の召喚」のランクの強さ */
    public static double spellPower(Player player) {
        float power = player.getPersistentData().getFloat(ShadowSpellRules.POWER_KEY);
        return power > 0 ? power : 1.0;
    }

    /** 術者の味方（影・ペット） */
    public static boolean isAlly(Player player, Entity e) {
        return e != player && isShadow(e)
                || e instanceof net.minecraft.world.entity.OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID());
    }

    /** 軍団の様子を出して合成の画面を開く */
    public static void openFusion(ServerPlayer player) {
        showStatus(player);
        ShadowFusion.open(player, 0);
    }

    // ------------------------------------------------------------------ 倒したとき

    private static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || event.isCanceled()) {
            return;
        }
        if (isShadow(victim)) {
            fallen(level.getServer(), victim);
            return;
        }
        if (victim instanceof Player player) {
            recallAll(player, false);
            return;
        }
        if (!ShadowConfig.get().enabled() || !(victim instanceof Mob mob) || !extractable(mob)) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        UUID owner = side(killer);
        if (owner == null) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player == null || !knowsExtraction(player)) {
            return;
        }
        boolean boss = isBossLike(mob);
        if (boss && !ShadowConfig.get().extractBosses()) {
            return;
        }
        String type = EntityType.getKey(mob.getType()).toString();
        long now = level.getGameTime();
        REMNANTS.add(new Remnant(level.dimension(), mob.position(), owner, type, mob.getType().getDescription(),
                mob.getMaxHealth(), boss, mob.getBbWidth(), saveGear(mob), now + ShadowRules.remnantTicks(), ShadowConfig.get().attempts()));
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_WISP.get(), mob.getX(), mob.getY() + 0.5, mob.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), mob.getX(), mob.getY() + 0.3, mob.getZ(), 6, 0.3, 0.2, 0.3, 0.01);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.2f, 0.6f);
    }

    /** 影にできる魔物か（他の MOD の mob・専用ボスも。エンダードラゴンは体が分かれていて動きが場所に縛られるので除く） */
    private static boolean extractable(Mob mob) {
        if (mob instanceof EnderDragon || mob instanceof AbstractVillager) {
            return false;
        }
        if (mob instanceof TamableAnimal tame && tame.isTame()) {
            return false;
        }
        return mob.getType().canSummon() && !mob.isBaby();
    }

    /**
     * ボスか: ダンジョンのボス・専用ボス・ウィザー・ボスの印（タグ）のある mob・自前のボスバーを持つ mob（他の MOD のボス）
     */
    public static boolean isBossLike(Mob mob) {
        return mob instanceof WitherBoss || mob.getType().is(BOSS_TAG) || !barFields(mob.getClass()).isEmpty();
    }

    private static List<Field> barFields(Class<?> type) {
        return BAR_FIELDS.computeIfAbsent(type, c -> {
            List<Field> out = new ArrayList<>();
            for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
                for (Field f : k.getDeclaredFields()) {
                    if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())
                            && net.minecraft.world.BossEvent.class.isAssignableFrom(f.getType())) {
                        try {
                            f.setAccessible(true);
                            out.add(f);
                        } catch (RuntimeException e) {
                            ArcaneLegacy.LOGGER.debug("Cannot access boss bar field {}.{}", k.getName(), f.getName());
                        }
                    }
                }
            }
            return List.copyOf(out);
        });
    }

    /** 影になったボスの自前のボスバーを隠す（味方のボスバーが画面に出続けないように） */
    private static void hideBossBars(Mob mob) {
        for (Field f : barFields(mob.getClass())) {
            try {
                if (f.get(mob) instanceof ServerBossEvent bar && bar.isVisible()) {
                    bar.setVisible(false);
                    bar.removeAllPlayers();
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // 読めないものは放っておく
            }
        }
    }

    /** 眠った姿で生まれるボス（Cataclysm のネザライト・モンストロシティなど）を起こす: 見つかった切り替えだけ呼ぶ */
    private static final String[][] WAKE_SWITCHES = {
            {"setIsAwaken", "true"}, {"setAwaken", "true"}, {"setAwake", "true"},
            {"setIsSleep", "false"}, {"setSleep", "false"}, {"setSleeping", "false"}};

    private static void wake(Mob mob) {
        for (String[] sw : WAKE_SWITCHES) {
            try {
                java.lang.reflect.Method m = mob.getClass().getMethod(sw[0], boolean.class);
                m.invoke(mob, Boolean.parseBoolean(sw[1]));
            } catch (NoSuchMethodException e) {
                // その切り替えは無い
            } catch (ReflectiveOperationException | RuntimeException e) {
                ArcaneLegacy.LOGGER.debug("Could not call {} on {}: {}", sw[0], mob.getType(), e.toString());
            }
        }
    }

    /** 確認用: 自前のボスバーの状態（「表示中/見ている人数」をフィールドごとに） */
    public static String bossBarState(Mob mob) {
        StringBuilder sb = new StringBuilder();
        for (Field f : barFields(mob.getClass())) {
            try {
                if (f.get(mob) instanceof ServerBossEvent bar) {
                    sb.append(f.getName()).append('=').append(bar.isVisible() ? "visible" : "hidden")
                            .append('/').append(bar.getPlayers().size()).append(' ');
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                sb.append(f.getName()).append("=? ");
            }
        }
        return sb.toString().trim();
    }

    /** 影が当ててよい相手か（ボスの範囲攻撃など、狙っている相手以外にも当たる技で使う） */
    public static boolean isShadowFoe(Mob shadow, LivingEntity e) {
        if (e == null || e == shadow || !e.isAlive() || friendly(shadow, e)) {
            return false;
        }
        if (e == shadow.getTarget()) {
            return true;
        }
        Player owner = shadow.level().getPlayerByUUID(shadow.getPersistentData().getUUID(TAG_OWNER));
        return !isShadow(e) && hostile(e, owner);
    }

    /**
     * 敵か。バニラの敵（Enemy）に加えて、MOD の敵対 mob（分類が MONSTER）や、持ち主・影を狙っている mob も敵。
     * 寄生体などは PathfinderMob で Enemy を名乗らないので、これが無いと影が見向きもしない
     */
    private static boolean hostile(LivingEntity e, Player owner) {
        if (e instanceof Enemy || e.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER) {
            return true;
        }
        return owner != null && e instanceof Mob m && m.getTarget() != null && friendly(owner, m.getTarget());
    }


    /**
     * 影のボスが呼んだ手下を、同じ持ち主の一時的な影にする（ワールドに足す前に呼ぶ）。軍団には入らず、
     * 倒されたら消え、ボスが倒れた・戻したときも消える
     */
    public static void adoptMinion(Mob minion, Entity summoner) {
        if (!isShadow(summoner) || !(summoner.level() instanceof ServerLevel level)) {
            return;
        }
        UUID owner = summoner.getPersistentData().getUUID(TAG_OWNER);
        CompoundTag data = minion.getPersistentData();
        data.putUUID(TAG_OWNER, owner);
        data.putInt(TAG_ID, TEMP_ID);
        minion.setPersistenceRequired();
        minion.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            minion.setDropChance(slot, 0f);
        }
        minion.setCustomName(Component.translatable("arcanelegacy.shadow.entity_name", minion.getType().getDescription())
                .withStyle(ChatFormatting.DARK_PURPLE));
        minion.setCustomNameVisible(false);
        rewireAi(minion, owner);
        ACTIVE_OWNER.put(minion.getUUID(), owner);
        TEMP.computeIfAbsent(owner, k -> new java.util.HashSet<>()).add(minion.getUUID());
        joinTeam(level.getServer(), minion);
    }

    private static boolean isTemp(Entity e) {
        return e.getPersistentData().getInt(TAG_ID) == TEMP_ID;
    }

    private static void dropTemp(UUID owner, UUID id) {
        ACTIVE_OWNER.remove(id);
        LAST_HIT.remove(id);
        Set<UUID> set = TEMP.get(owner);
        if (set != null) {
            set.remove(id);
            if (set.isEmpty()) {
                TEMP.remove(owner);
            }
        }
    }

    /** 持ち主の一時的な影を全部消す */
    private static void discardTemps(MinecraftServer server, UUID owner) {
        Set<UUID> set = TEMP.remove(owner);
        if (set == null) {
            return;
        }
        for (UUID id : set) {
            ACTIVE_OWNER.remove(id);
            Entity e = find(server, id);
            if (e != null) {
                leaveTeam(server, e);
                e.discard();
            }
        }
    }

    private static CompoundTag saveGear(Mob mob) {
        CompoundTag gear = new CompoundTag();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = mob.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                gear.put(slot.getName(), stack.copy().save(mob.registryAccess()));
            }
        }
        return gear;
    }

    private static void fallen(MinecraftServer server, Entity shadow) {
        UUID owner = shadow.getPersistentData().getUUID(TAG_OWNER);
        int id = shadow.getPersistentData().getInt(TAG_ID);
        if (id == TEMP_ID) {
            dropTemp(owner, shadow.getUUID());
            leaveTeam(server, shadow);
            return;
        }
        forget(owner, id, shadow.getUUID());
        leaveTeam(server, shadow);
        long readyAt = server.overworld().getGameTime() + ShadowRules.reformTicks();
        ShadowRosterData.get(server).markFallen(owner, id, readyAt);
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) {
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.fallen",
                    shadow.getDisplayName(), ShadowConfig.get().reformSeconds()).withStyle(ChatFormatting.DARK_PURPLE), true);
        }
        if (shadow.level() instanceof ServerLevel level) {
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), shadow.getX(), shadow.getY() + 0.6, shadow.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_WISP.get(), shadow.getX(), shadow.getY() + 0.6, shadow.getZ(), 12, 0.3, 0.5, 0.3, 0.03);
        }
    }

    private static void onDrops(LivingDropsEvent event) {
        if (isShadow(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static void onExperience(LivingExperienceDropEvent event) {
        if (isShadow(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ 味方どうしを守る

    private static void onLivingAttack(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (isShadow(victim) && source.getEntity() == null
                && (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN))) {
            // 影は日の光で燃えず、落ちても壁に埋まっても傷つかない
            victim.clearFire();
            event.setCanceled(true);
            return;
        }
        Entity attacker = source.getEntity();
        if (attacker != null && attacker != victim && (isShadow(attacker) || isShadow(victim)) && friendly(attacker, victim)) {
            event.setCanceled(true);
            return;
        }
        if (isShadow(attacker)) {
            LAST_HIT.put(attacker.getUUID(), attacker.level().getGameTime());
            if (attacker instanceof Mob shadow) {
                ShadowAbilities.onHit(shadow, victim, event.getAmount());
            }
        }
        if (isShadow(attacker) && ArcaneLegacy.LOGGER.isDebugEnabled()) {
            ArcaneLegacy.LOGGER.debug("Shadow hit: {} -> {} ({})", EntityType.getKey(attacker.getType()),
                    EntityType.getKey(victim.getType()), source.getMsgId());
        }
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (!isShadow(event.getEntity()) || target == null) {
            return;
        }
        // 他の MOD の mob は自分で一番近いプレイヤーを狙うことがある: 持ち主とやり合っていないプレイヤーは狙わせない
        if (friendly(event.getEntity(), target)) {
            event.setCanceled(true);
        }
    }

    private static void onGriefing(EntityMobGriefingEvent event) {
        Entity e = event.getEntity();
        if (e instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() != null) {
            e = p.getOwner();
        }
        if (isShadow(e)) {
            event.setCanGrief(false);
        }
    }

    /** 読み込みで出てきた（呼び出し中でない）影は消す */
    private static void onJoin(EntityJoinLevelEvent event) {
        Entity e = event.getEntity();
        if (!event.getLevel().isClientSide() && isShadow(e) && !ACTIVE_OWNER.containsKey(e.getUUID())) {
            leaveTeam(event.getLevel().getServer(), e);
            event.setCanceled(true);
            return;
        }
        if (!event.getLevel().isClientSide() && !event.loadedFromDisk() && e instanceof Mob mob
                && event.getLevel() instanceof ServerLevel level) {
            adoptNearbyMinion(mob, level);
        }
    }

    // ------------------------------------------------------------------ 刻印を使う

    private static Remnant nearestRemnant(ServerPlayer player) {
        Remnant best = null;
        double bestD = Double.MAX_VALUE;
        for (Remnant r : REMNANTS) {
            if (r.owner.equals(player.getUUID()) && r.dimension == player.level().dimension()) {
                double d = r.pos.distanceToSqr(player.position());
                double range = EXTRACT_RANGE + r.width;
                if (d <= range * range && d < bestD) {
                    best = r;
                    bestD = d;
                }
            }
        }
        return best;
    }

    private static void extract(ServerPlayer player, Remnant r, double bonusChance) {
        ServerLevel level = player.serverLevel();
        ShadowRosterData data = ShadowRosterData.get(level.getServer());
        double chance = Math.min(0.95, ShadowRules.extractChance(r.maxHealth, r.boss, player.experienceLevel) + bonusChance);
        ShadowRules.Grade grade = ShadowRules.grade(r.maxHealth, r.boss);
        if (player.getRandom().nextDouble() < chance) {
            REMNANTS.remove(r);
            ShadowRosterData.Entry entry = data.add(player.getUUID(), r.type, grade, r.gear);
            // 足もとに魔法陣、黒い煙と霊火の柱、上で影の眼が開く
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_CIRCLE.get(), r.pos.x, r.pos.y + 0.06, r.pos.z, 0, 1.6 + r.width, 50, 0, 1);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), r.pos.x, r.pos.y + 0.5, r.pos.z, 30, 0.4, 1.2, 0.4, 0.03);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_WISP.get(), r.pos.x, r.pos.y + 0.5, r.pos.z, 50, 0.5, 1.0, 0.5, 0.08);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_EYE.get(), r.pos.x, r.pos.y + 2.2 + r.width * 0.5, r.pos.z, 0, 1.4 + r.width * 0.4, 30, 0, 1);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_BURST.get(), r.pos.x, r.pos.y + 1.0, r.pos.z, 2, 0.2, 0.3, 0.2, 0);
            level.playSound(null, r.pos.x, r.pos.y, r.pos.z, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1.0f, 0.6f);
            level.playSound(null, r.pos.x, r.pos.y, r.pos.z, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6f, 0.5f);
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.extracted",
                    Component.translatable(grade.translationKey()), r.name).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            // 軍団を呼び出している最中なら、加わった影もすぐ立ち上がる
            if (ACTIVE.containsKey(player.getUUID()) && !ACTIVE.get(player.getUUID()).isEmpty()) {
                summon(player, entry, r.pos);
            }
        } else {
            r.attemptsLeft--;
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), r.pos.x, r.pos.y + 0.4, r.pos.z, 15, 0.3, 0.4, 0.3, 0.02);
            level.playSound(null, r.pos.x, r.pos.y, r.pos.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7f, 0.6f);
            if (r.attemptsLeft <= 0) {
                REMNANTS.remove(r);
                player.displayClientMessage(Component.translatable("arcanelegacy.shadow.lost", r.name)
                        .withStyle(ChatFormatting.GRAY), true);
            } else {
                player.displayClientMessage(Component.translatable("arcanelegacy.shadow.failed", r.attemptsLeft)
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    private static void showStatus(ServerPlayer player) {
        var entries = ShadowRosterData.get(player.getServer()).entries(player.getUUID());
        Map<Integer, UUID> active = ACTIVE.get(player.getUUID());
        player.displayClientMessage(Component.translatable("arcanelegacy.shadow.status", entries.size(),
                active == null ? 0 : active.size(),
                Math.round(spellPower(player) * 100))
                .withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    // ------------------------------------------------------------------ 呼び出す・戻す

    /** 呼んでいない影を全部呼ぶ（数の上限は無い） */
    public static void summonAll(ServerPlayer player) {
        var entries = ShadowRosterData.get(player.getServer()).entries(player.getUUID());
        if (entries.isEmpty()) {
            player.displayClientMessage(Component.translatable("arcanelegacy.shadow.empty").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        long now = player.getServer().overworld().getGameTime();
        int summoned = 0;
        int resting = 0;
        Map<Integer, UUID> active = ACTIVE.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        for (ShadowRosterData.Entry e : entries) {
            if (active.containsKey(e.id())) {
                continue;
            }
            if (e.readyAt > now) {
                resting++;
                continue;
            }
            if (summon(player, e, null)) {
                summoned++;
            }
        }
        if (active.isEmpty()) {
            ACTIVE.remove(player.getUUID());
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0f, 0.5f);
        player.displayClientMessage(Component.translatable(resting > 0 ? "arcanelegacy.shadow.summoned_resting"
                : "arcanelegacy.shadow.summoned", summoned, resting).withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    /** 1 体を呼ぶ。at が null なら持ち主の周り */
    private static boolean summon(ServerPlayer player, ShadowRosterData.Entry entry, Vec3 at) {
        ServerLevel level = player.serverLevel();
        var type = EntityType.byString(entry.type());
        if (type.isEmpty() || !(type.get().create(level) instanceof Mob mob)) {
            return false;
        }
        Vec3 pos = at != null ? at : spotNear(level, player, mob);
        mob.moveTo(pos.x, pos.y, pos.z, player.getRandom().nextFloat() * 360, 0);
        CompoundTag data = mob.getPersistentData();
        data.putUUID(TAG_OWNER, player.getUUID());
        data.putInt(TAG_ID, entry.id());
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            mob.setDropChance(slot, 0f);
        }
        loadGear(mob, entry);
        // 元の魔物の 2/3 を土台に、経験値レベルと格の倍率、持ち主の呪文の力（Iron's Spells）を掛ける
        // 合成の段階（+0〜+10）も掛ける
        applyPower(mob, player, entry);
        mob.setHealth(mob.getMaxHealth());
        mob.setCustomNameVisible(false);
        rewireAi(mob, player.getUUID());

        Map<Integer, UUID> active = ACTIVE.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        active.put(entry.id(), mob.getUUID());
        ACTIVE_OWNER.put(mob.getUUID(), player.getUUID());
        if (!level.addFreshEntity(mob)) {
            forget(player.getUUID(), entry.id(), mob.getUUID());
            return false;
        }
        joinTeam(level.getServer(), mob);
        hideBossBars(mob);
        wake(mob);
        // 足もとの魔法陣から黒い煙と霊火が立ちのぼって現れる
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_CIRCLE.get(), mob.getX(), mob.getY() + 0.06, mob.getZ(), 0, 0.8 + mob.getBbWidth(), 36, 0, 1);
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), mob.getX(), mob.getY() + 0.2, mob.getZ(), 14, 0.4, 0.3, 0.4, 0.02);
        level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_WISP.get(), mob.getX(), mob.getY() + 0.5, mob.getZ(), 18, 0.3, 0.8, 0.3, 0.05);
        return true;
    }

    /** 影の体力・攻撃力・防御の倍率を付け直し、名前に合成の段階を付ける（呼ぶとき・合成したとき） */
    static void applyPower(Mob mob, ServerPlayer player, ShadowRosterData.Entry entry) {
        double power = ShadowRules.power(entry.grade(), entry.level(), player.experienceLevel) * spellPower(player);
        var traits = entry.traits();
        // 合成で上がった基礎能力（素材の魔物ごとに違う）を先に足し、そこに格・段階・能力の倍率を掛ける
        flat(mob.getAttribute(Attributes.MAX_HEALTH), HEALTH_BONUS, entry.bonusHealth());
        flat(mob.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_BONUS, entry.bonusDamage());
        flat(mob.getAttribute(Attributes.ARMOR), ARMOR_BONUS, entry.bonusArmor());
        boost(mob.getAttribute(Attributes.MAX_HEALTH), HEALTH_MOD,
                power * ShadowTraits.healthMul(ShadowTraits.level(traits, ShadowTraits.Trait.TOUGH)));
        boost(mob.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_MOD,
                power * ShadowTraits.damageMul(ShadowTraits.level(traits, ShadowTraits.Trait.FURY)));
        boost(mob.getAttribute(Attributes.ARMOR), ARMOR_MOD, power);
        boost(mob.getAttribute(Attributes.ARMOR_TOUGHNESS), TOUGHNESS_MOD, power);
        boost(mob.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MOD,
                ShadowTraits.speedMul(ShadowTraits.level(traits, ShadowTraits.Trait.SWIFT)));
        // 撃つ・跳ぶ・当てたときの能力は体に書いておき、毎 tick と当たりの処理で読む（ShadowAbilities）
        ShadowAbilities.write(mob, traits);
        MutableComponent name = Component.translatable("arcanelegacy.shadow.entity_name", mob.getType().getDescription());
        if (entry.level() > 0) {
            name.append(" +" + entry.level());
        }
        mob.setCustomName(name.withStyle(ChatFormatting.DARK_PURPLE));
    }

    private static Vec3 spotNear(ServerLevel level, ServerPlayer player, Mob mob) {
        for (int i = 0; i < 8; i++) {
            double a = player.getRandom().nextDouble() * Math.PI * 2;
            double d = 1.5 + mob.getBbWidth() + player.getRandom().nextDouble() * 2.5;
            Vec3 p = player.position().add(Math.cos(a) * d, 0, Math.sin(a) * d);
            mob.setPos(p.x, p.y, p.z);
            if (level.noCollision(mob) && !level.getBlockState(mob.blockPosition().below()).isAir()) {
                return p;
            }
        }
        return player.position();
    }

    private static void loadGear(Mob mob, ShadowRosterData.Entry entry) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (entry.gear.contains(slot.getName())) {
                mob.setItemSlot(slot, ItemStack.parseOptional(mob.registryAccess(), entry.gear.getCompound(slot.getName())));
            }
        }
    }

    private static void boost(AttributeInstance inst, ResourceLocation id, double power) {
        if (inst == null) {
            return;
        }
        inst.removeModifier(id);
        if (Math.abs(power - 1) < 0.0001) {
            return;
        }
        inst.addPermanentModifier(new AttributeModifier(id, power - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** 基礎能力に足す（倍率の修飾子より前に効く） */
    private static void flat(AttributeInstance inst, ResourceLocation id, double amount) {
        if (inst == null) {
            return;
        }
        inst.removeModifier(id);
        if (amount > 0.0001) {
            inst.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** 元の狙いの決め方を外し、持ち主についていく動きを足す（狙う相手は毎 tick の処理で決める） */
    private static void rewireAi(Mob mob, UUID owner) {
        clearGoals(mob.targetSelector);
        mob.setTarget(null);
        if (mob instanceof PathfinderMob pm) {
            mob.goalSelector.addGoal(1, new FollowOwnerGoal(pm, owner));
        }
    }

    private static void clearGoals(GoalSelector selector) {
        for (WrappedGoal g : new ArrayList<>(selector.getAvailableGoals())) {
            selector.removeGoal(g.getGoal());
        }
    }

    public static void recallAll(Player player, boolean effects) {
        if (!(player.level() instanceof ServerLevel)) {
            return;
        }
        MinecraftServer server = player.getServer();
        discardTemps(server, player.getUUID());
        Map<Integer, UUID> active = ACTIVE.remove(player.getUUID());
        if (active == null) {
            return;
        }
        for (UUID id : active.values()) {
            ACTIVE_OWNER.remove(id);
            Entity e = find(server, id);
            if (e != null) {
                if (effects && e.level() instanceof ServerLevel level) {
                    level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), e.getX(), e.getY() + 0.6, e.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
                    level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_RUNE.get(), e.getX(), e.getY() + 1.0, e.getZ(), 2, 0.3, 0.3, 0.3, 0);
                }
                leaveTeam(server, e);
                e.discard();
            }
        }
        if (effects && player instanceof ServerPlayer sp) {
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                    SoundSource.PLAYERS, 1.0f, 0.6f);
            sp.displayClientMessage(Component.translatable("arcanelegacy.shadow.recalled", active.size())
                    .withStyle(ChatFormatting.DARK_PURPLE), true);
        }
    }

    static Entity find(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(id);
            if (e != null) {
                return e;
            }
        }
        return null;
    }

    static void forget(UUID owner, int id, UUID entity) {
        ACTIVE_OWNER.remove(entity);
        LAST_HIT.remove(entity);
        Map<Integer, UUID> active = ACTIVE.get(owner);
        if (active != null) {
            active.remove(id, entity);
            if (active.isEmpty()) {
                ACTIVE.remove(owner);
            }
        }
    }

    private static void clear(MinecraftServer server) {
        for (UUID owner : new ArrayList<>(ACTIVE.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(owner);
            if (p != null) {
                recallAll(p, false);
            }
        }
        for (UUID id : new ArrayList<>(ACTIVE_OWNER.keySet())) {
            Entity e = find(server, id);
            if (e != null) {
                leaveTeam(server, e);
                e.discard();
            }
        }
        for (UUID owner : new ArrayList<>(TEMP.keySet())) {
            discardTemps(server, owner);
        }
        ACTIVE.clear();
        ACTIVE_OWNER.clear();
        LAST_HIT.clear();
        TEMP.clear();
        REMNANTS.clear();
    }

    // ------------------------------------------------------------------ チーム（クライアントで見分ける印）

    private static void joinTeam(MinecraftServer server, Entity e) {
        Scoreboard board = server.getScoreboard();
        PlayerTeam team = board.getPlayerTeam(TEAM);
        if (team == null) {
            team = board.addPlayerTeam(TEAM);
            team.setColor(ChatFormatting.DARK_PURPLE);
            team.setAllowFriendlyFire(false);
            team.setNameTagVisibility(net.minecraft.world.scores.Team.Visibility.HIDE_FOR_OTHER_TEAMS);
        }
        board.addPlayerToTeam(e.getScoreboardName(), team);
    }

    static void leaveTeam(MinecraftServer server, Entity e) {
        if (server == null) {
            return;
        }
        Scoreboard board = server.getScoreboard();
        PlayerTeam team = board.getPlayersTeam(e.getScoreboardName());
        if (team != null && TEAM.equals(team.getName())) {
            board.removePlayerFromTeam(e.getScoreboardName(), team);
        }
    }

    // ------------------------------------------------------------------ 毎 tick

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        if (now % 4 == 0) {
            tickRemnants(server, now);
        }
        if (now % 10 == 0) {
            tickShadows(server, now);
        }
    }

    private static void tickRemnants(MinecraftServer server, long now) {
        Iterator<Remnant> it = REMNANTS.iterator();
        while (it.hasNext()) {
            Remnant r = it.next();
            ServerLevel level = server.getLevel(r.dimension);
            if (level == null || now >= r.expiresAt) {
                it.remove();
                continue;
            }
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_WISP.get(), r.pos.x, r.pos.y + 0.3, r.pos.z, 2, 0.25, 0.3, 0.25, 0.01);
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SPARK.get(), r.pos.x, r.pos.y + 0.4, r.pos.z, 1, 0.3, 0.3, 0.3, 0.01);
            if (now % 12 == 0) {
                level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), r.pos.x, r.pos.y + 0.1, r.pos.z, 1, 0.2, 0.05, 0.2, 0.005);
            }
        }
    }

    private static void tickShadows(MinecraftServer server, long now) {
        for (UUID owner : new ArrayList<>(TEMP.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(owner);
            if (player == null || !player.isAlive()) {
                discardTemps(server, owner);
                continue;
            }
            for (UUID id : new ArrayList<>(TEMP.get(owner))) {
                if (player.serverLevel().getEntity(id) instanceof Mob mob && mob.isAlive()) {
                    tickShadow(mob, player, now);
                } else if (!(find(server, id) instanceof LivingEntity l && l.isDeadOrDying())) {
                    Entity stray = find(server, id);
                    if (stray != null) {
                        leaveTeam(server, stray);
                        stray.discard();
                    }
                    dropTemp(owner, id);
                }
            }
        }
        for (UUID owner : new ArrayList<>(ACTIVE.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(owner);
            Map<Integer, UUID> active = ACTIVE.get(owner);
            if (player == null || !player.isAlive()) {
                // 抜けた・死んだ持ち主の影は戻す
                for (UUID id : active.values()) {
                    ACTIVE_OWNER.remove(id);
                    Entity e = find(server, id);
                    if (e != null) {
                        leaveTeam(server, e);
                        e.discard();
                    }
                }
                ACTIVE.remove(owner);
                continue;
            }
            ServerLevel level = player.serverLevel();
            for (Map.Entry<Integer, UUID> slot : new ArrayList<>(active.entrySet())) {
                Entity e = level.getEntity(slot.getValue());
                if (!(e instanceof Mob mob) || !mob.isAlive()) {
                    // 持ち主と別のディメンションへ行った・読み込みが外れた影は戻す（倒されたときは死亡の処理が済ませる）
                    Entity stray = find(server, slot.getValue());
                    if (stray instanceof LivingEntity l && l.isDeadOrDying()) {
                        continue;
                    }
                    if (stray != null) {
                        leaveTeam(server, stray);
                        stray.discard();
                    }
                    forget(owner, slot.getKey(), slot.getValue());
                    continue;
                }
                tickShadow(mob, player, now);
            }
        }
    }

    private static void tickShadow(Mob mob, ServerPlayer owner, long now) {
        ServerLevel level = owner.serverLevel();
        double dist = mob.distanceTo(owner);
        LivingEntity target = mob.getTarget();
        if (target != null && (!target.isAlive() || friendly(mob, target) || target.distanceTo(owner) > LEASH)) {
            setTarget(mob, null);
            target = null;
        }
        if (target == null || now % 40 == 0) {
            LivingEntity pick = pickTarget(mob, owner);
            if (pick != null && pick != target) {
                setTarget(mob, pick);
                target = pick;
            }
        }
        if (dist > TELEPORT_DISTANCE && (target == null || dist > LEASH)) {
            Vec3 p = spotNear(level, owner, mob);
            mob.teleportTo(p.x, p.y, p.z);
            mob.getNavigation().stop();
            level.sendParticles(com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get(), p.x, p.y + 0.5, p.z, 10, 0.3, 0.6, 0.3, 0.02);
        }
        if (now % 40 == 0) {
            hideBossBars(mob);
        }
        assistStrike(mob, target, now);
        ShadowAbilities.tick(mob, owner, target, now);
        if (mob.isOnFire()) {
            mob.clearFire(); // 燃えている魔物に殴られても、影は燃え続けない
        }
        if (mob.getRandom().nextInt(3) == 0) {
            level.sendParticles(mob.getRandom().nextBoolean() ? com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SMOKE.get() : com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.SHADOW_SPARK.get(),
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 1,
                    mob.getBbWidth() * 0.3, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.3, 0.0);
        }
    }

    /**
     * 補いの一撃: 狙う相手が手の届く所にいるのに、しばらく傷つけていない影は、自分の攻撃力で直接当てる。
     *
     * <p>MOD の mob は技の当たり判定で「身内」や特定の相手を外していることがある（ParaInfaction の寄生体は
     * 寄生体を一切傷つけない）。影になると、その身内こそが敵になるので、技が空振りし続ける。ふつうに当てている
     * 影は {@link #LAST_HIT} が新しいので、ここは働かない。</p>
     */
    private static void assistStrike(Mob mob, LivingEntity target, long now) {
        if (target == null || !target.isAlive() || mob.isDeadOrDying()) {
            return;
        }
        var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null || attack.getValue() <= 0) {
            return; // 体当たりの攻撃を持たない（遠くから撃つだけの）mob は補わない
        }
        double reach = mob.getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + 1.2;
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        boolean close = dx * dx + dz * dz <= reach * reach
                && target.getY() < mob.getY() + mob.getBbHeight() + 1 && target.getY() + target.getBbHeight() > mob.getY() - 1;
        if (!close || now - LAST_HIT.getOrDefault(mob.getUUID(), 0L) < ASSIST_AFTER || !mob.hasLineOfSight(target)) {
            return;
        }
        mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
        if (target.hurt(mob.damageSources().mobAttack(mob), (float) attack.getValue())) {
            LAST_HIT.put(mob.getUUID(), now);
        } else {
            // 無敵時間などで入らなかった: 次の判断まで待つ
            LAST_HIT.put(mob.getUUID(), now - ASSIST_AFTER + 10);
        }
    }

    /**
     * 影の手下を引き取る: 影のすぐそばに新しく現れた mob が、影と同じ MOD の mob か、影と同じ相手を狙っていれば、
     * その影の持ち主の一時的な影にする（寄生体が産む幼体・感染させた mob など、MOD が自分で出す手下）
     */
    private static void adoptNearbyMinion(Mob mob, ServerLevel level) {
        if (ACTIVE_OWNER.isEmpty() || isShadow(mob)) {
            return;
        }
        String ns = EntityType.getKey(mob.getType()).getNamespace();
        for (Mob shadow : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(MINION_RANGE),
                e -> e != mob && isShadow(e) && ACTIVE_OWNER.containsKey(e.getUUID()))) {
            boolean sameMod = !"minecraft".equals(ns) && ns.equals(EntityType.getKey(shadow.getType()).getNamespace());
            boolean sameTarget = mob.getTarget() != null && mob.getTarget() == shadow.getTarget();
            if (sameMod || sameTarget) {
                adoptMinion(mob, shadow);
                return;
            }
        }
    }

    /** 持ち主を殴った相手 → 持ち主が殴った相手 → 近くの敵 の順 */
    private static LivingEntity pickTarget(Mob mob, ServerPlayer owner) {
        LivingEntity a = owner.getLastHurtByMob();
        if (valid(mob, owner, a) && owner.tickCount - owner.getLastHurtByMobTimestamp() < 200) {
            return a;
        }
        LivingEntity b = owner.getLastHurtMob();
        if (valid(mob, owner, b) && owner.tickCount - owner.getLastHurtMobTimestamp() < 200) {
            return b;
        }
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        // 影の近く、または持ち主の近くにいる敵（持ち主に迫る敵にも向かう）
        for (LivingEntity e : mob.level().getEntitiesOfClass(LivingEntity.class,
                owner.getBoundingBox().inflate(AUTO_TARGET_RANGE + 6), e -> !isShadow(e) && hostile(e, owner))) {
            if (!valid(mob, owner, e) || e.distanceTo(owner) > AUTO_TARGET_RANGE + 6 && e.distanceTo(mob) > AUTO_TARGET_RANGE) {
                continue;
            }
            double d = e.distanceToSqr(mob);
            if (d < bestD) {
                best = e;
                bestD = d;
            }
        }
        return best;
    }

    static boolean valid(Mob mob, ServerPlayer owner, LivingEntity e) {
        return e != null && e != mob && e.isAlive() && !friendly(owner, e) && e.distanceTo(owner) <= LEASH
                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand);
    }

    private static void setTarget(Mob mob, LivingEntity target) {
        mob.setTarget(target);
        var brain = mob.getBrain();
        if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            if (target == null) {
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            } else {
                brain.setMemory(MemoryModuleType.ATTACK_TARGET, target);
            }
        }
    }

    /** 狙う相手がいないとき、持ち主の近くへ戻る */
    private static final class FollowOwnerGoal extends Goal {
        private final PathfinderMob mob;
        private final UUID owner;
        private Player player;
        private int recalc;

        FollowOwnerGoal(PathfinderMob mob, UUID owner) {
            this.mob = mob;
            this.owner = owner;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.getTarget() != null) {
                return false;
            }
            player = mob.level().getPlayerByUUID(owner);
            return player != null && !player.isSpectator() && mob.distanceTo(player) > FOLLOW_START;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getTarget() == null && player != null && player.isAlive() && mob.distanceTo(player) > 3.0;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            player = null;
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            mob.getLookControl().setLookAt(player, 10.0f, mob.getMaxHeadXRot());
            if (--recalc <= 0) {
                recalc = adjustedTickDelay(10);
                double speed = Mth.clamp(mob.distanceTo(player) / 8.0, 1.0, 1.6);
                mob.getNavigation().moveTo(player, speed);
            }
        }
    }

    // ------------------------------------------------------------------ コマンド /alshadows

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("alshadows")
                .executes(c -> list(c.getSource().getPlayerOrException()))
                .then(Commands.literal("list").executes(c -> list(c.getSource().getPlayerOrException())))
                .then(Commands.literal("summon").requires(s -> s.hasPermission(2)).executes(c -> {
                    summonAll(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("recall").requires(s -> s.hasPermission(2)).executes(c -> {
                    recallAll(c.getSource().getPlayerOrException(), true);
                    return 1;
                }))
                .then(ShadowFusion.command())
                .then(Commands.literal("release")
                        .then(Commands.argument("id", IntegerArgumentType.integer(1))
                                .executes(c -> release(c.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(c, "id"))))));
    }

    private static int list(ServerPlayer player) {
        var entries = ShadowRosterData.get(player.getServer()).entries(player.getUUID());
        long now = player.getServer().overworld().getGameTime();
        Map<Integer, UUID> active = ACTIVE.getOrDefault(player.getUUID(), Map.of());
        player.sendSystemMessage(Component.translatable("arcanelegacy.shadow.list_header", entries.size())
                .withStyle(ChatFormatting.DARK_PURPLE));
        for (ShadowRosterData.Entry e : entries) {
            Component name = EntityType.byString(e.type()).map(EntityType::getDescription)
                    .orElse(Component.literal(e.type()));
            MutableComponent line = Component.literal("#" + e.id() + " ").withStyle(ChatFormatting.GRAY)
                    .append(Component.translatable(e.grade().translationKey()).withStyle(ChatFormatting.LIGHT_PURPLE))
                    .append(Component.literal(" ")).append(name.copy().withStyle(ChatFormatting.WHITE));
            line.append(ShadowFusion.levelText(e)).append(ShadowFusion.traitsText(e.traits()));
            line.withStyle(st -> st
                    .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                            net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/alshadows fuse " + e.id()))
                    .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                            net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                            Component.translatable("arcanelegacy.shadow.list_hover", e.id()))));
            if (active.containsKey(e.id())) {
                line.append(Component.translatable("arcanelegacy.shadow.list_active").withStyle(ChatFormatting.GREEN));
            } else if (e.readyAt > now) {
                line.append(Component.translatable("arcanelegacy.shadow.list_resting",
                        (e.readyAt - now + 19) / 20).withStyle(ChatFormatting.DARK_GRAY));
            }
            player.sendSystemMessage(line);
        }
        return entries.size();
    }

    private static int release(ServerPlayer player, int id) {
        MinecraftServer server = player.getServer();
        ShadowRosterData data = ShadowRosterData.get(server);
        ShadowRosterData.Entry entry = data.find(player.getUUID(), id);
        if (entry == null) {
            player.sendSystemMessage(Component.translatable("arcanelegacy.shadow.no_such", id).withStyle(ChatFormatting.RED));
            return 0;
        }
        Map<Integer, UUID> active = ACTIVE.get(player.getUUID());
        if (active != null && active.containsKey(id)) {
            UUID uuid = active.get(id);
            Entity e = find(server, uuid);
            forget(player.getUUID(), id, uuid);
            if (e != null) {
                leaveTeam(server, e);
                e.discard();
            }
        }
        data.remove(player.getUUID(), id);
        player.sendSystemMessage(Component.translatable("arcanelegacy.shadow.released", id).withStyle(ChatFormatting.GRAY));
        ArcaneLegacy.LOGGER.debug("{} released shadow #{}", player.getGameProfile().getName(), id);
        return 1;
    }
}
