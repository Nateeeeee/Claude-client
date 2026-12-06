package com.rewoundclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A number with limits, shown as a slider in the click GUI. */
public class NumberSetting extends Setting {

    private final double min;
    private final double max;
    private final double step;
    private double value;
    private String unit;

    public NumberSetting(String name, double value, double min, double max, double step) {
        super(name);
        this.min = min;
        this.max = max;
        this.step = step;
        set(value);
    }

    public double get() {
        return value;
    }

    public void set(double newValue) {
        double snapped = Math.round(newValue / step) * step;
        value = Math.max(min, Math.min(max, snapped));
    }

    /** Where the value sits between the limits, from 0 to 1. */
    public double fraction() {
        return (value - min) / (max - min);
    }

    public void setFraction(double fraction) {
        set(min + (max - min) * Math.max(0.0, Math.min(1.0, fraction)));
    }

    @Override
    public String display() {
        if (step >= 1.0) {
            return String.valueOf(Math.round(value));
        }
        return String.format("%.2f", value);
    }

    /** Puts this on the module list from the start, as the value followed by a letter. */
    public NumberSetting shortAs(String letter) {
        unit = letter;
        setListed(true);
        return this;
    }

    @Override
    public boolean isShort() {
        return unit != null;
    }

    @Override
    public String listKey() {
        // A key of its own, so a choice saved before this had a short form doesn't hide it.
        return unit == null ? getName() : getName() + " short";
    }

    @Override
    public String info() {
        return unit == null ? getName() + " " + display() : display() + unit;
    }

    @Override
    public void click(int button) {
        set(button == 0 ? value + step : value - step);
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    @Override
    public void load(JsonElement element) {
        set(element.getAsDouble());
    }
}
