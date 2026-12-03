package com.arcanelegacy.forge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.effect.MagicCircleRules;
import com.arcanelegacy.fx.BlackHoleMesh;
import com.arcanelegacy.fx.CastCircleMesh;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.forge.entity.MagicCircleEntity;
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

/**
 * 魔法陣を、向いている方向に垂直な光る板として描く。外円は属性ごとの魔法陣の絵、
 * 少し手前に逆回転する属性の紋章（粒子の sigil の絵）を重ねる。絵に色があるので頂点色は白。
 */
public class MagicCircleRenderer extends EntityRenderer<MagicCircleEntity> {
    private static final ResourceLocation[] OUTER = new ResourceLocation[Element.values().length];
    private static final ResourceLocation[] INNER = new ResourceLocation[Element.values().length];

    static {
        for (Element e : Element.values()) {
            String n = e.name().toLowerCase(java.util.Locale.ROOT);
            OUTER[e.ordinal()] = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/entity/magic_circle_" + n + ".png");
            INNER[e.ordinal()] = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/particle/" + n + "_sigil.png");
        }
    }
    private static final int FULL_BRIGHT = 0xF000F0;

    public MagicCircleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MagicCircleEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        float age = entity.tickCount + partialTick;
        float alpha = MagicCircleRules.alpha(age, entity.getReleaseTick());
        if (alpha <= 0) return;
        boolean ground = entity.getXRot() >= 89F;
        int tier = entity.getTier();
        float size = MagicCircleRules.radius(tier, ground) * MagicCircleRules.scale(age, entity.getReleaseTick());
        int el = entity.getElement().ordinal();
        // 目の前の魔法陣（一人称の自分のもの）は、先が見えるよう小さく薄くする
        if (!ground && entityRenderDispatcher.distanceToSqr(entity) < 2.5 * 2.5) {
            alpha *= 0.4F;
            size *= 0.65F;
        }
        float spin = age * MagicCircleRules.SPIN_DEG_PER_TICK;

        // entityTranslucentEmissive は深度を書かないため、後から描かれる水などの半透明ブロックに上書きされて欠ける。
        // 深度を書く entityTranslucent を使い、明るさは FULL_BRIGHT の光源値で出す。
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
        quad(poseStack, buffers.getBuffer(RenderType.entityTranslucent(OUTER[el])), size, 1F, 1F, 1F, alpha);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0, 0, 0.15);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-spin * 1.6F));
        quad(poseStack, buffers.getBuffer(RenderType.entityTranslucent(INNER[el])), size * 0.5F, 1F, 1F, 1F, alpha);
        poseStack.popPose();

        // 規模に応じた光の線画。地面の陣はローカルの -Z が上
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = poseStack.last().pose();
        BlackHoleMesh.Out out = (x, y, z, r, g, b, a) -> vc.vertex(m, x, y, z).color(r, g, b, a).endVertex();
        CastCircleMesh.draw(out, tier, entity.getColor(), age, entity.getReleaseTick(), size, alpha, ground ? -1F : 1F);

        poseStack.popPose();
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
                .uv2(FULL_BRIGHT).normal(n, 0, 0, nz).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(MagicCircleEntity entity) {
        return OUTER[entity.getElement().ordinal()];
    }
}
