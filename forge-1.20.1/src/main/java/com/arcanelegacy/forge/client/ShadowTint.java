package com.arcanelegacy.forge.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.shadow.ShadowArmy;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.Team;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 影の軍団の見た目: 元の魔物の描画をそのまま使い、頂点の色を影の色（黒に近い紫）に染める。
 * 影かどうかはチーム {@link ShadowArmy#TEAM}（スコアボードはサーバーから届く）で見分ける。
 */
@Mod.EventBusSubscriber(modid = ArcaneLegacy.MOD_ID, value = Dist.CLIENT)
public final class ShadowTint {

    private static final float R = 0.20f;
    private static final float G = 0.13f;
    private static final float B = 0.32f;

    private static boolean rendering;

    private ShadowTint() {
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (rendering) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Team team = entity.getTeam();
        if (team == null || !ShadowArmy.TEAM.equals(team.getName())) {
            return;
        }
        event.setCanceled(true);
        MultiBufferSource source = event.getMultiBufferSource();
        MultiBufferSource tinted = type -> new Tinted(source.getBuffer(type));
        float yaw = Mth.lerp(event.getPartialTick(), entity.yRotO, entity.getYRot());
        rendering = true;
        try {
            ((net.minecraft.client.renderer.entity.LivingEntityRenderer) event.getRenderer())
                    .render(entity, yaw, event.getPartialTick(), event.getPoseStack(), tinted, event.getPackedLight());
        } finally {
            rendering = false;
        }
    }

    private static int tint(int c, float f) {
        return Math.max(0, Math.min(255, Math.round(c * f)));
    }

    /** 色だけを掛けて、残りはそのまま渡す */
    record Tinted(VertexConsumer inner) implements VertexConsumer {

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            inner.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            inner.color(tint(r, R), tint(g, G), tint(b, B), a);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            inner.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            inner.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            inner.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            inner.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            inner.endVertex();
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
            inner.defaultColor(tint(r, R), tint(g, G), tint(b, B), a);
        }

        @Override
        public void unsetDefaultColor() {
            inner.unsetDefaultColor();
        }

        @Override
        public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v,
                           int overlay, int light, float nx, float ny, float nz) {
            inner.vertex(x, y, z, r * R, g * G, b * B, a, u, v, overlay, light, nx, ny, nz);
        }
    }
}
