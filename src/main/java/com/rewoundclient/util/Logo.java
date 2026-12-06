package com.rewoundclient.util;

import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

/** The orange spark. */
public final class Logo {

    public static final int ORANGE = 0xD97757;

    /** Ray lengths, uneven so it looks drawn by hand. */
    private static final double[] RAYS = {1.0, 0.8, 0.94, 0.76, 1.0, 0.84, 0.96, 0.78, 0.92, 0.86, 1.0, 0.8};

    private Logo() {
    }

    public static void draw(float x, float y, float radius, int rgb) {
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, 1.0F);
        GL11.glEnable(GL11.GL_POLYGON_SMOOTH);
        for (int i = 0; i < RAYS.length; i++) {
            double angle = Math.PI * 2.0 * i / RAYS.length + (i % 2 == 0 ? 0.07 : -0.05);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double length = radius * RAYS[i];
            double inner = radius * 0.05;
            double outer = radius * 0.11;
            GL11.glBegin(GL11.GL_POLYGON);
            GL11.glVertex2d(x - sin * inner, y + cos * inner);
            GL11.glVertex2d(x + cos * length * 0.94 - sin * outer, y + sin * length * 0.94 + cos * outer);
            GL11.glVertex2d(x + cos * length, y + sin * length);
            GL11.glVertex2d(x + cos * length * 0.94 + sin * outer, y + sin * length * 0.94 - cos * outer);
            GL11.glVertex2d(x + sin * inner, y - cos * inner);
            GL11.glEnd();
        }
        GL11.glBegin(GL11.GL_POLYGON);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0 * i / 16;
            GL11.glVertex2d(x + Math.cos(angle) * radius * 0.2, y + Math.sin(angle) * radius * 0.2);
        }
        GL11.glEnd();
        GL11.glDisable(GL11.GL_POLYGON_SMOOTH);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
    }
}
