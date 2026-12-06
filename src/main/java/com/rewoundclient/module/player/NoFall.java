package com.rewoundclient.module.player;

import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.ModeSetting;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Packet: sends an extra "on ground" packet during a fall.
 * Spoof: marks the normal movement packet as on ground instead.
 */
public class NoFall extends Module {

    private static final float TRIGGER = 2.5F;

    private final ModeSetting mode = add(new ModeSetting("Mode", "Packet", "Spoof"));

    /** Fall distance already reported to the server. */
    private float handled;

    public NoFall() {
        super("NoFall", Category.PLAYER);
    }

    @SubscribeEvent
    public void onPreMotion(MotionEvent.Pre event) {
        float fallen = mc.thePlayer.fallDistance;
        if (fallen < handled) {
            handled = 0;
        }
        if (fallen - handled < TRIGGER || mc.thePlayer.capabilities.isFlying) {
            return;
        }
        handled = fallen;
        if ("Spoof".equals(mode.get())) {
            event.onGround = true;
        } else {
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer(true));
        }
    }

    @Override
    protected void onEnable() {
        handled = 0;
    }
}
