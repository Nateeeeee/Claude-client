package com.rewoundclient.module.render;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/**
 * Wings, a halo, ears, a bandana and a little pet for your own player, seen only by you in third
 * person. Everything is drawn from plain shapes.
 */
public class Cosmetics extends Module {

    /** Where the neck is above the feet, and the height of the head's top above the neck. */
    private static final double NECK = 1.41;
    private static final double CROWN = 0.5;
    private static final int PINK = 0xF2A0B5;

    private static final float[][] WING = {{0.0F, 0.0F}, {0.22F, 0.34F}, {0.62F, 0.52F}, {1.02F, 0.42F},
            {0.84F, 0.22F}, {0.92F, 0.0F}, {0.66F, -0.02F}, {0.68F, -0.28F}, {0.42F, -0.2F},
            {0.32F, -0.44F}, {0.12F, -0.18F}};
    private static final float[][] CAT = {{-0.09F, 0.0F}, {0.09F, 0.0F}, {0.03F, 0.19F}};
    private static final float[][] BUNNY = {{-0.045F, 0.0F}, {0.045F, 0.0F}, {0.07F, 0.2F}, {0.055F, 0.4F},
            {0.0F, 0.47F}, {-0.055F, 0.4F}, {-0.07F, 0.2F}};

    private final BooleanSetting wings = add(new BooleanSetting("Wings", true));
    private final NumberSetting wingSize = add(new NumberSetting("Wing size", 1.0, 0.6, 1.6, 0.1));
    private final BooleanSetting halo = add(new BooleanSetting("Halo", false));
    private final ModeSetting ears = add(new ModeSetting("Ears", "Cat", "Bunny", "Off"));
    private final BooleanSetting bandana = add(new BooleanSetting("Bandana", false));
    private final BooleanSetting pet = add(new BooleanSetting("Pet", true));
    private final ModeSetting colour = add(new ModeSetting("Colour", "Theme", "White", "Black", "Gold"));

    private long last;
    private double flap;
    private Vec3 petAt;

