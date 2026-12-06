package com.rewoundclient.gui;

import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.combat.KillAura;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Puts a KillAura switch at the top of every in-game menu, as a way out when one keeps reopening. */
public class ScreenButtons {

    private static final int ID = 0x52574B41;

    private final ModuleManager modules;

    public ScreenButtons(ModuleManager modules) {
        this.modules = modules;
    }

    @SubscribeEvent
    public void onInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (Minecraft.getMinecraft().theWorld == null || event.gui instanceof ClickGui) {
            return;
        }
        event.buttonList.add(new GuiButton(ID, event.gui.width / 2 - 60, 2, 120, 20, label()));
    }

    @SubscribeEvent
    public void onPress(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.button.id != ID) {
            return;
        }
        KillAura aura = modules.get(KillAura.class);
        aura.toggle();
        event.button.displayString = label();
        event.setCanceled(true);
    }

    private String label() {
        return modules.get(KillAura.class).isEnabled() ? "Disable KillAura" : "Enable KillAura";
    }
}
