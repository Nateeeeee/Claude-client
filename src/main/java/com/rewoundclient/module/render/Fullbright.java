package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;

public class Fullbright extends Module {

    private static final float BRIGHT = 100.0F;

    private float previousGamma = 1.0F;

    public Fullbright() {
        super("Fullbright", Category.RENDER);
    }

    @Override
    protected void onEnable() {
        // The game may have saved the boosted value last session; don't restore to that.
        previousGamma = Math.min(mc.gameSettings.gammaSetting, 1.0F);
        mc.gameSettings.gammaSetting = BRIGHT;
    }

    @Override
    protected void onDisable() {
        mc.gameSettings.gammaSetting = previousGamma;
    }
}
