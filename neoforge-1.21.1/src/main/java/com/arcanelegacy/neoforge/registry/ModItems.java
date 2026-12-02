package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.item.SpellBookItem;
import com.arcanelegacy.neoforge.item.SpellScrollItem;
import com.arcanelegacy.spell.Element;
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

    /** 専用タブの行頭に置く属性の見出し。 */
    public static final java.util.Map<Element, DeferredItem<Item>> HEADERS = new java.util.EnumMap<>(Element.class);

    static {
        for (Element element : Element.values()) {
            HEADERS.put(element, ITEMS.register(element.headerId(),
                    () -> new Item(new Item.Properties())));
        }
    }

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

    public static final DeferredItem<Item> SHADOW_WOLVES_SCROLL = ITEMS.register("shadow_wolves_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_WOLVES, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> BONE_SOLDIER_SCROLL = ITEMS.register("bone_soldier_scroll",
            () -> new SpellScrollItem(Spells.BONE_SOLDIER, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> WRAITH_SWARM_SCROLL = ITEMS.register("wraith_swarm_scroll",
            () -> new SpellScrollItem(Spells.WRAITH_SWARM, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> SHADOW_COLOSSUS_SCROLL = ITEMS.register("shadow_colossus_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_COLOSSUS, new Item.Properties().stacksTo(16)));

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

    /** そのスペルの巻物（魔導書スクリーンのマスに並べる用）。無ければ空。 */
    public static ItemStack scrollFor(Spell spell) {
        for (var entry : ITEMS.getEntries()) {
            if (entry.get() instanceof SpellScrollItem scroll && scroll.getSpell() == spell) return new ItemStack(scroll);
        }
        return ItemStack.EMPTY;
    }

    private ModItems() {}
}
