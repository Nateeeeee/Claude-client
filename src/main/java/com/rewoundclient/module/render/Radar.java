package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A small map of nearby players, turned so the top is the way you face. */
public class Radar extends Module {

    private final NumberSetting range = add(new NumberSetting("Range", 40, 10, 100, 5));
    private final NumberSetting size = add(new NumberSetting("Size", 70, 40, 120, 5));
    private final NumberSetting x = add(new NumberSetting("X", 4, 0, 600, 2));
    private final NumberSetting y = add(new NumberSetting("Y", 50, 0, 400, 2));

    public Radar() {
        super("Radar", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) {
            return;
        }
        int left = (int) x.get();
        int top = (int) y.get();
        int side = (int) size.get();
        int half = side / 2;
        Gui.drawRect(left, top, left + side, top + side, 0x90000000);
        Gui.drawRect(left, top, left + side, top + 1, 0xFF000000 | Theme.color(0));
        Gui.drawRect(left + half, top + 1, left + half + 1, top + side, 0x30FFFFFF);
        Gui.drawRect(left, top + half, left + side, top + half + 1, 0x30FFFFFF);
        Gui.drawRect(left + half - 1, top + half - 1, left + half + 2, top + half + 2, 0xFFFFFFFF);
        double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
        for (EntityPlayer other : mc.theWorld.playerEntities) {
            if (!Targets.visible(other, true, false, true)) {
                continue;
            }
            double dx = other.posX - mc.thePlayer.posX;
            double dz = other.posZ - mc.thePlayer.posZ;
            double across = -(dx * Math.cos(yaw) + dz * Math.sin(yaw));
            double ahead = dz * Math.cos(yaw) - dx * Math.sin(yaw);
            double scale = half / range.get();
            int px = left + half + (int) Math.max(-half + 2, Math.min(half - 2, across * scale));
            int py = top + half - (int) Math.max(-half + 2, Math.min(half - 2, ahead * scale));
            Gui.drawRect(px - 1, py - 1, px + 2, py + 2, 0xFF000000 | Targets.teamColor(other));
        }
    }
}
