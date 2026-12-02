package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.ArcaneLegacy;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.lang.reflect.Field;

/**
 * プレイヤーの描画モデルを {@link CastingPlayerModel} に差し替える。
 * フィールド名は実行環境で変わるので、型（EntityModel）で探す。
 */
public final class CastingModels {
    private CastingModels() {}

    public static void apply(EntityRenderersEvent.AddLayers event) {
        replace(event.getSkin(PlayerSkin.Model.WIDE), event, false);
        replace(event.getSkin(PlayerSkin.Model.SLIM), event, true);
    }

    private static void replace(Object renderer, EntityRenderersEvent.AddLayers event, boolean slim) {
        if (!(renderer instanceof PlayerRenderer playerRenderer)) return;
        CastingPlayerModel model = new CastingPlayerModel(
                event.getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        for (Field field : LivingEntityRenderer.class.getDeclaredFields()) {
            if (field.getType() != EntityModel.class) continue;
            try {
                field.setAccessible(true);
                field.set(playerRenderer, model);
            } catch (ReflectiveOperationException | RuntimeException e) {
                ArcaneLegacy.LOGGER.warn("詠唱ポーズ用のモデルに差し替えられませんでした", e);
            }
            return;
        }
    }
}
