package com.arcanelegacy.forge.magic;

import com.arcanelegacy.spell.PressRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** 重圧で押さえつけられている間は跳べないようにする。 */
public final class PressHandler {
    private PressHandler() {}

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity e = event.getEntity();
        long left = e.getPersistentData().getLong(PressRules.PINNED_KEY) - e.level().getGameTime();
        // 長すぎる値は別の世界の時刻なので無視する
        if (left > 0 && left <= 2) e.setDeltaMovement(0, 0, 0);
    }
}
