package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Marks entities through walls: boxes in the world, flat boxes on screen, or a glow. */
public class Esp extends Module {

    private final ModeSetting mode = add(new ModeSetting("Mode", "Outline", "Filled", "2D", "Corners", "Glow"));
    private final ModeSetting color = add(new ModeSetting("Color", "Team", "Health", "White", "Theme"));
    private final NumberSetting width = add(new NumberSetting("Line width", 1.5, 0.5, 4.0, 0.5));
    private final BooleanSetting healthBar = add(new BooleanSetting("2D health bar", true));
    private final NumberSetting glowSize = add(new NumberSetting("Glow size", 8, 2, 20, 1));
    private final NumberSetting glowFill = add(new NumberSetting("Glow fill", 0.15, 0.0, 0.8, 0.05));
    private final BooleanSetting players = add(new BooleanSetting("Players", true));
    private final BooleanSetting mobs = add(new BooleanSetting("Mobs", false));
    private final BooleanSetting invisibles = add(new BooleanSetting("Invisibles", true));

    private final Glow glow = new Glow();
    private final List<Flat> flats = new ArrayList<Flat>();

    /** One entity's box on screen. */
    private static final class Flat {
        private int left = Integer.MAX_VALUE;
        private int top = Integer.MAX_VALUE;
        private int right = Integer.MIN_VALUE;
        private int bottom = Integer.MIN_VALUE;
        private int rgb;
        private float health;
        private int healthRgb;
    }

    public Esp() {
        super("ESP", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        flats.clear();
        if (mc.theWorld == null) {
            return;
        }
        List<EntityLivingBase> shown = new ArrayList<EntityLivingBase>();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (entity instanceof EntityLivingBase
                    && Targets.visible((EntityLivingBase) entity, players.get(), mobs.get(), invisibles.get())) {
                shown.add((EntityLivingBase) entity);
            }
        }
        String style = mode.get();
        if ("Glow".equals(style) && glow.supported()) {
            // One pass per colour.
            Map<Integer, List<EntityLivingBase>> groups = new LinkedHashMap<Integer, List<EntityLivingBase>>();
            for (EntityLivingBase living : shown) {
                int rgb = "Health".equals(color.get()) ? colorOf(living) & 0xE0E0E0 : colorOf(living);
                if (!groups.containsKey(rgb)) {
                    groups.put(rgb, new ArrayList<EntityLivingBase>());
                }
                groups.get(rgb).add(living);
            }
            for (Map.Entry<Integer, List<EntityLivingBase>> group : groups.entrySet()) {
                glow.draw(group.getValue(), group.getKey(), event.partialTicks,
                        (float) glowSize.get(), (float) glowFill.get());
            }
        } else if ("2D".equals(style) || "Corners".equals(style) || "Glow".equals(style)) {
            // Glow falls back to flat boxes where shaders aren't available.
            Draw.capture();
            for (EntityLivingBase living : shown) {
                flatten(living, event.partialTicks);
            }
        } else {
            Draw.begin((float) width.get());
            for (EntityLivingBase living : shown) {
                Vec3 pos = Draw.at(living, event.partialTicks);
                double x = pos.xCoord - mc.getRenderManager().viewerPosX;
                double y = pos.yCoord - mc.getRenderManager().viewerPosY;
                double z = pos.zCoord - mc.getRenderManager().viewerPosZ;
                double half = living.width / 2.0 + 0.1;
                double top = y + living.height + 0.1;
                int rgb = colorOf(living);
                if ("Filled".equals(style)) {
                    paint(rgb, 0.2F);
                    faces(x - half, y, z - half, x + half, top, z + half);
                }
                paint(rgb, 1.0F);
                edges(x - half, y, z - half, x + half, top, z + half);
            }
            Draw.end();
        }
    }

    private int colorOf(EntityLivingBase living) {
        if (living.hurtTime > 0) {
            return 0xFF3030;
        }
        if ("Theme".equals(color.get())) {
            return Theme.color(0);
        }
        return "Team".equals(color.get()) ? Targets.teamColor(living)
                : "Health".equals(color.get()) ? Targets.healthColor(living) : 0xFFFFFF;
    }

