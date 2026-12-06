package com.rewoundclient.module.combat;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;

/** Stops your own attacks from slowing you down and cancelling your sprint. */
public class KeepSprint extends Module {

    private double motionX;
    private double motionZ;
    private boolean sprinting;

    public KeepSprint() {
        super("KeepSprint", Category.COMBAT);
    }

    public void beforeAttack() {
        motionX = mc.thePlayer.motionX;
        motionZ = mc.thePlayer.motionZ;
        sprinting = mc.thePlayer.isSprinting();
    }

    public void afterAttack() {
        if (isEnabled()) {
            mc.thePlayer.motionX = motionX;
            mc.thePlayer.motionZ = motionZ;
            mc.thePlayer.setSprinting(sprinting);
        }
    }
}
