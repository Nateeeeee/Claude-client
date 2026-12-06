package com.rewoundclient.module.combat;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.movement.Fly;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.play.client.C03PacketPlayer;

/**
 * Packet: reports a tiny hop to the server just before the hit.
 * Jump: really jumps, so hits on the way down are critical.
 */
public class Criticals extends Module {

    private static final double[] NCP_HOP = {0.11, 0.1100013579, 0.0000013579};

    private final ModeSetting mode = add(new ModeSetting("Mode", "Packet", "Jump"));
    private final NumberSetting delay = add(new NumberSetting("Delay ms", 500, 0, 1000, 50));

    private long last;

    public Criticals() {
        super("Criticals", Category.COMBAT);
    }

    public void beforeAttack(Entity target) {
        if (!isEnabled() || !(target instanceof EntityLivingBase) || !mc.thePlayer.onGround
                || mc.thePlayer.isInWater() || mc.thePlayer.isInLava() || mc.thePlayer.isOnLadder()
                || mc.thePlayer.isRiding()
                || RewoundClient.INSTANCE.getModules().get(Fly.class).isEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - last < delay.get()) {
            return;
        }
        last = now;
        if ("Jump".equals(mode.get())) {
            mc.thePlayer.jump();
            return;
        }
        for (double offset : NCP_HOP) {
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                    mc.thePlayer.posX, mc.thePlayer.posY + offset, mc.thePlayer.posZ, false));
        }
        mc.thePlayer.onCriticalHit(target);
    }
}
