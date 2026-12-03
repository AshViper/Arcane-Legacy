package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.fx.NatureMesh;
import com.arcanelegacy.neoforge.entity.NatureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** 形は common の {@link NatureMesh}。テクスチャを貼った不透明の面として描く。 */
public class NatureRenderer extends EntityRenderer<NatureEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("arcanelegacy", "textures/entity/nature.png");

    public NatureRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NatureEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        Entity followed = entity.getFollowed();
        if (followed != null) {
            // 相手の滑らかな位置に合わせて、遅れて付いてこないようにする
            Vec3 d = followed.getPosition(partialTick).subtract(entity.getPosition(partialTick));
            poseStack.translate(d.x, d.y, d.z);
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        // 暗い場所でも形が分かるように、明るさに下限を付ける
        int light = LightTexture.pack(Math.max(6, LightTexture.block(packedLight)), LightTexture.sky(packedLight));
        NatureMesh.Out out = (x, y, z, u, v, r, g, b) -> vc.addVertex(m, x, y, z).setColor(r, g, b, 1F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0F, 1F, 0F);
        NatureMesh.draw(out, entity.getKind(), entity.tickCount + partialTick, entity.getDuration(), entity.getRadius(),
                entity.getTargetWidth(), entity.getTargetHeight());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(NatureEntity entity) {
        return TEXTURE;
    }
}
