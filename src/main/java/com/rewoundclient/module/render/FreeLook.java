package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/**
 * Look around in third person while you keep walking and aiming where you were. The camera has
 * its own angles, swapped in only while the world is drawn, so the server sees nothing.
 */
public class FreeLook extends Module {

    private final BooleanSetting hold = add(new BooleanSetting("Hold key", true));

    private float yaw;
    private float pitch;
    private int viewBefore;
    private boolean active;
    private boolean swapped;
    private float realYaw;
    private float realPitch;
    private float realPrevYaw;
    private float realPrevPitch;

    public FreeLook() {
        super("FreeLook", Category.RENDER);
        setKey(Keyboard.KEY_V);
    }

    /** Takes the mouse movement for the camera. Returns true if the player shouldn't turn. */
    public boolean turn(Entity entity, float deltaYaw, float deltaPitch) {
        if (!isEnabled() || !active || entity != mc.thePlayer) {
            return false;
        }
        yaw += deltaYaw * 0.15F;
        pitch = Math.max(-90.0F, Math.min(90.0F, pitch - deltaPitch * 0.15F));
        return true;
    }

    /** Gives the player the camera's angles while the world is drawn. */
    public void swapIn() {
        if (!isEnabled() || !active || swapped || mc.thePlayer == null) {
            return;
        }
        realYaw = mc.thePlayer.rotationYaw;
        realPitch = mc.thePlayer.rotationPitch;
        realPrevYaw = mc.thePlayer.prevRotationYaw;
        realPrevPitch = mc.thePlayer.prevRotationPitch;
        swapped = true;
        camera();
    }

    public void swapOut() {
        if (!swapped) {
            return;
        }
        swapped = false;
        real();
    }

    /** The player's own pitch, given what the field holds while FreeLook may have swapped it. */
    float pitch(float current) {
        return swapped ? realPitch : current;
    }

    private void camera() {
        mc.thePlayer.rotationYaw = mc.thePlayer.prevRotationYaw = yaw;
        mc.thePlayer.rotationPitch = mc.thePlayer.prevRotationPitch = pitch;
    }

    private void real() {
        mc.thePlayer.rotationYaw = realYaw;
        mc.thePlayer.rotationPitch = realPitch;
        mc.thePlayer.prevRotationYaw = realPrevYaw;
        mc.thePlayer.prevRotationPitch = realPrevPitch;
    }

    /** Your own model is still drawn looking where you really look. */
    @SubscribeEvent
    public void onPlayerPre(RenderPlayerEvent.Pre event) {
        if (swapped && event.entityPlayer == mc.thePlayer) {
            real();
        }
    }

    @SubscribeEvent
    public void onPlayerPost(RenderPlayerEvent.Post event) {
        if (swapped && event.entityPlayer == mc.thePlayer) {
            camera();
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && mc.thePlayer != null && mc.currentScreen == null
                && hold.get() && getKey() != Keyboard.KEY_NONE && !Keyboard.isKeyDown(getKey())) {
            setEnabled(false);
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        setEnabled(false);
    }

    @Override
    public boolean restoresEnabled() {
        return false;
    }

    @Override
    protected void onEnable() {
        active = mc.thePlayer != null;
        if (active) {
            yaw = mc.thePlayer.rotationYaw;
            pitch = mc.thePlayer.rotationPitch;
            viewBefore = mc.gameSettings.thirdPersonView;
            mc.gameSettings.thirdPersonView = 1;
        }
    }

    @Override
    protected void onDisable() {
        swapOut();
        if (active) {
            mc.gameSettings.thirdPersonView = viewBefore;
            mc.renderGlobal.setDisplayListEntitiesDirty();
        }
        active = false;
    }
}
