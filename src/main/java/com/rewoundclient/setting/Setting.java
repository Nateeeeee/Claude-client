package com.rewoundclient.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

public abstract class Setting {

    private final String name;

    private boolean listed;
    private BooleanSupplier shown;

    protected Setting(String name) {
        this.name = name;
        // The settings that say which mode a module is in are shown unless turned off.
        listed = name.equals("Mode") || name.equals("Targeting");
    }

    /** Hides the setting whenever it has no effect. */
    public void showWhen(BooleanSupplier condition) {
        shown = condition;
    }

    public boolean isVisible() {
        return shown == null || shown.getAsBoolean();
    }

    /** Whether the HUD's module list shows this setting beside the module. */
    public boolean isListed() {
        return listed;
    }

    public void setListed(boolean value) {
        listed = value;
    }

    /** The name the module list choice is saved under. */
    public String listKey() {
        return name;
    }

    /** Whether this is written as a bare value, set off from its neighbour by a space only. */
    public boolean isShort() {
        return false;
    }

    /** The text for the module list, or null to show nothing. */
    public String info() {
        return display();
    }

    public String getName() {
        return name;
    }

    /** Text shown next to the name in the click GUI. */
    public abstract String display();

    /** Handles a click in the GUI. Button 0 is left, 1 is right. */
    public abstract void click(int button);

    public abstract JsonElement save();

    public abstract void load(JsonElement value);
}
