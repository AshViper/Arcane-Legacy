package com.arcanelegacy.forge;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.client.ArcaneLegacyForgeClient;
import com.arcanelegacy.forge.magic.AuraHandler;
import com.arcanelegacy.forge.magic.CooldownHandler;
import com.arcanelegacy.forge.magic.ManaHandler;
import com.arcanelegacy.forge.network.ModNetwork;
import com.arcanelegacy.forge.registry.ModCreativeTabs;
import com.arcanelegacy.forge.registry.ModEffects;
import com.arcanelegacy.forge.registry.ModMenus;
import com.arcanelegacy.forge.registry.ModParticles;
import com.arcanelegacy.forge.registry.ModEntities;
import com.arcanelegacy.forge.registry.ModItems;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(ArcaneLegacy.MOD_ID)
public final class ArcaneLegacyForge {
    public ArcaneLegacyForge(FMLJavaModLoadingContext context) {
        ArcaneLegacy.init(new ForgePlatformHelper());
        IEventBus modBus = context.getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModMenus.MENUS.register(modBus);
        com.arcanelegacy.forge.registry.ModRecipes.SERIALIZERS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        com.arcanelegacy.forge.shadow.ShadowParticleTypes.register(modBus);
        com.arcanelegacy.forge.shadow.ShadowArmy.register();
        ModCreativeTabs.TABS.register(modBus);
        if (FMLEnvironment.dist.isClient()) ArcaneLegacyForgeClient.init(modBus);
        MinecraftForge.EVENT_BUS.register(ManaHandler.class);
        MinecraftForge.EVENT_BUS.register(AuraHandler.class);
        MinecraftForge.EVENT_BUS.register(com.arcanelegacy.forge.magic.FlairTicker.class);
        MinecraftForge.EVENT_BUS.register(CooldownHandler.class);
        MinecraftForge.EVENT_BUS.register(com.arcanelegacy.forge.magic.TimeHandler.class);
        MinecraftForge.EVENT_BUS.register(com.arcanelegacy.forge.magic.ExplosionSequence.class);
        MinecraftForge.EVENT_BUS.register(com.arcanelegacy.forge.magic.VfxCommand.class);
        MinecraftForge.EVENT_BUS.register(com.arcanelegacy.forge.magic.PressHandler.class);
        ModNetwork.register();
    }
}
