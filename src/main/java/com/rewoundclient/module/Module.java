package com.rewoundclient.module;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.render.Notifications;
import com.rewoundclient.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for every module. While a module is enabled it is registered on the
 * Forge event bus, so subclasses only need to add @SubscribeEvent methods.
 */
public abstract class Module {

    protected final Minecraft mc = Minecraft.getMinecraft();

    private final String name;
    private final Category category;
    private final List<Setting> settings = new ArrayList<Setting>();
    private int key = Keyboard.KEY_NONE;
    private boolean enabled;
    private boolean reminder;
    private boolean hidden;

    protected Module(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    /** Called when the module is switched on. The player may be null (e.g. at startup). */
    protected void onEnable() {
    }

    /** Called when the module is switched off. The player may be null. */
    protected void onDisable() {
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean value) {
        if (enabled == value) {
            return;
        }
        enabled = value;
        if (value) {
            MinecraftForge.EVENT_BUS.register(this);
            onEnable();
        } else {
            MinecraftForge.EVENT_BUS.unregister(this);
            onDisable();
        }
        // No player means the game is still starting up.
        if (mc.thePlayer != null) {
            RewoundClient.INSTANCE.getModules().get(Notifications.class).push(name, value);
        }
    }

    /** Whether the module is left off the HUD's module list. */
    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean value) {
        hidden = value;
    }

    /** Whether the Reminders overlay lists this module. */
    public boolean isReminder() {
        return reminder;
    }

    public void setReminder(boolean value) {
        reminder = value;
    }

    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public String getName() {
        return name;
    }

    public Category getCategory() {
        return category;
    }

    public int getKey() {
        return key;
    }

    public void setKey(int key) {
        this.key = key;
    }

    /** Removes the bind. Modules that must stay reachable override this. */
    public void clearKey() {
        key = Keyboard.KEY_NONE;
    }

    /** Whether loading a config may switch this module on or off. */
    public boolean restoresEnabled() {
        return true;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
