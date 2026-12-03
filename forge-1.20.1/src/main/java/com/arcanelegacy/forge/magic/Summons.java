package com.arcanelegacy.forge.magic;

import com.arcanelegacy.fx.ArtFx;
import com.arcanelegacy.fx.SpellFx;
import com.arcanelegacy.spell.ArtSpell;
import com.arcanelegacy.spell.Element;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 闇の召喚。バニラの mob に持ち主と寿命の印を付けて使う。
 * 持ち主を襲った相手・持ち主が襲った相手・近くの敵対 mob を狙い、時間が来ると消える。戦利品は落とさない。
 */
public final class Summons {
    private static final String OWNER_KEY = "arcanelegacy.summonOwner";
    private static final String UNTIL_KEY = "arcanelegacy.summonUntil";
    private static final String POWER_KEY = "arcanelegacy.summonPower";
    private static final double SEARCH = 16.0;

    private Summons() {}

    static void summon(ServerLevel level, Player player, ArtSpell art) {
        for (int i = 0; i < art.count(); i++) {
            EntityType<? extends Mob> type = switch (art.summon()) {
                case WOLF -> EntityType.WOLF;
                case SKELETON -> EntityType.SKELETON;
                case VEX -> EntityType.VEX;
                case GOLEM -> EntityType.IRON_GOLEM;
            };
            Mob mob = type.create(level);
            if (mob == null) continue;
            double a = Math.PI * 2 * i / art.count() + Math.toRadians(player.getYRot());
            mob.moveTo(player.getX() + Math.cos(a) * 1.5, player.getY(), player.getZ() + Math.sin(a) * 1.5, player.getYRot(), 0);
            if (!level.noCollision(mob)) mob.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
            mob.getPersistentData().putUUID(OWNER_KEY, player.getUUID());
            mob.getPersistentData().putFloat(POWER_KEY, art.power());
            mob.getPersistentData().putLong(UNTIL_KEY, level.getGameTime() + art.duration());
            // 標的はこちらで決めるので、バニラの標的選びは外す
            mob.targetSelector.removeAllGoals(goal -> true);
            if (mob instanceof Wolf wolf) wolf.tame(player);
            if (art.summon() == ArtSpell.Summon.SKELETON) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                // 日光で燃えないように
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            }
            for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0F);
            mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, art.duration(), 0, false, false));
            level.addFreshEntity(mob);
            ArtFx.summon(Fx.server(level), mob.getX(), mob.getY(), mob.getZ(), mob.getBbWidth(), mob.getBbHeight());
        }
        List<Mob> mine = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Mob m && m.isAlive() && isSummonOf(player, m)) mine.add(m);
        }
        mine.sort(Comparator.comparingLong(m -> m.getPersistentData().getLong(UNTIL_KEY)));
        for (int i = 0; i < mine.size() - ArtSpell.MAX_SUMMONS; i++) vanish(level, mine.get(i));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    private static boolean isSummon(Entity e) {
        return e.getPersistentData().contains(UNTIL_KEY);
    }

    private static boolean isSummonOf(Player player, Entity e) {
        CompoundTag data = e.getPersistentData();
        return data.contains(UNTIL_KEY) && data.getUUID(OWNER_KEY).equals(player.getUUID());
    }

    /** 術者の味方（自分の召喚獣・ペット） */
    static boolean isAlly(Player player, Entity e) {
        return isSummonOf(player, e) || e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID());
    }

    private static void vanish(ServerLevel level, Mob mob) {
        ArtFx.vanish(Fx.server(level), mob.getX(), mob.getY(), mob.getZ(), mob.getBbWidth(), mob.getBbHeight());
        mob.discard();
    }

    private static void tickSummon(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level) || !isSummon(mob)) return;
        long now = level.getGameTime();
        Player owner = level.getPlayerByUUID(mob.getPersistentData().getUUID(OWNER_KEY));
        if (now >= mob.getPersistentData().getLong(UNTIL_KEY) || owner == null || !owner.isAlive()) {
            vanish(level, mob);
            return;
        }
        if (now % 4 == 0) {
            SpellFx.artZone(Fx.server(level), Element.DARK, now + 1, mob.getX(), mob.getY(), mob.getZ(), mob.getBbWidth() * 0.6);
        }
        LivingEntity target = mob.getTarget();
        if (target != null && (!target.isAlive() || target == owner || isAlly(owner, target))) {
            mob.setTarget(null);
        }
        if (mob.getTarget() == null && now % 10 == 0) mob.setTarget(pickTarget(level, owner, mob));
        if (mob.getTarget() == null && mob.distanceToSqr(owner) > 100) {
            if (mob.distanceToSqr(owner) > 400) mob.teleportTo(owner.getX(), owner.getY(), owner.getZ());
            else mob.getNavigation().moveTo(owner, 1.2);
        }
    }

    private static LivingEntity pickTarget(ServerLevel level, Player owner, Mob mob) {
        for (LivingEntity e : new LivingEntity[]{owner.getLastHurtByMob(), owner.getLastHurtMob()}) {
            if (e != null && e.isAlive() && e != owner && !isAlly(owner, e) && e.distanceToSqr(mob) < SEARCH * SEARCH * 2) return e;
        }
        return level.getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(SEARCH),
                        e -> e instanceof Enemy && e.isAlive() && !isSummon(e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(mob))).orElse(null);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Mob mob) tickSummon(mob);
    }

    /** 再読み込みされた召喚獣は消す（標的選びがバニラに戻るため） */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && isSummon(event.getEntity())) event.setCanceled(true);
    }

    /** 召喚獣は術者を傷つけず、術者の魔法や攻撃も召喚獣に当たらない */
    @SubscribeEvent
    public static void onDamage(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        Entity victim = event.getEntity();
        if (attacker instanceof Player p && isSummonOf(p, victim)
                || victim instanceof Player owner && attacker != null && isSummonOf(owner, attacker)) {
            event.setCanceled(true);
        }
    }

    /** 召喚獣の与えるダメージにランクの強さを掛ける */
    @SubscribeEvent
    public static void onSummonHurt(LivingHurtEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && isSummon(attacker)) {
            event.setAmount(event.getAmount() * attacker.getPersistentData().getFloat(POWER_KEY));
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (isSummon(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        if (isSummon(event.getEntity())) event.setCanceled(true);
    }
}
