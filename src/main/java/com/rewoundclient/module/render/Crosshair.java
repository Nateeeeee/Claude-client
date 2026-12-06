package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Your own crosshair in place of the game's. */
public class Crosshair extends Module {

    private final NumberSetting size = add(new NumberSetting("Size", 4, 1, 15, 1));
    private final NumberSetting gap = add(new NumberSetting("Gap", 2, 0, 10, 1));
    private final BooleanSetting dot = add(new BooleanSetting("Dot", false));
    private final BooleanSetting spread = add(new BooleanSetting("Move spread", true));

    public Crosshair() {
        super("Crosshair", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) {
            return;
        }
        event.setCanceled(true);
        if (mc.gameSettings.thirdPersonView != 0) {
            return;
        }
        ScaledResolution screen = new ScaledResolution(mc);
        int x = screen.getScaledWidth() / 2;
        int y = screen.getScaledHeight() / 2;
        double moving = Math.hypot(mc.thePlayer.motionX, mc.thePlayer.motionZ);
        int g = (int) gap.get() + (spread.get() ? (int) Math.min(6.0, moving * 12.0) : 0);
        int s = (int) size.get();
        line(x - g - s, y, x - g, y + 1);
        line(x + g + 1, y, x + g + s + 1, y + 1);
        line(x, y - g - s, x + 1, y - g);
        line(x, y + g + 1, x + 1, y + g + s + 1);
        if (dot.get()) {
            line(x, y, x + 1, y + 1);
        }
    }

    private void line(int x1, int y1, int x2, int y2) {
        Gui.drawRect(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xB0000000);
        Gui.drawRect(x1, y1, x2, y2, 0xFF000000 | Theme.color(0));
    }
}
