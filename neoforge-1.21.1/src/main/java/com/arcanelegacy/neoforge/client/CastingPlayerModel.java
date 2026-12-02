package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.spell.ClientCasting;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** 詠唱中は利き腕を視線の向きへ突き出すプレイヤーモデル。 */
public class CastingPlayerModel extends PlayerModel<AbstractClientPlayer> {
    public CastingPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // ageInTicks が 0 なのは一人称の腕の描画。そちらは CastingHandRenderer が姿勢を決める
        if (ageInTicks == 0F || !ClientCasting.isPosing(player.getId(), player.level().getGameTime())) return;
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart arm = right ? rightArm : leftArm;
        arm.xRot = -Mth.HALF_PI + head.xRot + Mth.sin(ageInTicks * 0.6F) * 0.04F;
        arm.yRot = head.yRot + (right ? -0.08F : 0.08F);
        arm.zRot = Mth.cos(ageInTicks * 0.45F) * 0.04F;
        (right ? rightSleeve : leftSleeve).copyFrom(arm);
    }
}
