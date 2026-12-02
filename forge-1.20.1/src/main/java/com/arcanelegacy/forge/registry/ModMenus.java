package com.arcanelegacy.forge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.menu.SpellBookMenu;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ArcaneLegacy.MOD_ID);

    /** 魔導書スクリーン。どちらの手の魔導書かを開くときに送る。 */
    public static final RegistryObject<MenuType<SpellBookMenu>> SPELL_BOOK = MENUS.register("spell_book",
            () -> IForgeMenuType.create((id, inventory, buf) -> new SpellBookMenu(id, inventory, buf.readEnum(InteractionHand.class))));

    private ModMenus() {}
}
