package com.rewoundclient.module.movement;

import com.rewoundclient.mixin.AccessorMinecraft;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Speeds up or slows down your whole game. */
public class Timer extends Module {

    private final NumberSetting speed = add(new NumberSetting("Speed", 1.3, 0.1, 5.0, 0.1));

    public Timer() {
        super("Timer", Category.MOVEMENT);
        speed.setListed(true);
    }

    @Override
    public boolean restoresEnabled() {
        return false;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            ((AccessorMinecraft) mc).rewound$getTimer().timerSpeed = (float) speed.get();
        }
    }

    @Override
    protected void onDisable() {
        ((AccessorMinecraft) mc).rewound$getTimer().timerSpeed = 1.0F;
    }
}
