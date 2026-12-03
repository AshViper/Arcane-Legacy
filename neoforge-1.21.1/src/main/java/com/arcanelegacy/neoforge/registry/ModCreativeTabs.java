package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.spell.SpellRank;
import com.arcanelegacy.neoforge.item.SpellScrollItem;
import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.Spells;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Arcane Legacy 専用のクリエイティブタブ。巻物は Spells から自動で並ぶ。それ以外の新アイテムは displayItems に追加する。 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArcaneLegacy.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.arcanelegacy"))
            .icon(() -> new ItemStack(ModItems.SPELL_BOOK.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.SPELL_BOOK.get());
                // 属性の順に並べる（画面上の改行と見出しは CreativeTabRows）
                for (Element element : Element.values()) {
                    for (Spell spell : Spells.all()) {
                        if (spell.element() != element) continue;
                        for (SpellRank rank : SpellRank.values()) {
                            output.accept(SpellScrollItem.withRank(ModItems.scrollFor(spell), rank));
                        }
                    }
                }
            })
            .build());

    private ModCreativeTabs() {}
}
