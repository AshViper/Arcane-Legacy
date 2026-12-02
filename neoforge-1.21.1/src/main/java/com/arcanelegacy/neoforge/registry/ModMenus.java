package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.menu.SpellBookMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ArcaneLegacy.MOD_ID);

    /** 魔導書スクリーン。どちらの手の魔導書かを開くときに送る。 */
    public static final DeferredHolder<MenuType<?>, MenuType<SpellBookMenu>> SPELL_BOOK = MENUS.register("spell_book",
            () -> IMenuTypeExtension.create((id, inventory, buf) -> new SpellBookMenu(id, inventory, buf.readEnum(InteractionHand.class))));

    private ModMenus() {}
}
