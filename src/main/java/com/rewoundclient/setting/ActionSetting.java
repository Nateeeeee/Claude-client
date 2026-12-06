package com.rewoundclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A row in the click GUI that does something when clicked, such as opening a screen. */
public class ActionSetting extends Setting {

    private final String label;
    private final Runnable action;

    public ActionSetting(String name, String label, Runnable action) {
        super(name);
        this.label = label;
        this.action = action;
    }

    @Override
    public String display() {
        return label;
    }

    @Override
    public String info() {
        return null;
    }

    @Override
    public void click(int button) {
        action.run();
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(label);
    }

    @Override
    public void load(JsonElement value) {
    }
}
