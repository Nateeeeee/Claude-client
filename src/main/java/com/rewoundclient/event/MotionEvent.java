package com.rewoundclient.event;

import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Fired around the movement packet the player sends each tick. Changing a field of
 * {@link Pre} changes what the server is told without changing the client.
 */
public class MotionEvent extends Event {

    public static class Pre extends MotionEvent {
        /** Height of the player's feet. */
        public double y;
        public float yaw;
        public float pitch;
        public boolean onGround;

        /** Forge needs a no-argument constructor to register listeners. */
        public Pre() {
        }

        public Pre(double y, float yaw, float pitch, boolean onGround) {
            this.y = y;
            this.yaw = yaw;
            this.pitch = pitch;
            this.onGround = onGround;
        }
    }

    public static class Post extends MotionEvent {
    }
}
