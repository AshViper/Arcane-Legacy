package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.fx.ScreenShock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** 大爆発の画面の閃光とカメラの揺れ（強さは common の ScreenShock）。 */
public final class ScreenShockEffect {
    private ScreenShockEffect() {}

    static void flash(GuiGraphics graphics, int width, int height) {
        Vec3 c = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        int color = ScreenShock.flashColor(c.x, c.y, c.z);
        if (color != 0) graphics.fill(0, 0, width, height, color);
    }

    static void shakeCamera(ViewportEvent.ComputeCameraAngles event) {
        Vec3 c = event.getCamera().getPosition();
        event.setPitch(event.getPitch() + ScreenShock.shake(0, c.x, c.y, c.z));
        event.setYaw(event.getYaw() + ScreenShock.shake(1, c.x, c.y, c.z));
        event.setRoll(event.getRoll() + ScreenShock.shake(2, c.x, c.y, c.z));
    }
}
