package com.arcanelegacy.forge.client;

import com.arcanelegacy.forge.shadow.ShadowArmy;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.scores.Team;

/**
 * GeckoLib の mob を影の色に染める。GeckoLib のクラスを参照するので、入っているときだけ読み込む
 * （登録はクライアントの初期化で行う）。
 */
final class ShadowGeoTint {

    private ShadowGeoTint() {
    }

    /**
     * GeckoLib のモデル（専用ボス・他の MOD の mob）は RenderLivingEvent が来ないので、GeckoLib の描画前の知らせで
     * 止めて、残りの手順（層・本体・後処理）を色を掛けたバッファで自分で行う。姿勢・大きさの準備（preRender）は済んでいる
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void onRenderGeo(software.bernie.geckolib.event.GeoRenderEvent.Entity.Pre event) {
        net.minecraft.world.entity.Entity entity = event.getEntity();
        Team team = entity == null ? null : entity.getTeam();
        if (team == null || !ShadowArmy.TEAM.equals(team.getName())) {
            return;
        }
        event.setCanceled(true);
        MultiBufferSource source = event.getBufferSource();
        MultiBufferSource tinted = type -> new ShadowTint.Tinted(source.getBuffer(type));
        GEO_RENDER.render(event.getRenderer(), event.getPoseStack(), entity, event.getModel(), tinted,
                event.getPartialTick(), event.getPackedLight());
    }

    @FunctionalInterface
    private interface GeoRender {
        void render(software.bernie.geckolib.renderer.GeoEntityRenderer r, com.mojang.blaze3d.vertex.PoseStack pose,
                    Object anim, software.bernie.geckolib.cache.object.BakedGeoModel model, MultiBufferSource source,
                    float pt, int light);
    }

    /** GeckoLib の defaultRender の後半と同じ手順（1.20.1 の GeckoLib は色を float の RGBA で渡す） */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final GeoRender GEO_RENDER = (r, pose, anim, model, source, pt, light) -> {
        var a = (software.bernie.geckolib.core.animatable.GeoAnimatable) anim;
        var type = r.getRenderType(a, r.getTextureLocation(a), source, pt);
        VertexConsumer buffer = type == null ? null : source.getBuffer(type);
        int overlay = r.getPackedOverlay(a, 0, pt);
        var c = r.getRenderColor(a, pt, light);
        float red = c.getRedFloat();
        float green = c.getGreenFloat();
        float blue = c.getBlueFloat();
        float alpha = c.getAlphaFloat();
        r.preApplyRenderLayers(pose, a, model, type, source, buffer, pt, light, overlay);
        r.actuallyRender(pose, a, model, type, source, buffer, false, pt, light, overlay, red, green, blue, alpha);
        r.applyRenderLayers(pose, a, model, type, source, buffer, pt, light, overlay);
        r.postRender(pose, a, model, source, buffer, false, pt, light, overlay, red, green, blue, alpha);
    };
}
