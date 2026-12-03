package com.arcanelegacy.forge.client;

import com.arcanelegacy.fx.BlackHoleMesh;
import com.arcanelegacy.fx.ClockMesh;
import com.arcanelegacy.forge.entity.ClockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** 形と動きは common の {@link ClockMesh}。光る線画として加算合成で描く。 */
public class ClockRenderer extends EntityRenderer<ClockEntity> {
    public ClockRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ClockEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        Vec3 origin = entity.getPosition(partialTick);
        Entity followed = entity.getFollowed();
        if (followed != null) {
            // 相手の滑らかな位置に合わせて、遅れて付いてこないようにする
            Vec3 d = followed.getPosition(partialTick).subtract(origin);
            poseStack.translate(d.x, d.y, d.z);
        }
        if (entity.getKind() == ClockMesh.Kind.DECAY) {
            // 立てた文字盤は常にカメラを向く
            Vec3 c = entityRenderDispatcher.camera.getPosition().subtract(origin);
            poseStack.mulPose(Axis.YP.rotation((float) Math.atan2(c.x, c.z)));
        } else {
            // 12 時が術者の向いていた方向になる
            poseStack.mulPose(Axis.YP.rotationDegrees(180F - entity.getYRot()));
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = poseStack.last().pose();
        BlackHoleMesh.Out out = (x, y, z, r, g, b, a) -> vc.vertex(m, x, y, z).color(r, g, b, a).endVertex();
        ClockMesh.draw(out, entity.getKind(), entity.tickCount + partialTick, entity.getDuration(), entity.getRadius());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(ClockEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
