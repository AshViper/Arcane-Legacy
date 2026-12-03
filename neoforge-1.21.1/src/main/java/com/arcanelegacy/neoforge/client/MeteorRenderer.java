package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.fx.BlackHoleMesh;
import com.arcanelegacy.fx.MeteorMesh;
import com.arcanelegacy.neoforge.entity.MeteorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** 形は common の {@link MeteorMesh}。岩を先に描いて奥行きを書き、その上に炎を加算で重ねる。 */
public class MeteorRenderer extends EntityRenderer<MeteorEntity> {
    public MeteorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MeteorEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        double age = entity.tickCount + partialTick;
        Matrix4f m = poseStack.last().pose();
        MeteorMesh.rock(out(buffers.getBuffer(RenderType.debugQuads()), m), age, entity.getYRot());
        MeteorMesh.light(out(buffers.getBuffer(RenderType.lightning()), m), age, entity.getYRot(), entity.getRadius());
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private static BlackHoleMesh.Out out(VertexConsumer vc, Matrix4f m) {
        return (x, y, z, r, g, b, a) -> vc.addVertex(m, x, y, z).setColor(r, g, b, a);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(MeteorEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
