package com.rewoundclient.module.render;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.combat.AntiBot;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;

/** Shared choices about which entities the visuals draw on, and how they're coloured. */
final class Targets {

    private Targets() {
    }

    static boolean visible(EntityLivingBase entity, boolean players, boolean mobs, boolean invisibles) {
        Minecraft mc = Minecraft.getMinecraft();
        if (entity == mc.thePlayer || entity.isDead || entity.getHealth() <= 0 || entity instanceof EntityArmorStand) {
            return false;
        }
        if (entity.isInvisible() && !invisibles) {
            return false;
        }
        if (entity instanceof EntityPlayer) {
            return players && !RewoundClient.INSTANCE.getModules().get(AntiBot.class).isBot(entity);
        }
        return mobs;
    }

    /** The colour of the team prefix on the entity's name, or white. */
    static int teamColor(EntityLivingBase entity) {
        String name = entity.getDisplayName().getFormattedText();
        for (int i = 0; i + 1 < name.length(); i++) {
            if (name.charAt(i) == '\u00a7') {
                int index = "0123456789abcdef".indexOf(Character.toLowerCase(name.charAt(i + 1)));
                if (index >= 0) {
                    return Minecraft.getMinecraft().fontRendererObj.getColorCode(name.charAt(i + 1));
                }
            }
        }
        return 0xFFFFFF;
    }

    /** Green at full health, through yellow, to red. */
    static int healthColor(EntityLivingBase entity) {
        float part = Math.max(0.0F, Math.min(1.0F, entity.getHealth() / entity.getMaxHealth()));
        int red = (int) (255 * Math.min(1.0F, 2.0F * (1.0F - part)));
        int green = (int) (255 * Math.min(1.0F, 2.0F * part));
        return red << 16 | green << 8;
    }
}
