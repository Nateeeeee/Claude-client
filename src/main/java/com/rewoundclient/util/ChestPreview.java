package com.rewoundclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** A chest's slots drawn on the HUD, pinned over a point in the world. */
public class ChestPreview {

    private static final int SLOT = 18;
    private static final int PAD = 3;
    private static final int COLUMNS = 9;

    private final FloatBuffer model = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
    private final FloatBuffer out = BufferUtils.createFloatBuffer(3);

    private boolean pinned;
    private boolean inFront;
    private float screenX;
    private float screenY;

    /** Call while the world is being drawn: finds where the point lands on screen. */
    public void project(Vec3 point) {
        pinned = point != null;
        inFront = false;
        if (!pinned) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        model.clear();
        projection.clear();
        viewport.clear();
        out.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, model);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        float x = (float) (point.xCoord - mc.getRenderManager().viewerPosX);
        float y = (float) (point.yCoord - mc.getRenderManager().viewerPosY);
        float z = (float) (point.zCoord - mc.getRenderManager().viewerPosZ);
        if (GLU.gluProject(x, y, z, model, projection, viewport, out) && out.get(2) > 0 && out.get(2) < 1) {
            int scale = new ScaledResolution(mc).getScaleFactor();
            screenX = out.get(0) / scale;
            screenY = (mc.displayHeight - out.get(1)) / scale;
            inFront = true;
        }
    }

    /** Call while the HUD is being drawn. */
    public void draw(ContainerChest chest) {
        // Pinned to a chest that is behind the camera: nothing to show.
        if (pinned && !inFront) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution screen = new ScaledResolution(mc);
        int size = chest.getLowerChestInventory().getSizeInventory();
        int rows = (size + COLUMNS - 1) / COLUMNS;
        int width = COLUMNS * SLOT + PAD * 2;
        int height = rows * SLOT + PAD * 2;
        // It goes wherever the chest goes, off the edge included. With no known chest
        // (one opened by a command, say) it rests above the crosshair.
        int left = pinned ? (int) screenX - width / 2 : (screen.getScaledWidth() - width) / 2;
        int top = pinned ? (int) screenY - height : screen.getScaledHeight() / 2 - height - 20;

        Gui.drawRect(left, top, left + width, top + height, 0xFFC6C6C6);
        for (int i = 0; i < size; i++) {
            int x = left + PAD + i % COLUMNS * SLOT;
            int y = top + PAD + i / COLUMNS * SLOT;
            Gui.drawRect(x, y, x + SLOT, y + SLOT, 0xFF373737);
            Gui.drawRect(x + 1, y + 1, x + SLOT, y + SLOT, 0xFFFFFFFF);
            Gui.drawRect(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF8B8B8B);
        }

        RenderItem items = mc.getRenderItem();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < size; i++) {
            ItemStack stack = chest.getSlot(i).getStack();
            if (stack != null) {
                int x = left + PAD + i % COLUMNS * SLOT + 1;
                int y = top + PAD + i / COLUMNS * SLOT + 1;
                items.renderItemAndEffectIntoGUI(stack, x, y);
                items.renderItemOverlays(mc.fontRendererObj, stack, x, y);
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        // Item glint leaves these changed, which would smear over whatever is drawn next.
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
