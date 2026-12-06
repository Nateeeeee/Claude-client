package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * An animated cape on your own player, seen only by you. A cape image is a strip of frames one
 * above another, each twice as wide as it is tall, laid out like an ordinary cape texture.
 * Custom reads .minecraft/rewound/capes/custom.png.
 */
public class Cape extends Module {

    private final ModeSetting mode = add(new ModeSetting("Mode", "Claude", "Custom"));
    private final NumberSetting frameTime = add(new NumberSetting("Frame time ms", 100, 20, 500, 10));

    /** Frames of each cape already loaded; an empty list means it couldn't be. */
    private final Map<String, ResourceLocation[]> loaded = new HashMap<String, ResourceLocation[]>();

    public Cape() {
        super("Cape", Category.RENDER);
    }

    /** The picture to show right now, or null to leave the game's own. */
    public ResourceLocation current() {
        if (!isEnabled()) {
            return null;
        }
        ResourceLocation[] frames = frames(mode.get());
        if (frames.length == 0) {
            frames = frames("Claude");
        }
        if (frames.length == 0) {
            return null;
        }
        return frames[(int) (System.currentTimeMillis() / (long) frameTime.get() % frames.length)];
    }

    private ResourceLocation[] frames(String name) {
        ResourceLocation[] frames = loaded.get(name);
        if (frames == null) {
            frames = new ResourceLocation[0];
            try {
                BufferedImage strip = read(name);
                if (strip != null) {
                    int height = strip.getWidth() / 2;
                    frames = new ResourceLocation[strip.getHeight() / height];
                    for (int i = 0; i < frames.length; i++) {
                        DynamicTexture texture = new DynamicTexture(
                                strip.getSubimage(0, i * height, strip.getWidth(), height));
                        frames[i] = mc.getTextureManager()
                                .getDynamicTextureLocation("cape_" + name.toLowerCase() + i, texture);
                    }
                }
            } catch (Exception e) {
                LogManager.getLogger("Rewound").error("Could not load cape " + name, e);
                frames = new ResourceLocation[0];
            }
            loaded.put(name, frames);
        }
        return frames;
    }

    private BufferedImage read(String name) throws IOException {
        if ("Custom".equals(name)) {
            File file = new File(mc.mcDataDir, "rewound/capes/custom.png");
            return file.isFile() ? ImageIO.read(file) : null;
        }
        InputStream stream = Cape.class.getResourceAsStream("/assets/rewoundclient/capes/claude.png");
        try {
            return ImageIO.read(stream);
        } finally {
            stream.close();
        }
    }

    /** Switching off and on again picks up a replaced custom cape. */
    @Override
    protected void onDisable() {
        loaded.remove("Custom");
    }
}
