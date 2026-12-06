package com.rewoundclient.gui;

import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

/** Rounded rectangles and lines for the click GUI. */
public final class Shapes {

    private Shapes() {
    }

    public static void color(int argb) {
        GlStateManager.color((argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F,
                (argb >>> 24) / 255.0F);
    }

    private static void begin(int argb) {
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.004F);
        color(argb);
    }

    private static void end() {
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    public static void rounded(float x, float y, float width, float height, float radius, int argb) {
        begin(argb);
        GL11.glBegin(GL11.GL_POLYGON);
        corners(x, y, width, height, radius);
        GL11.glEnd();
        // A smoothed edge takes the jaggedness off the corners.
        if (argb >>> 24 == 255) {
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glLineWidth(1.0F);
            GL11.glBegin(GL11.GL_LINE_LOOP);
            corners(x, y, width, height, radius);
            GL11.glEnd();
            GL11.glDisable(GL11.GL_LINE_SMOOTH);
        }
        end();
    }

    private static void corners(float x, float y, float width, float height, float radius) {
        float r = Math.min(radius, Math.min(width, height) / 2.0F);
        float[][] centres = {{x + width - r, y + r}, {x + width - r, y + height - r}, {x + r, y + height - r},
                {x + r, y + r}};
        for (int corner = 0; corner < 4; corner++) {
            for (int step = 0; step <= 8; step++) {
                double angle = Math.toRadians(-90 + corner * 90 + step * 90 / 8.0);
                GL11.glVertex2d(centres[corner][0] + Math.cos(angle) * r, centres[corner][1] + Math.sin(angle) * r);
            }
        }
    }

    /** A line through the points, given as x, y pairs. */
    static void line(int argb, float... points) {
        begin(argb);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(2.0F);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (int i = 0; i < points.length; i += 2) {
            GL11.glVertex2f(points[i], points[i + 1]);
        }
        GL11.glEnd();
        GL11.glLineWidth(1.0F);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        end();
    }

    static void circle(int argb, float x, float y, float radius) {
        float[] points = new float[34];
        for (int i = 0; i <= 16; i++) {
            double angle = Math.PI * 2.0 * i / 16;
            points[i * 2] = (float) (x + Math.cos(angle) * radius);
            points[i * 2 + 1] = (float) (y + Math.sin(angle) * radius);
        }
        line(argb, points);
    }
}
