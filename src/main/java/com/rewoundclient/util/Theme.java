package com.rewoundclient.util;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.render.Hud;

import java.awt.Color;

/** The client's colours, chosen with the HUD's Theme setting. */
public final class Theme {

    public static final String[] NAMES = {"Claude", "Ice", "Rainbow", "Sunset", "Purple", "Mint", "Red", "White"};

    private Theme() {
    }

    /** An opaque RGB colour. Neighbouring indexes differ slightly, so lists ripple. */
    public static int color(int index) {
        return color(RewoundClient.INSTANCE.getModules().get(Hud.class).theme(), index);
    }

    /** The same, for a theme that need not be the chosen one. */
    public static int color(String name, int index) {
        long now = System.currentTimeMillis();
        if ("Rainbow".equals(name)) {
            return Color.HSBtoRGB((now % 4000L) / 4000.0F + index * 0.04F, 0.65F, 1.0F) & 0xFFFFFF;
        }
        float t = (float) (Math.sin(now / 600.0 - index * 0.45) + 1.0) / 2.0F;
        if ("Claude".equals(name)) {
            return blend(0xD97757, 0xF2B79F, t);
        }
        if ("Sunset".equals(name)) {
            return blend(0xFF6F61, 0xFFD54F, t);
        }
        if ("Purple".equals(name)) {
            return blend(0xB388FF, 0xFF80AB, t);
        }
        if ("Mint".equals(name)) {
            return blend(0x69F0AE, 0x40C4FF, t);
        }
        if ("Red".equals(name)) {
            return blend(0xFF1744, 0xFF8A80, t);
        }
        if ("White".equals(name)) {
            return blend(0xFFFFFF, 0xB0B0B0, t);
        }
        return blend(0x29B6F6, 0xB3E5FC, t);
    }

    public static int blend(int from, int to, float t) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255;
            int b = to >> shift & 255;
            result |= (int) (a + (b - a) * t) << shift;
        }
        return result;
    }
}
