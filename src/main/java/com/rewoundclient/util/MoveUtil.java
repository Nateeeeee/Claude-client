package com.rewoundclient.util;

import net.minecraft.client.entity.EntityPlayerSP;

public final class MoveUtil {

    private MoveUtil() {
    }

    public static boolean isMoving(EntityPlayerSP player) {
        return player.movementInput.moveForward != 0 || player.movementInput.moveStrafe != 0;
    }

    public static double speed(EntityPlayerSP player) {
        return Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
    }

    /** Points horizontal motion where the movement keys are pointing, at the given speed. */
    public static void strafe(EntityPlayerSP player, double speed) {
        if (!isMoving(player)) {
            player.motionX = 0;
            player.motionZ = 0;
            return;
        }
        double angle = Math.toDegrees(Math.atan2(-player.movementInput.moveStrafe, player.movementInput.moveForward));
        double yaw = Math.toRadians(player.rotationYaw + angle);
        player.motionX = -Math.sin(yaw) * speed;
        player.motionZ = Math.cos(yaw) * speed;
    }
}
