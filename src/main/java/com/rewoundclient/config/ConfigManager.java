package com.rewoundclient.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.setting.Setting;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;

/** Reads and writes named configs as .minecraft/rewound/<name>.json */
public class ConfigManager {

    private static final Logger LOG = LogManager.getLogger("Rewound");

    private final File directory;
    private final ModuleManager modules;

    public ConfigManager(File directory, ModuleManager modules) {
        this.directory = directory;
        this.modules = modules;
    }

    public void save(String name) {
        JsonObject root = new JsonObject();
        for (Module module : modules.all()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("enabled", module.isEnabled());
            entry.addProperty("key", module.getKey());
            entry.addProperty("reminder", module.isReminder());
            entry.addProperty("hidden", module.isHidden());
            JsonObject settings = new JsonObject();
            JsonObject listed = new JsonObject();
            for (Setting setting : module.getSettings()) {
                settings.add(setting.getName(), setting.save());
                listed.addProperty(setting.listKey(), setting.isListed());
            }
            entry.add("settings", settings);
            entry.add("listed", listed);
            root.add(module.getName(), entry);
        }
        try {
            FileUtils.writeStringToFile(file(name), new GsonBuilder().setPrettyPrinting().create().toJson(root), "UTF-8");
        } catch (IOException e) {
            LOG.error("Could not save config " + name, e);
        }
    }

    public void load(String name) {
        File file = file(name);
        if (!file.isFile()) {
            return;
        }
        try {
            JsonObject root = new JsonParser().parse(FileUtils.readFileToString(file, "UTF-8")).getAsJsonObject();
            for (Module module : modules.all()) {
                if (!root.has(module.getName())) {
                    continue;
                }
                JsonObject entry = root.getAsJsonObject(module.getName());
                if (entry.has("key")) {
                    module.setKey(entry.get("key").getAsInt());
                }
                if (entry.has("reminder")) {
                    module.setReminder(entry.get("reminder").getAsBoolean());
                }
                if (entry.has("hidden")) {
                    module.setHidden(entry.get("hidden").getAsBoolean());
                }
                if (entry.has("settings")) {
                    JsonObject settings = entry.getAsJsonObject("settings");
                    for (Setting setting : module.getSettings()) {
                        JsonElement value = settings.get(setting.getName());
                        if (value != null) {
                            setting.load(value);
                        }
                    }
                }
                if (entry.has("listed")) {
                    JsonObject listed = entry.getAsJsonObject("listed");
                    for (Setting setting : module.getSettings()) {
                        if (listed.has(setting.listKey())) {
                            setting.setListed(listed.get(setting.listKey()).getAsBoolean());
                        }
                    }
                }
                if (entry.has("enabled") && module.restoresEnabled()) {
                    module.setEnabled(entry.get("enabled").getAsBoolean());
                }
            }
        } catch (Exception e) {
            // A broken file shouldn't stop the game from starting.
            LOG.error("Could not load config " + name, e);
        }
    }

    private File file(String name) {
        return new File(directory, name + ".json");
    }
}
