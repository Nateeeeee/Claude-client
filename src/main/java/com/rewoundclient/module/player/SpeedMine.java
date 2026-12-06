package com.rewoundclient.module.player;

import com.rewoundclient.mixin.AccessorPlayerController;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Finishes breaking blocks early, with no pause between them. */
public class SpeedMine extends Module {

    private final NumberSetting finish = add(new NumberSetting("Finish at", 0.7, 0.3, 1.0, 0.05));

    public SpeedMine() {
        super("SpeedMine", Category.PLAYER);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START && mc.thePlayer != null && mc.playerController != null) {
            AccessorPlayerController controller = (AccessorPlayerController) mc.playerController;
            controller.rewound$setBlockHitDelay(0);
            if (controller.rewound$getCurBlockDamageMP() >= finish.get()) {
                controller.rewound$setCurBlockDamageMP(1.0F);
            }
        }
    }
}
