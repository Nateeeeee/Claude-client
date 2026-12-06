package com.rewoundclient.module.render;

import com.rewoundclient.gui.ClickGui;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Opens the click GUI (Right Shift by default), then switches itself off again. */
public class ClickGuiModule extends Module {

    private final ModeSetting style = add(new ModeSetting("Style", "Rise", "Compact", "Dropdown"));
    private final ModeSetting colors = add(new ModeSetting("Colors", "Dark", "Midnight", "Light"));
    private final NumberSetting dim = add(new NumberSetting("Background dim", 30, 0, 80, 5));

    public String style() {
        return style.get();
    }

    public String colors() {
        return colors.get();
    }

    /** The colour drawn over the game behind the menu. */
    public int shade() {
        return (int) (dim.get() * 2.55) << 24;
    }

    public ClickGuiModule() {
        super("ClickGUI", Category.RENDER);
        setKey(Keyboard.KEY_RSHIFT);
    }

    /** Without a key the menu couldn't be opened again, so fall back to the default. */
    @Override
    public void clearKey() {
        setKey(Keyboard.KEY_RSHIFT);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && mc.thePlayer != null) {
            mc.displayGuiScreen(new ClickGui());
            setEnabled(false);
        }
    }
}
