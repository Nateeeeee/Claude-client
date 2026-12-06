package com.rewoundclient.module.combat;

import com.rewoundclient.mixin.AccessorMinecraft;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import java.util.Random;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Clicks for you while you hold attack. Mining is left alone. */
public class AutoClicker extends Module {

    private final NumberSetting min = add(new NumberSetting("Min CPS", 9, 1, 20, 1));
    private final NumberSetting max = add(new NumberSetting("Max CPS", 13, 1, 20, 1));
    private final BooleanSetting noDelay = add(new BooleanSetting("No hit delay", true));

    private final Random random = new Random();
    private long next;

    public AutoClicker() {
        super("AutoClicker", Category.COMBAT);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null || mc.currentScreen != null) {
            return;
        }
        if (noDelay.get()) {
            ((AccessorMinecraft) mc).rewound$setLeftClickCounter(0);
        }
        long now = System.currentTimeMillis();
        boolean mining = mc.objectMouseOver != null
                && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
        if (!mc.gameSettings.keyBindAttack.isKeyDown() || mc.thePlayer.isUsingItem() || mining) {
            next = now + 100;
            return;
        }
        if (now >= next) {
            KeyBinding.onTick(mc.gameSettings.keyBindAttack.getKeyCode());
            double cps = min.get() + random.nextDouble() * Math.max(0.0, max.get() - min.get());
            next = now + (long) (1000.0 / cps);
        }
    }
}