    private void flatten(EntityLivingBase living, float pt) {
        Vec3 pos = Draw.at(living, pt);
        double half = living.width / 2.0 + 0.1;
        Flat flat = new Flat();
        for (int corner = 0; corner < 8; corner++) {
            float[] point = Draw.screen(pos.xCoord + ((corner & 1) == 0 ? -half : half),
                    pos.yCoord + ((corner & 2) == 0 ? 0.0 : living.height + 0.15),
                    pos.zCoord + ((corner & 4) == 0 ? -half : half));
            if (point == null) {
                return;
            }
            flat.left = Math.min(flat.left, (int) point[0]);
            flat.right = Math.max(flat.right, (int) point[0] + 1);
            flat.top = Math.min(flat.top, (int) point[1]);
            flat.bottom = Math.max(flat.bottom, (int) point[1] + 1);
        }
        flat.rgb = colorOf(living);
        flat.health = Math.max(0.0F, Math.min(1.0F, living.getHealth() / living.getMaxHealth()));
        flat.healthRgb = Targets.healthColor(living);
        flats.add(flat);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) {
            return;
        }
        for (Flat box : flats) {
            int solid = 0xFF000000 | box.rgb;
            if ("Corners".equals(mode.get())) {
                int w = Math.max(2, (box.right - box.left) / 4);
                int h = Math.max(2, (box.bottom - box.top) / 5);
                for (int sx = 0; sx < 2; sx++) {
                    for (int sy = 0; sy < 2; sy++) {
                        int x = sx == 0 ? box.left : box.right;
                        int y = sy == 0 ? box.top : box.bottom;
                        int dx = sx == 0 ? 1 : -1;
                        int dy = sy == 0 ? 1 : -1;
                        bar(x - dx, y - dy, x + dx * w, y + dy * 2, 0xC0000000);
                        bar(x - dx, y - dy, x + dx * 2, y + dy * h, 0xC0000000);
                        bar(x, y, x + dx * (w - 1), y + dy, solid);
                        bar(x, y, x + dx, y + dy * (h - 1), solid);
                    }
                }
            } else {
                Draw.outline(box.left - 1, box.top - 1, box.right + 1, box.bottom + 1, 0xC0000000);
                Draw.outline(box.left, box.top, box.right, box.bottom, solid);
                Draw.outline(box.left + 1, box.top + 1, box.right - 1, box.bottom - 1, 0xC0000000);
            }
            if (healthBar.get()) {
                int filled = (int) ((box.bottom - box.top) * box.health);
                Gui.drawRect(box.left - 5, box.top - 1, box.left - 2, box.bottom + 1, 0xC0000000);
                Gui.drawRect(box.left - 4, box.bottom - filled, box.left - 3, box.bottom, 0xFF000000 | box.healthRgb);
            }
        }
    }

    /** A rectangle between two corners given in either order. */
    private static void bar(int x1, int y1, int x2, int y2, int argb) {
        Gui.drawRect(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2), argb);
    }

    @SubscribeEvent
    public void onNameTag(RenderLivingEvent.Specials.Pre event) {
        if (Glow.drawing) {
            event.setCanceled(true);
        }
    }

    @Override
    protected void onDisable() {
        flats.clear();
    }

    static void paint(int rgb, float alpha) {
        GlStateManager.color((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, alpha);
    }

    static void edges(double x1, double y1, double z1, double x2, double y2, double z2) {
        GL11.glBegin(GL11.GL_LINES);
        double[] xs = {x1, x2};
        double[] ys = {y1, y2};
        double[] zs = {z1, z2};
        for (double a : ys) {
            for (double b : zs) {
                GL11.glVertex3d(x1, a, b);
                GL11.glVertex3d(x2, a, b);
            }
        }
        for (double a : xs) {
            for (double b : zs) {
                GL11.glVertex3d(a, y1, b);
                GL11.glVertex3d(a, y2, b);
            }
            for (double b : ys) {
                GL11.glVertex3d(a, b, z1);
                GL11.glVertex3d(a, b, z2);
            }
        }
        GL11.glEnd();
    }

    static void faces(double x1, double y1, double z1, double x2, double y2, double z2) {
        GL11.glBegin(GL11.GL_QUADS);
        for (double y : new double[]{y1, y2}) {
            quad(x1, y, z1, x2, y, z1, x2, y, z2, x1, y, z2);
        }
        for (double x : new double[]{x1, x2}) {
            quad(x, y1, z1, x, y2, z1, x, y2, z2, x, y1, z2);
        }
        for (double z : new double[]{z1, z2}) {
            quad(x1, y1, z, x2, y1, z, x2, y2, z, x1, y2, z);
        }
        GL11.glEnd();
    }

    private static void quad(double... v) {
        for (int i = 0; i < v.length; i += 3) {
            GL11.glVertex3d(v[i], v[i + 1], v[i + 2]);
        }
    }
}
