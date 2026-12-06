package com.rewoundclient;

import com.rewoundclient.config.ConfigManager;
import com.rewoundclient.gui.MenuBrand;
import com.rewoundclient.gui.ScreenButtons;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.render.RotationDisplay;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

import java.io.File;

@Mod(modid = RewoundClient.MODID, name = RewoundClient.NAME, version = RewoundClient.VERSION, clientSideOnly = true)
public class RewoundClient {

    public static final String MODID = "rewoundclient";
    public static final String NAME = "Claude Client";
    public static final String AUTHOR = "CGM";
    public static final String VERSION = "0.1.0";

    @Mod.Instance(MODID)
    public static RewoundClient INSTANCE;

    private ModuleManager modules;
    private ConfigManager config;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        modules = new ModuleManager();
        config = new ConfigManager(new File(Minecraft.getMinecraft().mcDataDir, "rewound"), modules);
        config.load("default");
        Display.setTitle(NAME + " " + VERSION + " (1.8.9)");
        MinecraftForge.EVENT_BUS.register(new MenuBrand());
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new RotationDisplay(modules));
        MinecraftForge.EVENT_BUS.register(new ScreenButtons(modules));
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        // Only react to presses made in game, not while a screen is open.
        if (!Keyboard.getEventKeyState() || Keyboard.isRepeatEvent() || Minecraft.getMinecraft().currentScreen != null) {
            return;
        }
        int key = Keyboard.getEventKey();
        if (key == Keyboard.KEY_NONE) {
            return;
        }
        for (Module module : modules.all()) {
            if (module.getKey() == key) {
                module.toggle();
            }
        }
    }

    public void shutdown() {
        if (config != null) {
            config.save("default");
        }
    }

    public ModuleManager getModules() {
        return modules;
    }

    public ConfigManager getConfig() {
        return config;
    }
}
