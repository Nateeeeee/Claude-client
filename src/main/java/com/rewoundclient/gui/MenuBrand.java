package com.rewoundclient.gui;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.util.Logo;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The client's name and logo in the corner of the main menu. */
public class MenuBrand {

    private final SmoothFont title = new SmoothFont(18);
    private final SmoothFont small = new SmoothFont(9);

    @SubscribeEvent
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!(event.gui instanceof GuiMainMenu)) {
            return;
        }
        Logo.draw(20, 20, 12, Logo.ORANGE);
        title.draw(RewoundClient.NAME, 38, 6, 0xFFF0EEE6);
        small.draw("Made by " + RewoundClient.AUTHOR, 39, 28, 0xFFD97757);
    }
}
