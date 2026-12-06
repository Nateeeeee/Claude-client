package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** A cone hat in the theme colours. Your own shows in third person. */
public class ChinaHat extends Module {

    private final BooleanSetting others = add(new BooleanSetting("Others", false));

    public ChinaHat() {
        super("ChinaHat", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw.begin(2.0F);
        // Hidden by walls, unlike the other world drawings.
        net.minecraft.client.renderer.GlStateManager.enableDepth();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            boolean self = player == mc.thePlayer;
            if (self ? mc.gameSettings.thirdPersonView == 0 : !others.get() || !Targets.visible(player, true, false, false)) {
                continue;
            }
            Vec3 pos = Draw.at(player, event.partialTicks);
            double brim = pos.yCoord + player.height + (player.isSneaking() ? -0.1 : 0.05);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            Esp.paint(Theme.color(0), 0.85F);
            Draw.vertex(pos.xCoord, brim + 0.3, pos.zCoord);
            for (int i = 0; i <= 40; i++) {
                double angle = Math.PI * 2.0 * i / 40;
                Esp.paint(Theme.color(i % 40 / 3), 0.4F);
                Draw.vertex(pos.xCoord + Math.cos(angle) * 0.65, brim, pos.zCoord + Math.sin(angle) * 0.65);
            }
            GL11.glEnd();
            Draw.ring(pos.xCoord, brim, pos.zCoord, 0.65, Theme.color(0), 1.0F);
        }
        GL11.glShadeModel(GL11.GL_FLAT);
        Draw.end();
    }
}
