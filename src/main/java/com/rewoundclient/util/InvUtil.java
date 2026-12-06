package com.rewoundclient.util;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;

import java.util.ArrayList;
import java.util.List;

/** Compares gear, so the inventory modules agree on what's worth keeping. */
public final class InvUtil {

    private InvUtil() {
    }

    /** A group that only needs its best member, or null for things worth keeping any number of. */
    public static String kind(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ItemSword) {
            return "sword";
        }
        if (item instanceof ItemArmor) {
            return "armor" + ((ItemArmor) item).armorType;
        }
        if (item instanceof ItemPickaxe) {
            return "pickaxe";
        }
        if (item instanceof ItemAxe) {
            return "axe";
        }
        if (item instanceof ItemSpade) {
            return "shovel";
        }
        return null;
    }

    /** Higher is better, among items of the same kind. */
    public static double score(ItemStack stack) {
        Item item = stack.getItem();
        double score = 0.0;
        if (item instanceof ItemSword) {
            score = ((ItemSword) item).getDamageVsEntity()
                    + 1.25 * level(Enchantment.sharpness, stack) + 0.1 * level(Enchantment.fireAspect, stack);
        } else if (item instanceof ItemArmor) {
            score = ((ItemArmor) item).damageReduceAmount + 0.8 * level(Enchantment.protection, stack);
        } else if (item instanceof ItemTool) {
            score = ((ItemTool) item).getToolMaterial().getEfficiencyOnProperMaterial()
                    + 1.5 * level(Enchantment.efficiency, stack);
        } else if (item instanceof ItemBow) {
            score = level(Enchantment.power, stack) + 0.8 * level(Enchantment.punch, stack)
                    + 0.1 * level(Enchantment.flame, stack);
        }
        if (stack.isItemStackDamageable()) {
            // Settles ties in favour of the less worn one.
            score += 0.001 * (stack.getMaxDamage() - stack.getItemDamage()) / stack.getMaxDamage();
        }
        return score;
    }

    private static int level(Enchantment enchantment, ItemStack stack) {
        return EnchantmentHelper.getEnchantmentLevel(enchantment.effectId, stack);
    }

    /** Items treated as junk unless the item list says otherwise. */
    static boolean isDefaultJunk(Item item) {
        return item == Items.rotten_flesh || item == Items.spider_eye || item == Items.poisonous_potato
                || item == Items.wheat_seeds || item == Items.bone || item == Items.bowl || item == Items.feather
                || item == Items.flint;
    }

    /** Whether you want none of these. Renamed items never count. */
    public static boolean isTrash(ItemStack stack) {
        return !stack.hasDisplayName() && ItemRules.limit(stack) == 0;
    }

    /** Whether taking this would add nothing: junk, enough already, or gear no better than what's held. */
    public static boolean isUseless(ItemStack stack, List<ItemStack> owned) {
        if (isTrash(stack)) {
            return true;
        }
        if (ItemRules.isSet(stack)) {
            // Your own amount decides, even for gear.
            int limit = ItemRules.limit(stack);
            int held = 0;
            for (ItemStack other : owned) {
                if (ItemRules.key(other).equals(ItemRules.key(stack))) {
                    held += other.stackSize;
                }
            }
            return limit != ItemRules.ALL && held >= limit;
        }
        String kind = kind(stack);
        if (kind == null) {
            return false;
        }
        for (ItemStack other : owned) {
            if (kind.equals(kind(other)) && score(other) >= score(stack)) {
                return true;
            }
        }
        return false;
    }

    /** Everything in the player's inventory, armour included. */
    public static List<ItemStack> owned(net.minecraft.entity.player.EntityPlayer player) {
        List<ItemStack> result = new ArrayList<ItemStack>();
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != null) {
                result.add(stack);
            }
        }
        for (ItemStack stack : player.inventory.armorInventory) {
            if (stack != null) {
                result.add(stack);
            }
        }
        return result;
    }
}
