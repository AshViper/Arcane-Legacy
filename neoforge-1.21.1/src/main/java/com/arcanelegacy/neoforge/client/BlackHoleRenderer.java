package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.fx.BlackHoleMesh;
import com.arcanelegacy.neoforge.entity.BlackHoleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** 形は common の {@link BlackHoleMesh}。黒い影を先に描いて奥行きを書き、その上に光を加算で重ねる。 */
public class BlackHoleRenderer extends EntityRenderer<BlackHoleEntity> {
    public BlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BlackHoleEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        double age = entity.tickCount + partialTick;
        Matrix4f m = poseStack.last().pose();
        Vec3 toCamera = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick));
        BlackHoleMesh.shadow(out(buffers.getBuffer(RenderType.debugQuads()), m), age, entity.getDuration());
        BlackHoleMesh.light(out(buffers.getBuffer(RenderType.lightning()), m), age, entity.getDuration(),
                toCamera.x, toCamera.y, toCamera.z);
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private static BlackHoleMesh.Out out(VertexConsumer vc, Matrix4f m) {
        return (x, y, z, r, g, b, a) -> vc.addVertex(m, x, y, z).setColor(r, g, b, a);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(BlackHoleEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
