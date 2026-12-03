package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.item.SpellBookItem;
import com.arcanelegacy.neoforge.item.SpellScrollItem;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.Spells;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ArcaneLegacy.MOD_ID);

    public static final DeferredItem<Item> SPELL_BOOK = ITEMS.register("spell_book",
            () -> new SpellBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> FIREBALL_SCROLL = ITEMS.register("fireball_scroll",
            () -> new SpellScrollItem(Spells.FIREBALL, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> PROMINENCE_SCROLL = ITEMS.register("prominence_scroll",
            () -> new SpellScrollItem(Spells.PROMINENCE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> BURNING_SCROLL = ITEMS.register("burning_scroll",
            () -> new SpellScrollItem(Spells.BURNING, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> THUNDERBOLT_SCROLL = ITEMS.register("thunderbolt_scroll",
            () -> new SpellScrollItem(Spells.THUNDERBOLT, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> REGROWTH_SCROLL = ITEMS.register("regrowth_scroll",
            () -> new SpellScrollItem(Spells.REGROWTH, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> RADIANCE_SCROLL = ITEMS.register("radiance_scroll",
            () -> new SpellScrollItem(Spells.RADIANCE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SHADOW_BIND_SCROLL = ITEMS.register("shadow_bind_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_BIND, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> AQUA_BOLT_SCROLL = ITEMS.register("aqua_bolt_scroll",
            () -> new SpellScrollItem(Spells.AQUA_BOLT, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> AQUA_VEIL_SCROLL = ITEMS.register("aqua_veil_scroll",
            () -> new SpellScrollItem(Spells.AQUA_VEIL, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> GEYSER_SCROLL = ITEMS.register("geyser_scroll",
            () -> new SpellScrollItem(Spells.GEYSER, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> BLAST_SCROLL = ITEMS.register("blast_scroll",
            () -> new SpellScrollItem(Spells.BLAST, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> EXPLOSION_SCROLL = ITEMS.register("explosion_scroll",
            () -> new SpellScrollItem(Spells.EXPLOSION, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> GALE_SCROLL = ITEMS.register("gale_scroll",
            () -> new SpellScrollItem(Spells.GALE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> TAILWIND_SCROLL = ITEMS.register("tailwind_scroll",
            () -> new SpellScrollItem(Spells.TAILWIND, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> HOLY_LANCE_SCROLL = ITEMS.register("holy_lance_scroll",
            () -> new SpellScrollItem(Spells.HOLY_LANCE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> JUDGMENT_SCROLL = ITEMS.register("judgment_scroll",
            () -> new SpellScrollItem(Spells.JUDGMENT, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SANCTUARY_SCROLL = ITEMS.register("sanctuary_scroll",
            () -> new SpellScrollItem(Spells.SANCTUARY, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> LIGHT_SHIELD_SCROLL = ITEMS.register("light_shield_scroll",
            () -> new SpellScrollItem(Spells.LIGHT_SHIELD, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> FLAME_WAVE_SCROLL = ITEMS.register("flame_wave_scroll",
            () -> new SpellScrollItem(Spells.FLAME_WAVE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> METEOR_SCROLL = ITEMS.register("meteor_scroll",
            () -> new SpellScrollItem(Spells.METEOR, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> HEALING_RAIN_SCROLL = ITEMS.register("healing_rain_scroll",
            () -> new SpellScrollItem(Spells.HEALING_RAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> PURIFY_SCROLL = ITEMS.register("purify_scroll",
            () -> new SpellScrollItem(Spells.PURIFY, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> CHAIN_LIGHTNING_SCROLL = ITEMS.register("chain_lightning_scroll",
            () -> new SpellScrollItem(Spells.CHAIN_LIGHTNING, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> LIGHTNING_STEP_SCROLL = ITEMS.register("lightning_step_scroll",
            () -> new SpellScrollItem(Spells.LIGHTNING_STEP, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> THUNDER_STORM_SCROLL = ITEMS.register("thunder_storm_scroll",
            () -> new SpellScrollItem(Spells.THUNDER_STORM, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> OVERCHARGE_SCROLL = ITEMS.register("overcharge_scroll",
            () -> new SpellScrollItem(Spells.OVERCHARGE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ROOT_BIND_SCROLL = ITEMS.register("root_bind_scroll",
            () -> new SpellScrollItem(Spells.ROOT_BIND, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> THORN_FIELD_SCROLL = ITEMS.register("thorn_field_scroll",
            () -> new SpellScrollItem(Spells.THORN_FIELD, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> POISON_SPORE_SCROLL = ITEMS.register("poison_spore_scroll",
            () -> new SpellScrollItem(Spells.POISON_SPORE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> BARK_SKIN_SCROLL = ITEMS.register("bark_skin_scroll",
            () -> new SpellScrollItem(Spells.BARK_SKIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SHADOW_EXTRACTION_SCROLL = ITEMS.register("shadow_extraction_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_EXTRACTION, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SHADOW_SUMMON_SCROLL = ITEMS.register("shadow_summon_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_SUMMON, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SHADOW_RECALL_SCROLL = ITEMS.register("shadow_recall_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_RECALL, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SHADOW_EMPOWERMENT_SCROLL = ITEMS.register("shadow_empowerment_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_EMPOWERMENT, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SPARK_BOMB_SCROLL = ITEMS.register("spark_bomb_scroll",
            () -> new SpellScrollItem(Spells.SPARK_BOMB, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> BLAST_MINE_SCROLL = ITEMS.register("blast_mine_scroll",
            () -> new SpellScrollItem(Spells.BLAST_MINE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> CLUSTER_BLAST_SCROLL = ITEMS.register("cluster_blast_scroll",
            () -> new SpellScrollItem(Spells.CLUSTER_BLAST, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> AIR_DASH_SCROLL = ITEMS.register("air_dash_scroll",
            () -> new SpellScrollItem(Spells.AIR_DASH, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> WIND_BLADE_SCROLL = ITEMS.register("wind_blade_scroll",
            () -> new SpellScrollItem(Spells.WIND_BLADE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> TORNADO_SCROLL = ITEMS.register("tornado_scroll",
            () -> new SpellScrollItem(Spells.TORNADO, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> TIME_STOP_SCROLL = ITEMS.register("time_stop_scroll",
            () -> new SpellScrollItem(Spells.TIME_STOP, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> TIME_REWIND_SCROLL = ITEMS.register("time_rewind_scroll",
            () -> new SpellScrollItem(Spells.TIME_REWIND, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> CLOCK_UP_SCROLL = ITEMS.register("clock_up_scroll",
            () -> new SpellScrollItem(Spells.CLOCK_UP, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> STASIS_FIELD_SCROLL = ITEMS.register("stasis_field_scroll",
            () -> new SpellScrollItem(Spells.STASIS_FIELD, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> TIME_DECAY_SCROLL = ITEMS.register("time_decay_scroll",
            () -> new SpellScrollItem(Spells.TIME_DECAY, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> INFERNO_DOMAIN_SCROLL = ITEMS.register("inferno_domain_scroll",
            () -> new SpellScrollItem(Spells.INFERNO_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> TIDAL_DOMAIN_SCROLL = ITEMS.register("tidal_domain_scroll",
            () -> new SpellScrollItem(Spells.TIDAL_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> STORM_DOMAIN_SCROLL = ITEMS.register("storm_domain_scroll",
            () -> new SpellScrollItem(Spells.STORM_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> FOREST_DOMAIN_SCROLL = ITEMS.register("forest_domain_scroll",
            () -> new SpellScrollItem(Spells.FOREST_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> HOLY_DOMAIN_SCROLL = ITEMS.register("holy_domain_scroll",
            () -> new SpellScrollItem(Spells.HOLY_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SHADOW_DOMAIN_SCROLL = ITEMS.register("shadow_domain_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> DETONATION_DOMAIN_SCROLL = ITEMS.register("detonation_domain_scroll",
            () -> new SpellScrollItem(Spells.DETONATION_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> TEMPEST_DOMAIN_SCROLL = ITEMS.register("tempest_domain_scroll",
            () -> new SpellScrollItem(Spells.TEMPEST_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> CHRONO_DOMAIN_SCROLL = ITEMS.register("chrono_domain_scroll",
            () -> new SpellScrollItem(Spells.CHRONO_DOMAIN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> GRAVITY_PRESS_SCROLL = ITEMS.register("gravity_press_scroll",
            () -> new SpellScrollItem(Spells.GRAVITY_PRESS, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> GRAVITY_FLIP_SCROLL = ITEMS.register("gravity_flip_scroll",
            () -> new SpellScrollItem(Spells.GRAVITY_FLIP, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> BLACK_HOLE_SCROLL = ITEMS.register("black_hole_scroll",
            () -> new SpellScrollItem(Spells.BLACK_HOLE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> REPULSION_SCROLL = ITEMS.register("repulsion_scroll",
            () -> new SpellScrollItem(Spells.REPULSION, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> WEIGHTLESS_SCROLL = ITEMS.register("weightless_scroll",
            () -> new SpellScrollItem(Spells.WEIGHTLESS, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> GRAVITY_DOMAIN_SCROLL = ITEMS.register("gravity_domain_scroll",
            () -> new SpellScrollItem(Spells.GRAVITY_DOMAIN, new Item.Properties().stacksTo(16)));

    /** そのスペルの巻物（魔導書スクリーンのマスに並べる用）。無ければ空。 */
    public static ItemStack scrollFor(Spell spell) {
        for (var entry : ITEMS.getEntries()) {
            if (entry.get() instanceof SpellScrollItem scroll && scroll.getSpell() == spell) return new ItemStack(scroll);
        }
        return ItemStack.EMPTY;
    }

    private ModItems() {}
}
