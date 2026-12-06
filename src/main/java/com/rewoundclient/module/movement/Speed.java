package com.rewoundclient.module.movement;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.MoveUtil;

/** Moves you faster, by bunny hopping or along the ground, with full control of direction. */
public class Speed extends Module {

    private final ModeSetting mode = add(new ModeSetting("Mode", "Hop", "Low hop", "Ground"));
    private final NumberSetting hopSpeed = add(new NumberSetting("Speed", 0.48, 0.30, 1.00, 0.02));
    private final NumberSetting groundSpeed = add(new NumberSetting("Ground speed", 0.36, 0.28, 0.80, 0.02));

    public Speed() {
        super("Speed", Category.MOVEMENT);
        hopSpeed.showWhen(() -> !ground());
        groundSpeed.showWhen(() -> ground());
    }

    private boolean ground() {
        return "Ground".equals(mode.get());
    }

    /**
     * Runs just before the player moves, so this tick's keys decide the direction: reversing
     * on the ground or in the air takes effect at once and keeps the speed.
     */
    public void beforeMove() {
        if (!isEnabled() || mc.currentScreen != null || !canRun() || !MoveUtil.isMoving(mc.thePlayer)) {
            return;
        }
        if (ground()) {
            // No jumping. The game adds this tick's walking push afterwards, so leave room for it.
            if (mc.thePlayer.onGround && !mc.gameSettings.keyBindJump.isKeyDown()) {
                MoveUtil.strafe(mc.thePlayer, Math.max(0.0, groundSpeed.get() - mc.thePlayer.getAIMoveSpeed()));
            }
            return;
        }
        if (mc.thePlayer.onGround) {
            mc.thePlayer.jump();
            if ("Low hop".equals(mode.get())) {
                mc.thePlayer.motionY = 0.36;
            }
            MoveUtil.strafe(mc.thePlayer, hopSpeed.get());
        } else {
            // Keep the momentum the game gives us, just redirect it.
            MoveUtil.strafe(mc.thePlayer, MoveUtil.speed(mc.thePlayer));
        }
    }

    private boolean canRun() {
        return !RewoundClient.INSTANCE.getModules().get(Fly.class).isEnabled()
                && !RewoundClient.INSTANCE.getModules().get(LongJump.class).isEnabled()
                && !mc.thePlayer.isInWater() && !mc.thePlayer.isInLava()
                && !mc.thePlayer.isOnLadder() && !mc.thePlayer.isSneaking() && !mc.thePlayer.isRiding();
    }
}
