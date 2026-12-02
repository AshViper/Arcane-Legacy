package com.arcanelegacy.forge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.item.SpellBookItem;
import com.arcanelegacy.forge.item.SpellScrollItem;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.Spells;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ArcaneLegacy.MOD_ID);

    public static final RegistryObject<Item> SPELL_BOOK = ITEMS.register("spell_book",
            () -> new SpellBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> FIREBALL_SCROLL = ITEMS.register("fireball_scroll",
            () -> new SpellScrollItem(Spells.FIREBALL, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> PROMINENCE_SCROLL = ITEMS.register("prominence_scroll",
            () -> new SpellScrollItem(Spells.PROMINENCE, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> BURNING_SCROLL = ITEMS.register("burning_scroll",
            () -> new SpellScrollItem(Spells.BURNING, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> THUNDERBOLT_SCROLL = ITEMS.register("thunderbolt_scroll",
            () -> new SpellScrollItem(Spells.THUNDERBOLT, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> REGROWTH_SCROLL = ITEMS.register("regrowth_scroll",
            () -> new SpellScrollItem(Spells.REGROWTH, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> RADIANCE_SCROLL = ITEMS.register("radiance_scroll",
            () -> new SpellScrollItem(Spells.RADIANCE, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> SHADOW_BIND_SCROLL = ITEMS.register("shadow_bind_scroll",
            () -> new SpellScrollItem(Spells.SHADOW_BIND, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> AQUA_BOLT_SCROLL = ITEMS.register("aqua_bolt_scroll",
            () -> new SpellScrollItem(Spells.AQUA_BOLT, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> AQUA_VEIL_SCROLL = ITEMS.register("aqua_veil_scroll",
            () -> new SpellScrollItem(Spells.AQUA_VEIL, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> GEYSER_SCROLL = ITEMS.register("geyser_scroll",
            () -> new SpellScrollItem(Spells.GEYSER, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> BLAST_SCROLL = ITEMS.register("blast_scroll",
            () -> new SpellScrollItem(Spells.BLAST, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> EXPLOSION_SCROLL = ITEMS.register("explosion_scroll",
            () -> new SpellScrollItem(Spells.EXPLOSION, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> GALE_SCROLL = ITEMS.register("gale_scroll",
            () -> new SpellScrollItem(Spells.GALE, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> TAILWIND_SCROLL = ITEMS.register("tailwind_scroll",
            () -> new SpellScrollItem(Spells.TAILWIND, new Item.Properties().stacksTo(16)));

    /** そのスペルの巻物（魔導書スクリーンのマスに並べる用）。無ければ空。 */
    public static ItemStack scrollFor(Spell spell) {
        for (RegistryObject<Item> entry : ITEMS.getEntries()) {
            if (entry.get() instanceof SpellScrollItem scroll && scroll.getSpell() == spell) return new ItemStack(scroll);
        }
        return ItemStack.EMPTY;
    }

    private ModItems() {}
}
