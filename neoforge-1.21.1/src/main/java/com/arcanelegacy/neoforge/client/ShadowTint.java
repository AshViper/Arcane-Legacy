package com.arcanelegacy.neoforge.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.shadow.ShadowArmy;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.Team;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * 影の軍団の見た目: 元の魔物の描画をそのまま使い、頂点の色を影の色（黒に近い紫）に染める。
 * 影かどうかはチーム {@link ShadowArmy#TEAM}（スコアボードはサーバーから届く）で見分ける。
 */
@EventBusSubscriber(modid = ArcaneLegacy.MOD_ID, value = Dist.CLIENT)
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
        public VertexConsumer addVertex(float x, float y, float z) {
            inner.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            inner.setColor(tint(r, R), tint(g, G), tint(b, B), a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            inner.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            inner.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            inner.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            inner.setNormal(x, y, z);
            return this;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                              float nx, float ny, float nz) {
            int a = color >>> 24;
            int r = tint((color >> 16) & 0xFF, R);
            int g = tint((color >> 8) & 0xFF, G);
            int b = tint(color & 0xFF, B);
            inner.addVertex(x, y, z, a << 24 | r << 16 | g << 8 | b, u, v, overlay, light, nx, ny, nz);
        }
    }
}
