package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.fx.BlackHoleMesh;
import com.arcanelegacy.fx.JudgmentMesh;
import com.arcanelegacy.neoforge.entity.JudgmentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** 形は common の {@link JudgmentMesh}。 */
public class JudgmentRenderer extends EntityRenderer<JudgmentEntity> {
    public JudgmentRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(JudgmentEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        Matrix4f m = poseStack.last().pose();
        JudgmentMesh.draw(out(buffers.getBuffer(RenderType.lightning()), m), entity.tickCount + partialTick);
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private static BlackHoleMesh.Out out(VertexConsumer vc, Matrix4f m) {
        return (x, y, z, r, g, b, a) -> vc.addVertex(m, x, y, z).setColor(r, g, b, a);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(JudgmentEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
