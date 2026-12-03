package com.arcanelegacy.forge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.fx.DomainVfx;
import com.arcanelegacy.fx.DomainVfxParams;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.forge.entity.DomainCircleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** 配置と動きは common の {@link DomainVfx}。属性ごとの魔法陣の絵を光る板として描く。 */
public class DomainCircleRenderer extends EntityRenderer<DomainCircleEntity> {
    private static final ResourceLocation[] OUTER = new ResourceLocation[Element.values().length];

    static {
        for (Element e : Element.values()) {
            String n = e.name().toLowerCase(java.util.Locale.ROOT);
            OUTER[e.ordinal()] = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/entity/magic_circle_" + n + ".png");
        }
    }
    private static final int FULL_BRIGHT = 0xF000F0;

    public DomainCircleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(DomainCircleEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        int el = entity.getElement().ordinal();
        float age = entity.tickCount + partialTick;
        DomainVfx.circles((giant, x, y, z, yaw, tilt, spin, size, alpha) -> {
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
            poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
            // 薄すぎる画素は描画側で捨てられるので、点き始めと消え際は急に切り替わる
            quad(poseStack, buffers.getBuffer(RenderType.entityTranslucent(OUTER[el])), size, 1F, 1F, 1F, alpha);
            poseStack.popPose();
        }, age, entity.getDuration());
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = poseStack.last().pose();
        DomainVfx.motes((x, y, z, r, g, b, a) -> vc.vertex(m, x, y, z).color(r, g, b, a).endVertex(),
                DomainVfxParams.MOTE_COLORS[el], age, entity.getDuration());
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    /** 表裏両面に描く */
    private static void quad(PoseStack poseStack, VertexConsumer vc, float s, float r, float g, float b, float a) {
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        vertex(vc, m, n, -s, -s, 0, 1, r, g, b, a, 1);
        vertex(vc, m, n, s, -s, 1, 1, r, g, b, a, 1);
        vertex(vc, m, n, s, s, 1, 0, r, g, b, a, 1);
        vertex(vc, m, n, -s, s, 0, 0, r, g, b, a, 1);
        vertex(vc, m, n, -s, s, 0, 0, r, g, b, a, -1);
        vertex(vc, m, n, s, s, 1, 0, r, g, b, a, -1);
        vertex(vc, m, n, s, -s, 1, 1, r, g, b, a, -1);
        vertex(vc, m, n, -s, -s, 0, 1, r, g, b, a, -1);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v,
                               float r, float g, float b, float a, float nz) {
        vc.vertex(m, x, y, 0).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(DomainCircleEntity entity) {
        return OUTER[entity.getElement().ordinal()];
    }
}
