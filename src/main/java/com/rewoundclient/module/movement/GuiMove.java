package com.rewoundclient.module.movement;

import com.rewoundclient.gui.ClickGui;
import com.rewoundclient.gui.ItemListGui;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiCommandBlock;
import net.minecraft.client.gui.GuiRepair;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Lets you walk and jump while a menu is open, except where you're typing. */
public class GuiMove extends Module {

    public GuiMove() {
        super("GuiMove", Category.MOVEMENT);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null || !allowed(mc.currentScreen)) {
            return;
        }
        KeyBinding[] keys = {mc.gameSettings.keyBindForward, mc.gameSettings.keyBindBack,
                mc.gameSettings.keyBindLeft, mc.gameSettings.keyBindRight,
                mc.gameSettings.keyBindJump, mc.gameSettings.keyBindSprint};
        for (KeyBinding key : keys) {
            int code = key.getKeyCode();
            if (code > 0) {
                KeyBinding.setKeyBindState(code, Keyboard.isKeyDown(code));
            }
        }
    }

    private static boolean allowed(GuiScreen screen) {
        return screen != null && !(screen instanceof GuiChat) && !(screen instanceof GuiRepair)
                && !(screen instanceof GuiEditSign) && !(screen instanceof GuiCommandBlock)
                && !(screen instanceof GuiScreenBook)
                && !(screen instanceof ClickGui && ((ClickGui) screen).isTyping())
                && !(screen instanceof ItemListGui);
    }
}
