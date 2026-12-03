package com.arcanelegacy.forge.client;

import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import com.arcanelegacy.forge.registry.ModMenus;
import com.arcanelegacy.forge.registry.ModParticles;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import com.arcanelegacy.forge.registry.ModEntities;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** クライアント専用の登録。サーバーでは読み込まない。 */
public final class ArcaneLegacyForgeClient {
    private ArcaneLegacyForgeClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ArcaneLegacyForgeClient::registerRenderers);
        modBus.addListener(ArcaneLegacyForgeClient::registerParticles);
        modBus.addListener(ModKeys::register);
        modBus.addListener(TimeStopSphere::registerShaders);
        modBus.addListener(CastingModels::apply);
        modBus.addListener(ArcaneLegacyForgeClient::registerOverlays);
        modBus.addListener(ArcaneLegacyForgeClient::registerScreens);
        if (net.minecraftforge.fml.ModList.get().isLoaded("geckolib")) {
            MinecraftForge.EVENT_BUS.addListener(ShadowGeoTint::onRenderGeo);
        }
        MinecraftForge.EVENT_BUS.addListener(ModKeys::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(TimeStopSphere::onRenderStage);
        MinecraftForge.EVENT_BUS.addListener(ScreenShockEffect::shakeCamera);
        MinecraftForge.EVENT_BUS.addListener(CastingHandRenderer::onRenderHand);
        MinecraftForge.EVENT_BUS.addListener(CreativeTabRows::onRender);
        MinecraftForge.EVENT_BUS.addListener(CreativeTabRows::onForeground);
    }

    private static void registerScreens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModMenus.SPELL_BOOK.get(), SpellBookScreen::new));
    }

    private static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "spell_hud",
                (gui, graphics, partialTick, width, height) -> SpellHud.render(graphics, width, height, partialTick));
        event.registerAboveAll("screen_shock",
                (gui, graphics, partialTick, width, height) -> ScreenShockEffect.flash(graphics, width, height));
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MAGIC_CIRCLE.get(), MagicCircleRenderer::new);
        event.registerEntityRenderer(ModEntities.ARCANE_FIREBALL.get(), ArcaneFireballRenderer::new);
        event.registerEntityRenderer(ModEntities.AQUA_BOLT.get(), AquaBoltRenderer::new);
        event.registerEntityRenderer(ModEntities.BLACK_HOLE.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(ModEntities.CLOCK.get(), ClockRenderer::new);
        event.registerEntityRenderer(ModEntities.NATURE.get(), NatureRenderer::new);
        event.registerEntityRenderer(ModEntities.METEOR.get(), MeteorRenderer::new);
        event.registerEntityRenderer(ModEntities.JUDGMENT.get(), JudgmentRenderer::new);
        event.registerEntityRenderer(ModEntities.DOMAIN_CIRCLE.get(), DomainCircleRenderer::new);
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        for (com.arcanelegacy.spell.Element e : com.arcanelegacy.spell.Element.values()) {
            for (com.arcanelegacy.fx.FxSprite s : com.arcanelegacy.fx.FxSprite.values()) {
                event.registerSpriteSet(ModParticles.fx(e, s), sprites -> MagicParticle.provider(sprites, e, s));
            }
        }
    }
}
