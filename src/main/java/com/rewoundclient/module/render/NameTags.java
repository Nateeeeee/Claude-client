package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/** Large name tags, readable through walls and at a distance, with health and equipment. */
public class NameTags extends Module {

    private final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.5, 3.0, 0.1));
    private final BooleanSetting health = add(new BooleanSetting("Health", true));
    private final BooleanSetting distance = add(new BooleanSetting("Distance", true));
    private final BooleanSetting items = add(new BooleanSetting("Items", true));
    private final BooleanSetting invisibles = add(new BooleanSetting("Invisibles", true));

    public NameTags() {
        super("NameTags", Category.RENDER);
    }

    /** Hides the vanilla tag of anyone who gets one of ours. */
    @SubscribeEvent
    public void onVanillaTag(RenderLivingEvent.Specials.Pre event) {
        if (event.entity instanceof EntityPlayer
                && Targets.visible((EntityLivingBase) event.entity, true, false, invisibles.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        if (mc.theWorld == null) {
            return;
        }
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (Targets.visible(player, true, false, invisibles.get())) {
                draw(player, event.partialTicks);
            }
        }
    }

    private void draw(EntityPlayer player, float pt) {
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * pt - mc.getRenderManager().viewerPosX;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * pt - mc.getRenderManager().viewerPosY;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * pt - mc.getRenderManager().viewerPosZ;
        float away = mc.thePlayer.getDistanceToEntity(player);
        // Grows with distance so it stays the same size on screen.
        float scale = (float) (0.02666 * size.get() * Math.max(1.0F, away / 6.0F));

        String text = player.getDisplayName().getFormattedText();
        if (distance.get()) {
            text = "\u00a77" + (int) away + "m \u00a7r" + text;
        }
        String hearts = health.get()
                ? " " + (int) Math.ceil(player.getHealth() + player.getAbsorptionAmount()) : "";

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + player.height + 0.5, z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX * (mc.gameSettings.thirdPersonView == 2 ? -1 : 1),
                1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

        FontRenderer font = mc.fontRendererObj;
        int full = font.getStringWidth(text) + font.getStringWidth(hearts);
        int left = -full / 2;
        Gui.drawRect(left - 2, -2, left + full + 2, font.FONT_HEIGHT + 1, 0x90000000);
        font.drawString(text, left, 0, 0xFFFFFFFF);
        font.drawString(hearts, left + font.getStringWidth(text), 0, 0xFF000000 | Targets.healthColor(player));

        if (items.get()) {
            equipment(player);
        }

        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        // Item icons switch this off; leaving it off smears enchantment glint over the whole held item.
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    /** Held item then armour, helmet first, in a row above the name. */
    private void equipment(EntityPlayer player) {
        List<ItemStack> stacks = new ArrayList<ItemStack>();
        if (player.getHeldItem() != null) {
            stacks.add(player.getHeldItem());
        }
        for (int slot = 3; slot >= 0; slot--) {
            if (player.inventory.armorInventory[slot] != null) {
                stacks.add(player.inventory.armorInventory[slot]);
            }
        }
        if (stacks.isEmpty()) {
            return;
        }
        // Items need depth testing among themselves; clearing it keeps them in front of walls.
        GlStateManager.depthMask(true);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        RenderItem renderer = mc.getRenderItem();
        int x = -stacks.size() * 8;
        for (ItemStack stack : stacks) {
            renderer.zLevel = -150.0F;
            renderer.renderItemAndEffectIntoGUI(stack, x, -20);
            renderer.zLevel = 0.0F;
            x += 16;
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
    }
}
