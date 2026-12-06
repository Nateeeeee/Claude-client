package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Arrows around your crosshair pointing at players you aren't looking at. */
public class Arrows extends Module {

    private final NumberSetting radius = add(new NumberSetting("Radius", 40, 20, 120, 5));
    private final NumberSetting range = add(new NumberSetting("Range", 64, 10, 120, 2));

    public Arrows() {
        super("Arrows", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) {
            return;
        }
        ScaledResolution screen = new ScaledResolution(mc);
        for (EntityPlayer other : mc.theWorld.playerEntities) {
            if (!Targets.visible(other, true, false, true) || mc.thePlayer.getDistanceToEntity(other) > range.get()) {
                continue;
            }
            double to = Math.toDegrees(Math.atan2(other.posZ - mc.thePlayer.posZ,
                    other.posX - mc.thePlayer.posX)) - 90.0;
            double turn = ((to - mc.thePlayer.rotationYaw) % 360.0 + 540.0) % 360.0 - 180.0;
            if (Math.abs(turn) < 45.0) {
                continue;
            }
            int rgb = Theme.color(0);
            GlStateManager.pushMatrix();
            GlStateManager.translate(screen.getScaledWidth() / 2.0F, screen.getScaledHeight() / 2.0F, 0.0F);
            GlStateManager.rotate((float) turn, 0.0F, 0.0F, 1.0F);
            GlStateManager.translate(0.0F, -(float) radius.get(), 0.0F);
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, 0.9F);
            GL11.glBegin(GL11.GL_TRIANGLES);
            GL11.glVertex2f(0.0F, -6.0F);
            GL11.glVertex2f(-4.0F, 3.0F);
            GL11.glVertex2f(4.0F, 3.0F);
            GL11.glEnd();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
        }
    }
}
