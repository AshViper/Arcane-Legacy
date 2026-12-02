package com.arcanelegacy.forge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.entity.ArcaneFireballEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** ファイアーボールを、脈打つ光輪と回転するドット絵の芯の2枚の板（常にカメラ向き）で描く。 */
public class ArcaneFireballRenderer extends EntityRenderer<ArcaneFireballEntity> {
    private static final ResourceLocation CORE =
            ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/particle/fire_core.png");
    private static final ResourceLocation GLOW =
            ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/entity/soft_glow.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    public ArcaneFireballRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected int getBlockLightLevel(ArcaneFireballEntity entity, net.minecraft.core.BlockPos pos) {
        return 15;
    }

    @Override
    public void render(ArcaneFireballEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        float age = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2, 0);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180F));

        float pulse = 1F + 0.12F * Mth.sin(age * 0.9F);
        quad(poseStack, buffers.getBuffer(RenderType.entityTranslucent(GLOW)), 0.9F * pulse, 1F, 0.5F, 0.12F, 0.85F);

        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 25F));
        quad(poseStack, buffers.getBuffer(RenderType.entityTranslucent(CORE)), 0.42F, 1F, 1F, 1F, 1F);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private static void quad(PoseStack poseStack, VertexConsumer vc, float s, float r, float g, float b, float a) {
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        vertex(vc, m, n, -s, -s, 0, 1, r, g, b, a);
        vertex(vc, m, n, s, -s, 1, 1, r, g, b, a);
        vertex(vc, m, n, s, s, 1, 0, r, g, b, a);
        vertex(vc, m, n, -s, s, 0, 0, r, g, b, a);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v,
                               float r, float g, float b, float a) {
        vc.vertex(m, x, y, 0).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(ArcaneFireballEntity entity) {
        return CORE;
    }
}
