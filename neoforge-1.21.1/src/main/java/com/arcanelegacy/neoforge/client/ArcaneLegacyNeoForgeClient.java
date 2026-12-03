package com.arcanelegacy.neoforge.client;

import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import com.arcanelegacy.neoforge.registry.ModMenus;
import com.arcanelegacy.neoforge.registry.ModParticles;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.arcanelegacy.neoforge.registry.ModEntities;
import net.neoforged.bus.api.IEventBus;
import com.arcanelegacy.ArcaneLegacy;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** クライアント専用の登録。サーバーでは読み込まない。 */
public final class ArcaneLegacyNeoForgeClient {
    private ArcaneLegacyNeoForgeClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ArcaneLegacyNeoForgeClient::registerRenderers);
        modBus.addListener(ArcaneLegacyNeoForgeClient::registerParticles);
        modBus.addListener(ModKeys::register);
        modBus.addListener(TimeStopSphere::registerShaders);
        modBus.addListener(CastingModels::apply);
        modBus.addListener(ArcaneLegacyNeoForgeClient::registerOverlays);
        modBus.addListener(ArcaneLegacyNeoForgeClient::registerScreens);
        if (net.neoforged.fml.ModList.get().isLoaded("geckolib")) {
            NeoForge.EVENT_BUS.addListener(ShadowGeoTint::onRenderGeo);
        }
        NeoForge.EVENT_BUS.addListener(ModKeys::onClientTick);
        NeoForge.EVENT_BUS.addListener(TimeStopSphere::onRenderStage);
        NeoForge.EVENT_BUS.addListener(ScreenShockEffect::shakeCamera);
        NeoForge.EVENT_BUS.addListener(CastingHandRenderer::onRenderHand);
        NeoForge.EVENT_BUS.addListener(CreativeTabRows::onRender);
        NeoForge.EVENT_BUS.addListener(CreativeTabRows::onForeground);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SPELL_BOOK.get(), SpellBookScreen::new);
    }

    private static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "spell_hud"),
                (graphics, delta) -> SpellHud.render(graphics, graphics.guiWidth(), graphics.guiHeight(),
                        delta.getGameTimeDeltaPartialTick(true)));
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "screen_shock"),
                (graphics, delta) -> ScreenShockEffect.flash(graphics, graphics.guiWidth(), graphics.guiHeight()));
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
