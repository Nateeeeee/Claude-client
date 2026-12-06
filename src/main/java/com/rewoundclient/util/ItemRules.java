package com.rewoundclient.util;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;

import java.io.File;
import java.util.Map;
import java.util.TreeMap;

/**
 * How many of each item you want, saved in .minecraft/rewound/items.json. An amount of 0 makes
 * an item junk; ALL keeps any number.
 */
public final class ItemRules {

    public static final int ALL = -1;

    private static Map<String, Integer> rules;

    private ItemRules() {
    }

    /** The registry name, with the variant for items such as wool or potions. */
    public static String key(ItemStack stack) {
        String name = String.valueOf(Item.itemRegistry.getNameForObject(stack.getItem()));
        return stack.getHasSubtypes() ? name + ":" + stack.getMetadata() : name;
    }

    /** Whether you have chosen an amount for this item yourself. */
    public static boolean isSet(ItemStack stack) {
        return rules().containsKey(key(stack));
    }

    public static int limit(ItemStack stack) {
        Integer chosen = rules().get(key(stack));
        if (chosen != null) {
            return chosen;
        }
        return InvUtil.isDefaultJunk(stack.getItem()) ? 0 : ALL;
    }

    public static void set(ItemStack stack, int limit) {
        rules().put(key(stack), limit);
    }

    /** Back to how the item is treated out of the box. */
    public static void reset(ItemStack stack) {
        rules().remove(key(stack));
    }

    private static File file() {
        return new File(Minecraft.getMinecraft().mcDataDir, "rewound/items.json");
    }

    private static Map<String, Integer> rules() {
        if (rules == null) {
            rules = new TreeMap<String, Integer>();
            try {
                if (file().isFile()) {
                    JsonObject root = new JsonParser().parse(FileUtils.readFileToString(file(), "UTF-8"))
                            .getAsJsonObject();
                    for (Map.Entry<String, com.google.gson.JsonElement> entry : root.entrySet()) {
                        rules.put(entry.getKey(), entry.getValue().getAsInt());
                    }
                }
            } catch (Exception e) {
                LogManager.getLogger("Rewound").error("Could not read the item list", e);
            }
        }
        return rules;
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (Map.Entry<String, Integer> entry : rules().entrySet()) {
            root.addProperty(entry.getKey(), entry.getValue());
        }
        try {
            FileUtils.writeStringToFile(file(), new GsonBuilder().setPrettyPrinting().create().toJson(root), "UTF-8");
        } catch (Exception e) {
            LogManager.getLogger("Rewound").error("Could not save the item list", e);
        }
    }
}
