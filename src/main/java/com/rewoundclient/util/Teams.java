package com.rewoundclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

/**
 * Works out who is on your side. Many servers don't put teammates in one scoreboard team,
 * so dyed armour and the colour of the name are looked at as well.
 */
public final class Teams {

    private Teams() {
    }

    public static boolean isTeammate(EntityLivingBase other) {
        EntityPlayer me = Minecraft.getMinecraft().thePlayer;
        if (me.isOnSameTeam(other)) {
            return true;
        }
        if (!(other instanceof EntityPlayer)) {
            return false;
        }
        int myArmour = dye(me);
        int theirArmour = dye((EntityPlayer) other);
        if (myArmour >= 0 && theirArmour >= 0) {
            // Team armour settles it either way.
            return myArmour == theirArmour;
        }
        char mine = nameColour(me);
        return mine != 0 && mine == nameColour(other) && coloursDiffer(mine);
    }

    /** The colour of the first piece of dyed leather armour, or -1. */
    private static int dye(EntityPlayer player) {
        for (int slot = 3; slot >= 0; slot--) {
            ItemStack stack = player.inventory.armorInventory[slot];
            if (stack != null && stack.getItem() instanceof ItemArmor) {
                ItemArmor armour = (ItemArmor) stack.getItem();
                if (armour.getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER && armour.hasColor(stack)) {
                    return armour.getColor(stack);
                }
            }
        }
        return -1;
    }

    /** The colour code in force where the name itself starts, or 0 if it has none. */
    private static char nameColour(EntityLivingBase entity) {
        String text = entity.getDisplayName().getFormattedText();
        int end = text.indexOf(entity.getName());
        if (end < 0) {
            // A disguised name: go by the first colour.
            end = Math.min(text.length(), 2);
        }
        char colour = 0;
        for (int i = 0; i + 1 < end; i++) {
            if (text.charAt(i) == '§') {
                char code = Character.toLowerCase(text.charAt(i + 1));
                if ("0123456789abcdef".indexOf(code) >= 0) {
                    colour = code;
                } else if (code == 'r') {
                    colour = 0;
                }
            }
        }
        return colour;
    }

    /** Name colours only mean teams when somebody nearby has a different one. */
    private static boolean coloursDiffer(char mine) {
        for (EntityPlayer player : Minecraft.getMinecraft().theWorld.playerEntities) {
            char colour = nameColour(player);
            if (colour != 0 && colour != mine) {
                return true;
            }
        }
        return false;
    }
}
