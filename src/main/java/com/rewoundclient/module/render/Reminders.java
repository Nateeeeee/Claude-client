package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Shows at the top of the screen whether chosen modules are on or off. Choose them with the
 * Remind row under each module in the click GUI.
 */
public class Reminders extends Module {

    private final ModuleManager modules;
    private final NumberSetting offset = add(new NumberSetting("Y position", 4, 0, 120, 2));

    public Reminders(ModuleManager modules) {
        super("Reminders", Category.RENDER);
        this.modules = modules;
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) {
            return;
        }
        FontRenderer font = mc.fontRendererObj;
        int middle = new ScaledResolution(mc).getScaledWidth() / 2;
        int y = (int) offset.get();
        for (Module module : modules.all()) {
            if (!module.isReminder()) {
                continue;
            }
            String text = module.getName() + ": " + (module.isEnabled() ? "\u00a7aON" : "\u00a7cOFF");
            font.drawStringWithShadow(text, middle - font.getStringWidth(text) / 2, y, 0xFFFFFFFF);
            y += font.FONT_HEIGHT + 2;
        }
    }
}
