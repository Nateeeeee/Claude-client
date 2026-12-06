package com.rewoundclient.module.movement;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Walks up blocks without jumping. NCP mode climbs one block and tells the server the two
 * heights a real jump would have passed through. Vanilla mode climbs up to the chosen height.
 */
public class Step extends Module {

    private static final float NORMAL = 0.6F;

    private final ModeSetting mode = add(new ModeSetting("Mode", "NCP", "Vanilla"));
    private final NumberSetting height = add(new NumberSetting("Vanilla height", 1.0, 1.0, 2.5, 0.5));

    private boolean tracking;
    private double startX;
    private double startY;
    private double startZ;

    public Step() {
        super("Step", Category.MOVEMENT);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null) {
            return;
        }
        boolean allowed = !mc.thePlayer.isInWater() && !mc.thePlayer.isInLava() && !mc.thePlayer.isOnLadder()
                && !mc.gameSettings.keyBindJump.isKeyDown()
                && !RewoundClient.INSTANCE.getModules().get(Fly.class).isEnabled();
        mc.thePlayer.stepHeight = !allowed ? NORMAL : "NCP".equals(mode.get()) ? 1.0F : (float) height.get();
    }

    /** Before the player's movement is worked out. */
    public void beforeMove() {
        tracking = isEnabled() && "NCP".equals(mode.get()) && mc.thePlayer.onGround;
        startX = mc.thePlayer.posX;
        startY = mc.thePlayer.getEntityBoundingBox().minY;
        startZ = mc.thePlayer.posZ;
    }

    /** After it: if that was a step up, fill in the climb before the final position is sent. */
    public void afterMove() {
        if (!tracking) {
            return;
        }
        tracking = false;
        double rise = mc.thePlayer.getEntityBoundingBox().minY - startY;
        if (rise > NORMAL && rise <= 1.01 && mc.thePlayer.onGround) {
            for (double part : new double[]{0.42, 0.753}) {
                mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                        startX, startY + rise * part, startZ, false));
            }
        }
    }

    @Override
    protected void onDisable() {
        tracking = false;
        if (mc.thePlayer != null) {
            mc.thePlayer.stepHeight = NORMAL;
        }
    }
}
