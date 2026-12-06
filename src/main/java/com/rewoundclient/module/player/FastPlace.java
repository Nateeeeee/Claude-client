package com.rewoundclient.module.player;

import com.rewoundclient.mixin.AccessorMinecraft;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Shortens the wait between placing blocks while you hold right click. */
public class FastPlace extends Module {

    private final NumberSetting delay = add(new NumberSetting("Delay ticks", 1, 0, 3, 1));

    public FastPlace() {
        super("FastPlace", Category.PLAYER);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START && mc.thePlayer != null) {
            AccessorMinecraft game = (AccessorMinecraft) mc;
            if (game.rewound$getRightClickDelayTimer() > delay.get()) {
                game.rewound$setRightClickDelayTimer((int) delay.get());
            }
        }
    }
}
