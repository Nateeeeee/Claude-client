package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/** Marks dropped resources through walls, with how many are lying together. */
public class ItemEsp extends Module {

    private final BooleanSetting iron = add(new BooleanSetting("Iron", true));
    private final BooleanSetting gold = add(new BooleanSetting("Gold", true));
    private final BooleanSetting emerald = add(new BooleanSetting("Emerald", true));
    private final BooleanSetting diamond = add(new BooleanSetting("Diamond", true));

    /** Drops of one kind lying close together. */
    private static final class Pile {
        private final Item item;
        private final double x;
        private final double y;
        private final double z;
        private int count;

        private Pile(Item item, double x, double y, double z) {
            this.item = item;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public ItemEsp() {
        super("ItemESP", Category.RENDER);
    }

    private boolean wanted(Item item) {
        return item == Items.iron_ingot && iron.get() || item == Items.gold_ingot && gold.get()
                || item == Items.emerald && emerald.get() || item == Items.diamond && diamond.get();
    }

    private static int color(Item item) {
        return item == Items.iron_ingot ? 0xE0E0E0 : item == Items.gold_ingot ? 0xFFD020
                : item == Items.emerald ? 0x30E060 : 0x40E0FF;
    }

    private static String label(Item item) {
        return item == Items.iron_ingot ? "Iron" : item == Items.gold_ingot ? "Gold"
                : item == Items.emerald ? "Emerald" : "Diamond";
    }

    private List<Pile> piles() {
        List<Pile> piles = new ArrayList<Pile>();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityItem) || entity.isDead) {
                continue;
            }
            Item item = ((EntityItem) entity).getEntityItem().getItem();
            if (!wanted(item)) {
                continue;
            }
            Pile pile = null;
            for (Pile other : piles) {
                if (other.item == item && entity.getDistanceSq(other.x, other.y, other.z) < 4.0) {
                    pile = other;
                    break;
                }
            }
            if (pile == null) {
                pile = new Pile(item, entity.posX, entity.posY, entity.posZ);
                piles.add(pile);
            }
            pile.count += ((EntityItem) entity).getEntityItem().stackSize;
        }
        return piles;
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        if (mc.theWorld == null) {
            return;
        }
        FontRenderer font = mc.fontRendererObj;
        List<Pile> piles = piles();
        // Labels for different kinds in the same spot are stacked rather than overlapped.
        for (int i = 0; i < piles.size(); i++) {
            Pile pile = piles.get(i);
            int above = 0;
            for (int j = 0; j < i; j++) {
                Pile other = piles.get(j);
                if (Math.abs(other.x - pile.x) + Math.abs(other.y - pile.y) + Math.abs(other.z - pile.z) < 2.0) {
                    above++;
                }
            }
            double x = pile.x - mc.getRenderManager().viewerPosX;
            double y = pile.y - mc.getRenderManager().viewerPosY;
            double z = pile.z - mc.getRenderManager().viewerPosZ;
            int rgb = color(pile.item);
            float away = (float) mc.thePlayer.getDistance(pile.x, pile.y, pile.z);
            float scale = 0.02666F * Math.max(1.0F, away / 8.0F);

            GlStateManager.pushMatrix();
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();
            Esp.paint(rgb, 1.0F);
            Esp.edges(x - 0.25, y, z - 0.25, x + 0.25, y + 0.5, z + 0.25);
            GlStateManager.enableTexture2D();

            GlStateManager.translate(x, y + 0.9, z);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(mc.getRenderManager().playerViewX * (mc.gameSettings.thirdPersonView == 2 ? -1 : 1),
                    1.0F, 0.0F, 0.0F);
            GlStateManager.scale(-scale, -scale, scale);
            String text = pile.count + " " + label(pile.item);
            int half = font.getStringWidth(text) / 2;
            int top = -above * (font.FONT_HEIGHT + 3);
            Gui.drawRect(-half - 2, top - 2, half + 2, top + font.FONT_HEIGHT, 0x90000000);
            GlStateManager.enableBlend();
            font.drawString(text, -half, top, 0xFF000000 | rgb);

            GlStateManager.depthMask(true);
            GlStateManager.enableDepth();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }
}
