package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.fx.ClockMesh;
import com.arcanelegacy.neoforge.entity.ClockEntity;
import com.arcanelegacy.spell.TimeRules;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.io.IOException;

/**
 * 時間停止の球の中に写っているものだけを白黒にする（外から見ても球の中だけ）。
 * ワールドを描き終えた直後（手と HUD の前）に、色と奥行きの写しを作ってから専用シェーダーで描き直す。
 */
final class TimeStopSphere {
    private static ShaderInstance shader;
    private static RenderTarget copy;

    private TimeStopSphere() {}

    static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "time_stop"), DefaultVertexFormat.POSITION),
                    s -> shader = s);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || shader == null) return;
        Matrix4f inverse = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ClockEntity clock) || clock.getKind() != ClockMesh.Kind.STOP) continue;
            double radius = TimeRules.grayRadius(clock.tickCount + event.getPartialTick().getGameTimeDeltaPartialTick(false), clock.getDuration(), ClockMesh.FREEZE_TICK);
            if (radius <= 0.05) continue;
            if (inverse == null) inverse = (new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix())).invert();
            Vec3 center = clock.position().subtract(event.getCamera().getPosition());
            apply(mc.getMainRenderTarget(), inverse, center, (float) radius);
        }
    }

    private static void apply(RenderTarget main, Matrix4f inverse, Vec3 center, float radius) {
        int w = main.width, h = main.height;
        if (copy == null || copy.width != w || copy.height != h || copy.isStencilEnabled() != main.isStencilEnabled()) {
            if (copy != null) copy.destroyBuffers();
            copy = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            // 奥行きの形式が違うと写せないので、本体に合わせる
            if (main.isStencilEnabled()) copy.enableStencil();
        }
        // 読みながら同じ所には書けないので、色と奥行きを写しておく
        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, 16384 | 256, 9728);
        main.bindWrite(false);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShader(() -> shader);
        shader.setSampler("ColorSampler", copy.getColorTextureId());
        shader.setSampler("DepthSampler", copy.getDepthTextureId());
        shader.safeGetUniform("InvViewProj").set(inverse);
        shader.safeGetUniform("Center").set((float) center.x, (float) center.y, (float) center.z);
        shader.safeGetUniform("Radius").set(radius);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(-1, -1, 0);
        b.addVertex(1, -1, 0);
        b.addVertex(1, 1, 0);
        b.addVertex(-1, 1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
