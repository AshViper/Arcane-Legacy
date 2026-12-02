package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.entity.ArcaneFireballEntity;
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
        PoseStack.Pose m = poseStack.last();
        vertex(vc, m, -s, -s, 0, 1, r, g, b, a);
        vertex(vc, m, s, -s, 1, 1, r, g, b, a);
        vertex(vc, m, s, s, 1, 0, r, g, b, a);
        vertex(vc, m, -s, s, 0, 0, r, g, b, a);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose m, float x, float y, float u, float v,
                               float r, float g, float b, float a) {
        vc.addVertex(m, x, y, 0).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT).setNormal(m, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(ArcaneFireballEntity entity) {
        return CORE;
    }
}
