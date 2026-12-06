package com.rewoundclient.module.movement;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.util.MoveUtil;

/** Changes direction in a single tick, on the ground and in the air, without losing speed. */
public class Strafe extends Module {

    private final BooleanSetting ground = add(new BooleanSetting("Ground", true));
    private final BooleanSetting air = add(new BooleanSetting("Air", true));

    public Strafe() {
        super("Strafe", Category.MOVEMENT);
    }

    /** Runs just before the player moves. */
    public void beforeMove() {
        if (!isEnabled() || mc.currentScreen != null || !MoveUtil.isMoving(mc.thePlayer)
                || !(mc.thePlayer.onGround ? ground.get() : air.get())) {
            return;
        }
        ModuleManager modules = RewoundClient.INSTANCE.getModules();
        if (mc.thePlayer.isInWater() || mc.thePlayer.isInLava() || mc.thePlayer.isOnLadder()
                || mc.thePlayer.isRiding() || mc.thePlayer.capabilities.isFlying
                || modules.get(Fly.class).isEnabled() || modules.get(LongJump.class).isEnabled()) {
            return;
        }
        MoveUtil.strafe(mc.thePlayer, MoveUtil.speed(mc.thePlayer));
    }
}
