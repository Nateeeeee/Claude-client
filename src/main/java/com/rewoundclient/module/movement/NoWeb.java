package com.rewoundclient.module.movement;

import com.rewoundclient.mixin.AccessorEntity;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Cobwebs don't slow you down. */
public class NoWeb extends Module {

    public NoWeb() {
        super("NoWeb", Category.MOVEMENT);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START && mc.thePlayer != null) {
            ((AccessorEntity) mc.thePlayer).rewound$setIsInWeb(false);
        }
    }
}
