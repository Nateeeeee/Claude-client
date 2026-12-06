package com.rewoundclient.module.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

/** Drawing shared by the visuals. */
final class Draw {

    private static final FloatBuffer MODEL = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
    private static final FloatBuffer OUT = BufferUtils.createFloatBuffer(3);

    private Draw() {
    }

    /** Sets up for untextured shapes in the world, seen through walls. Pair with end(). */
    static void begin(float lineWidth) {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(lineWidth);
    }

    static void end() {
        GL11.glLineWidth(1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    /** Where an entity is this frame, in world coordinates. */
    static Vec3 at(Entity entity, float pt) {
        return new Vec3(entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * pt,
                entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * pt,
                entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * pt);
    }

    static void vertex(double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        GL11.glVertex3d(x - mc.getRenderManager().viewerPosX, y - mc.getRenderManager().viewerPosY,
                z - mc.getRenderManager().viewerPosZ);
    }

    static void ring(double x, double y, double z, double radius, int rgb, float alpha) {
        GL11.glBegin(GL11.GL_LINE_LOOP);
        Esp.paint(rgb, alpha);
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0 * i / 48;
            vertex(x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius);
        }
        GL11.glEnd();
    }

    /** Remembers the camera. Call while the world is being drawn, before using screen(). */
    static void capture() {
        MODEL.clear();
        PROJECTION.clear();
        VIEWPORT.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODEL);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
    }

    /** Where a world point is on the HUD, or null if it is behind the camera. */
    static float[] screen(double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        OUT.clear();
        if (!GLU.gluProject((float) (x - mc.getRenderManager().viewerPosX), (float) (y - mc.getRenderManager().viewerPosY),
                (float) (z - mc.getRenderManager().viewerPosZ), MODEL, PROJECTION, VIEWPORT, OUT)
                || OUT.get(2) <= 0 || OUT.get(2) >= 1) {
            return null;
        }
        int scale = new ScaledResolution(mc).getScaleFactor();
        return new float[]{OUT.get(0) / scale, (mc.displayHeight - OUT.get(1)) / scale};
    }

    static void outline(int x1, int y1, int x2, int y2, int argb) {
        Gui.drawRect(x1, y1, x2, y1 + 1, argb);
        Gui.drawRect(x1, y2 - 1, x2, y2, argb);
        Gui.drawRect(x1, y1 + 1, x1 + 1, y2 - 1, argb);
        Gui.drawRect(x2 - 1, y1 + 1, x2, y2 - 1, argb);
    }

    static void item(ItemStack stack, int x, int y) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        // Item glint leaves these changed, which would smear over whatever is drawn next.
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
    }
}
