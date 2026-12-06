package com.rewoundclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Anti-aliased text from a system font, drawn at the screen's real resolution. ASCII only. */
public final class SmoothFont {

    private static final int FIRST = 32;
    private static final int COUNT = 95;
    private static final int ATLAS = 1024;

    private final int size;
    private final int[] left = new int[COUNT];
    private final int[] top = new int[COUNT];
    private final int[] wide = new int[COUNT];
    private int tall;
    private int factor;
    private DynamicTexture texture;

    public SmoothFont(int size) {
        this.size = size;
    }

    /** Rebuilds the letters when the GUI scale changes. */
    private void prepare() {
        int scale = new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
        if (scale == factor) {
            return;
        }
        factor = scale;
        BufferedImage image = new BufferedImage(ATLAS, ATLAS, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setFont(new Font("Segoe UI", Font.PLAIN, size * factor));
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics.setColor(java.awt.Color.WHITE);
        FontMetrics metrics = graphics.getFontMetrics();
        tall = metrics.getHeight();
        int x = 2;
        int y = 2;
        for (int i = 0; i < COUNT; i++) {
            char letter = (char) (FIRST + i);
            int width = metrics.charWidth(letter);
            if (x + width + 6 > ATLAS) {
                x = 2;
                y += tall + 4;
            }
            graphics.drawString(String.valueOf(letter), x, y + metrics.getAscent());
            left[i] = x;
            top[i] = y;
            wide[i] = width;
            x += width + 6;
        }
        graphics.dispose();
        if (texture != null) {
            texture.deleteGlTexture();
        }
        texture = new DynamicTexture(image);
    }

    private static int index(char letter) {
        return letter >= FIRST && letter < FIRST + COUNT ? letter - FIRST : '?' - FIRST;
    }

    public float width(String text) {
        prepare();
        int total = 0;
        for (int i = 0; i < text.length(); i++) {
            total += wide[index(text.charAt(i))];
        }
        return total / (float) factor;
    }

    public void draw(String text, float x, float y, int argb) {
        prepare();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0F);
        GlStateManager.scale(1.0F / factor, 1.0F / factor, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.004F);
        GlStateManager.bindTexture(texture.getGlTextureId());
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        Shapes.color(argb);
        GL11.glBegin(GL11.GL_QUADS);
        int pen = 0;
        for (int i = 0; i < text.length(); i++) {
            int c = index(text.charAt(i));
            float u1 = left[c] / (float) ATLAS;
            float v1 = top[c] / (float) ATLAS;
            float u2 = (left[c] + wide[c]) / (float) ATLAS;
            float v2 = (top[c] + tall) / (float) ATLAS;
            GL11.glTexCoord2f(u1, v1);
            GL11.glVertex2f(pen, 0);
            GL11.glTexCoord2f(u1, v2);
            GL11.glVertex2f(pen, tall);
            GL11.glTexCoord2f(u2, v2);
            GL11.glVertex2f(pen + wide[c], tall);
            GL11.glTexCoord2f(u2, v1);
            GL11.glVertex2f(pen + wide[c], 0);
            pen += wide[c];
        }
        GL11.glEnd();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }
}
