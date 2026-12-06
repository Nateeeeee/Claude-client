package com.rewoundclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Arrays;

/** One choice out of a list. The first option is the default. */
public class ModeSetting extends Setting {

    private final String[] modes;
    private int index;

    public ModeSetting(String name, String... modes) {
        super(name);
        this.modes = modes;
    }

    public String get() {
        return modes[index];
    }

    public void set(String mode) {
        int found = Arrays.asList(modes).indexOf(mode);
        if (found >= 0) {
            index = found;
        }
    }

    @Override
    public String display() {
        return get();
    }

    @Override
    public void click(int button) {
        index = (index + (button == 0 ? 1 : modes.length - 1)) % modes.length;
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(get());
    }

    @Override
    public void load(JsonElement element) {
        int found = Arrays.asList(modes).indexOf(element.getAsString());
        if (found >= 0) {
            index = found;
        }
    }
}
