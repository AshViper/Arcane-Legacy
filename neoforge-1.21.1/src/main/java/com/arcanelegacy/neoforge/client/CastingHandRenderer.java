package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.spell.ClientCasting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** 一人称：詠唱中は利き腕を画面の前へ突き出して描く。 */
public final class CastingHandRenderer {
    private CastingHandRenderer() {}

    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isInvisible()
                || !ClientCasting.isPosing(player.getId(), player.level().getGameTime())) return;
        event.setCanceled(true);

        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        float f = right ? 1F : -1F;
        float time = player.tickCount + event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // 前へ・中央寄りへ突き出し、小さく震わせる
        pose.translate(-f * 0.18F, 0.16F + Mth.sin(time * 0.6F) * 0.008F, -0.22F);
        // ここから下はバニラの素手の腕と同じ配置
        pose.translate(f * 0.64F, -0.6F, -0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(f * 45F));
        pose.translate(f * -1F, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(f * 120F));
        pose.mulPose(Axis.XP.rotationDegrees(200F));
        pose.mulPose(Axis.YP.rotationDegrees(f * -135F));
        pose.translate(f * 5.6F, 0F, 0F);
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().<LocalPlayer>getRenderer(player);
        if (right) renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        else renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        pose.popPose();
    }
}
