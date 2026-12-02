package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Arcane Legacy 専用のクリエイティブタブ。新しいアイテムは displayItems に追加する。 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArcaneLegacy.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.arcanelegacy"))
            .icon(() -> new ItemStack(ModItems.SPELL_BOOK.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.SPELL_BOOK.get());
                output.accept(ModItems.FIREBALL_SCROLL.get());
                output.accept(ModItems.PROMINENCE_SCROLL.get());
                output.accept(ModItems.BURNING_SCROLL.get());
                output.accept(ModItems.AQUA_BOLT_SCROLL.get());
                output.accept(ModItems.AQUA_VEIL_SCROLL.get());
                output.accept(ModItems.GEYSER_SCROLL.get());
                output.accept(ModItems.THUNDERBOLT_SCROLL.get());
                output.accept(ModItems.REGROWTH_SCROLL.get());
                output.accept(ModItems.RADIANCE_SCROLL.get());
                output.accept(ModItems.SHADOW_BIND_SCROLL.get());
                output.accept(ModItems.BLAST_SCROLL.get());
                output.accept(ModItems.EXPLOSION_SCROLL.get());
                output.accept(ModItems.GALE_SCROLL.get());
                output.accept(ModItems.TAILWIND_SCROLL.get());
            })
            .build());

    private ModCreativeTabs() {}
}
