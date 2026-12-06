/*
 * The Vanilla and Extra tower sequences are adapted from OpenMyau-Plus
 * (https://github.com/IamNespola/OpenMyau-Plus), licensed under the GNU GPL v3.0.
 * Changes: rewritten for this client; the standing-still edge nudge was left out.
 */
package com.rewoundclient.module.player;

import com.rewoundclient.util.MoveUtil;
import net.minecraft.client.entity.EntityPlayerSP;

import java.util.Random;

/** Vertical movement for building straight up while the jump key is held. */
class Tower {

    private static final double GRAVITY_TICK = -0.0784000015258789;

    private final Random random = new Random();
    private int step;
    private int cycles;
    private double startY;

    void reset() {
        step = 0;
        cycles = 0;
    }

    void move(String mode, EntityPlayerSP player, double lowHopSpeed) {
        if ("Vanilla".equals(mode)) {
            vanilla(player);
        } else if ("Extra".equals(mode)) {
            extra(player);
        } else if ("Lowhop".equals(mode)) {
            lowHop(player, lowHopSpeed);
        }
    }

    /** Whether the player is level with a block boundary, ready to start the next rise. */
    private static boolean aligned(EntityPlayerSP player) {
        return (int) (player.posY % 1.0 * 100.0) == 0;
    }

    private void vanilla(EntityPlayerSP player) {
        switch (step) {
            case 0:
                if (player.onGround) {
                    step = 1;
                    player.motionY = GRAVITY_TICK;
                }
                break;
            case 1:
                if (aligned(player)) {
                    step = 2;
                    player.motionY = 0.42F;
                } else {
                    step = 0;
                }
                break;
            case 2:
                step = 3;
                player.motionY = 0.75 - player.posY % 1.0;
                break;
            default:
                step = 1;
                player.motionY = 1.0 - player.posY % 1.0;
                break;
        }
    }

    private void extra(EntityPlayerSP player) {
        switch (step) {
            case 0:
                if (player.onGround) {
                    step = 1;
                    player.motionY = GRAVITY_TICK;
                }
                break;
            case 1:
                if (aligned(player)) {
                    step = 2;
                    cycles++;
                    player.motionY = 0.42F;
                } else {
                    reset();
                }
                break;
            case 2:
                step = 3;
                player.motionY -= 0.00101 + random.nextDouble() * 0.00008;
                break;
            case 3:
                if (cycles >= 4) {
                    step = 4;
                    cycles = 0;
                } else {
                    step = 1;
                    player.motionY = 1.0 - player.posY % 1.0;
                }
                break;
            case 4:
                step = 5;
                break;
            default:
                step = 1;
                player.motionY -= 0.08;
                player.motionY *= 0.98F;
                player.motionY -= 0.08;
                player.motionY *= 0.98F;
                break;
        }
    }

    /**
     * A hop at lowhop speed that is cut off just after clearing one block: rises for three
     * ticks, drops straight onto the block placed underneath, and hops again.
     */
    private void lowHop(EntityPlayerSP player, double speed) {
        if (player.onGround) {
            startY = Math.floor(player.posY + 0.01);
            player.motionY = 0.42F;
            step = 1;
        } else if (step > 0 && ++step == 4) {
            // Just over the new block (about 1.001 up). Come down onto it instead of rising on.
            player.motionY = GRAVITY_TICK;
            step = 0;
        }
        if (MoveUtil.isMoving(player)) {
            MoveUtil.strafe(player, speed);
        }
    }
}