    public Cosmetics() {
        super("Cosmetics", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.gameSettings.thirdPersonView == 0 || player.isInvisible()
                || player.isPlayerSleeping() || !player.isEntityAlive()) {
            petAt = null;
            return;
        }
        float pt = event.partialTicks;
        long now = System.currentTimeMillis();
        double seconds = Math.min(0.1, (now - last) / 1000.0);
        last = now;
        double speed = Math.hypot(player.posX - player.lastTickPosX, player.posZ - player.lastTickPosZ);
        flap += seconds * (player.onGround ? 2.5 + speed * 18.0 : 11.0);

        float body = turn(player.prevRenderYawOffset, player.renderYawOffset, pt);
        float head = turn(player.prevRotationYawHead, player.rotationYawHead, pt);
        float pitch = RewoundClient.INSTANCE.getModules().get(FreeLook.class).pitch(player.rotationPitch);
        double sneak = player.isSneaking() ? 0.22 : 0.0;
        Vec3 pos = Draw.at(player, pt);

        Draw.begin(2.0F);
        // Solid things: hidden by walls and by each other.
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GL11.glShadeModel(GL11.GL_SMOOTH);

        GlStateManager.pushMatrix();
        GlStateManager.translate(pos.xCoord - mc.getRenderManager().viewerPosX,
                pos.yCoord - mc.getRenderManager().viewerPosY, pos.zCoord - mc.getRenderManager().viewerPosZ);

        if (wings.get()) {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(-body, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(0.0, 1.17 - sneak, player.isSneaking() ? -0.33 : -0.16);
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * 0.06, 0.0, 0.0);
                GlStateManager.rotate(side * (float) (28.0 + Math.sin(flap) * 22.0), 0.0F, 1.0F, 0.0F);
                GlStateManager.scale(side * wingSize.get(), wingSize.get(), 1.0);
                shape(WING, 0.9F, 0.45F);
                GlStateManager.popMatrix();
            }
            GlStateManager.popMatrix();
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0, NECK - sneak, 0.0);
        GlStateManager.rotate(-head, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
        if (!"Off".equals(ears.get())) {
            boolean cat = "Cat".equals(ears.get());
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * (cat ? 0.16 : 0.12), CROWN, 0.0);
                GlStateManager.rotate(side * (cat ? -10.0F : -9.0F), 0.0F, 0.0F, 1.0F);
                shape(cat ? CAT : BUNNY, 1.0F, 1.0F);
                // The pink inside sits just in front.
                GlStateManager.translate(0.0, 0.02, 0.006);
                GlStateManager.scale(0.55, 0.7, 1.0);
                flat(cat ? CAT : BUNNY, PINK);
                GlStateManager.popMatrix();
            }
        }
        if (bandana.get()) {
            band();
        }
        if (halo.get()) {
            double lift = CROWN + (("Off".equals(ears.get())) ? 0.18 : "Cat".equals(ears.get()) ? 0.3 : 0.58)
                    + Math.sin(now / 450.0) * 0.025;
            GL11.glBegin(GL11.GL_QUAD_STRIP);
            for (int i = 0; i <= 40; i++) {
                double angle = Math.PI * 2.0 * i / 40;
                Esp.paint(tint(i % 40 / 3), 0.95F);
                GL11.glVertex3d(Math.cos(angle) * 0.3, lift, Math.sin(angle) * 0.3);
                Esp.paint(tint(i % 40 / 3), 0.55F);
                GL11.glVertex3d(Math.cos(angle) * 0.22, lift + 0.02, Math.sin(angle) * 0.22);
            }
            GL11.glEnd();
        }
        GlStateManager.popMatrix();
        GlStateManager.popMatrix();

        if (pet.get()) {
            pet(pos, body, seconds, now);
        } else {
            petAt = null;
        }

        GL11.glShadeModel(GL11.GL_FLAT);
        Draw.end();
    }

    /** A flat shape fanned out from its first corner, with an outline. */
    private void shape(float[][] points, float inner, float outer) {
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        for (int i = 0; i < points.length; i++) {
            Esp.paint(tint(i), i == 0 ? inner : Math.max(outer, 0.4F));
            GL11.glVertex3f(points[i][0], points[i][1], 0.0F);
        }
        GL11.glEnd();
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < points.length; i++) {
            Esp.paint(tint(i), 1.0F);
            GL11.glVertex3f(points[i][0], points[i][1], 0.0F);
        }
        GL11.glEnd();
    }

    private void flat(float[][] points, int rgb) {
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        Esp.paint(rgb, 1.0F);
        for (float[] point : points) {
            GL11.glVertex3f(point[0], point[1], 0.0F);
        }
        GL11.glEnd();
    }

    /** A strip round the head with two loose ends at the back. */
    private void band() {
        double half = 0.275;
        double low = 0.31;
        double high = 0.39;
        double[][] corners = {{-half, -half}, {half, -half}, {half, half}, {-half, half}, {-half, -half}};
        GL11.glBegin(GL11.GL_QUAD_STRIP);
        for (int i = 0; i < corners.length; i++) {
            Esp.paint(tint(i % 4 * 2), 1.0F);
            GL11.glVertex3d(corners[i][0], low, corners[i][1]);
            GL11.glVertex3d(corners[i][0], high, corners[i][1]);
        }
        GL11.glEnd();
        for (int side = -1; side <= 1; side += 2) {
            double wave = Math.sin(flap * 1.4 + side) * 0.05;
            GL11.glBegin(GL11.GL_QUADS);
            Esp.paint(tint(side + 2), 1.0F);
            GL11.glVertex3d(side * 0.01, high - 0.01, -half - 0.005);
            GL11.glVertex3d(side * 0.01, low + 0.01, -half - 0.005);
            GL11.glVertex3d(side * 0.13 + wave, low - 0.2, -half - 0.13);
            GL11.glVertex3d(side * 0.17 + wave, low - 0.13, -half - 0.13);
            GL11.glEnd();
        }
    }

    /** A cube with a face that trails along beside your shoulder. */
    private void pet(Vec3 pos, float body, double seconds, long now) {
        double radians = Math.toRadians(body);
        // To the player's right and a little behind.
        double x = pos.xCoord - Math.cos(radians) * 0.8 + Math.sin(radians) * 0.25;
        double z = pos.zCoord - Math.sin(radians) * 0.8 - Math.cos(radians) * 0.25;
        Vec3 goal = new Vec3(x, pos.yCoord + 1.55, z);
        if (petAt == null || petAt.distanceTo(goal) > 8.0) {
            petAt = goal;
        }
        double step = Math.min(1.0, seconds * 6.0);
        petAt = new Vec3(petAt.xCoord + (goal.xCoord - petAt.xCoord) * step,
                petAt.yCoord + (goal.yCoord - petAt.yCoord) * step,
                petAt.zCoord + (goal.zCoord - petAt.zCoord) * step);

        GlStateManager.pushMatrix();
        GlStateManager.translate(petAt.xCoord - mc.getRenderManager().viewerPosX,
                petAt.yCoord + Math.sin(now / 350.0) * 0.07 - mc.getRenderManager().viewerPosY,
                petAt.zCoord - mc.getRenderManager().viewerPosZ);
        GlStateManager.rotate(-body, 0.0F, 1.0F, 0.0F);
        double s = 0.13;
        int base = tint(0);
        // Each face a different brightness, so the shape reads without lighting.
        box(-s, -s, -s, s, s, s, base);
        box(-0.075, -0.02, s, -0.035, 0.055, s + 0.004, 0x1A1A1A);
        box(0.035, -0.02, s, 0.075, 0.055, s + 0.004, 0x1A1A1A);
        GlStateManager.popMatrix();
    }

    private void box(double x1, double y1, double z1, double x2, double y2, double z2, int rgb) {
        GL11.glBegin(GL11.GL_QUADS);
        Esp.paint(rgb, 1.0F);
        quad(x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);
        Esp.paint(shade(rgb, 0.85F), 1.0F);
        quad(x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        quad(x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        Esp.paint(shade(rgb, 0.65F), 1.0F);
        quad(x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
        Esp.paint(shade(rgb, 0.45F), 1.0F);
        quad(x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        GL11.glEnd();
    }

    private static void quad(double... v) {
        for (int i = 0; i < v.length; i += 3) {
            GL11.glVertex3d(v[i], v[i + 1], v[i + 2]);
        }
    }

    private static int shade(int rgb, float by) {
        return (int) ((rgb >> 16 & 255) * by) << 16 | (int) ((rgb >> 8 & 255) * by) << 8
                | (int) ((rgb & 255) * by);
    }

    private int tint(int offset) {
        String chosen = colour.get();
        if ("White".equals(chosen)) {
            return shade(0xFFFFFF, 1.0F - (offset % 4) * 0.04F);
        }
        if ("Black".equals(chosen)) {
            return shade(0x3A3A40, 1.0F - (offset % 4) * 0.12F);
        }
        if ("Gold".equals(chosen)) {
            return shade(0xFFD54F, 1.0F - (offset % 4) * 0.08F);
        }
        return Theme.color(offset) & 0xFFFFFF;
    }

    private static float turn(float from, float to, float pt) {
        float change = (to - from) % 360.0F;
        if (change >= 180.0F) {
            change -= 360.0F;
        } else if (change < -180.0F) {
            change += 360.0F;
        }
        return from + change * pt;
    }
}
