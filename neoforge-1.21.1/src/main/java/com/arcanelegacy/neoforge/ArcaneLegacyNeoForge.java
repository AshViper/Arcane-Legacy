package com.arcanelegacy.neoforge;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.client.ArcaneLegacyNeoForgeClient;
import com.arcanelegacy.neoforge.magic.AuraHandler;
import com.arcanelegacy.neoforge.magic.CooldownHandler;
import com.arcanelegacy.neoforge.magic.ManaHandler;
import com.arcanelegacy.neoforge.network.ModNetwork;
import com.arcanelegacy.neoforge.registry.ModCreativeTabs;
import com.arcanelegacy.neoforge.registry.ModEffects;
import com.arcanelegacy.neoforge.registry.ModMenus;
import com.arcanelegacy.neoforge.registry.ModParticles;
import com.arcanelegacy.neoforge.registry.ModEntities;
import com.arcanelegacy.neoforge.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ArcaneLegacy.MOD_ID)
public final class ArcaneLegacyNeoForge {
    public ArcaneLegacyNeoForge(IEventBus modBus) {
        ArcaneLegacy.init(new NeoForgePlatformHelper());
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModMenus.MENUS.register(modBus);
        com.arcanelegacy.neoforge.registry.ModRecipes.SERIALIZERS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        com.arcanelegacy.neoforge.shadow.ShadowParticleTypes.register(modBus);
        com.arcanelegacy.neoforge.shadow.ShadowArmy.register();
        ModCreativeTabs.TABS.register(modBus);
        if (FMLEnvironment.dist.isClient()) ArcaneLegacyNeoForgeClient.init(modBus);
        NeoForge.EVENT_BUS.register(ManaHandler.class);
        NeoForge.EVENT_BUS.register(AuraHandler.class);
        NeoForge.EVENT_BUS.register(com.arcanelegacy.neoforge.magic.FlairTicker.class);
        NeoForge.EVENT_BUS.register(CooldownHandler.class);
        NeoForge.EVENT_BUS.register(com.arcanelegacy.neoforge.magic.TimeHandler.class);
        NeoForge.EVENT_BUS.register(com.arcanelegacy.neoforge.magic.ExplosionSequence.class);
        NeoForge.EVENT_BUS.register(com.arcanelegacy.neoforge.magic.VfxCommand.class);
        NeoForge.EVENT_BUS.register(com.arcanelegacy.neoforge.magic.PressHandler.class);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(com.arcanelegacy.neoforge.network.ShadowNet::register);
    }
}
