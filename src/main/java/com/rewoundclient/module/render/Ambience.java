package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Sets the time of day and clears the weather, on your screen only. */
public class Ambience extends Module {

    private final NumberSetting time = add(new NumberSetting("Time", 18000, 0, 24000, 500));
    private final BooleanSetting clear = add(new BooleanSetting("No rain", true));

    public Ambience() {
        super("Ambience", Category.RENDER);
    }

    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START && mc.theWorld != null) {
            mc.theWorld.setWorldTime((long) time.get());
            if (clear.get()) {
                mc.theWorld.setRainStrength(0.0F);
            }
        }
    }
}
