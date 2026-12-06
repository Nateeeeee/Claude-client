package com.rewoundclient.render;

import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.render.Hud;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Draws your own model facing where the server thinks you look, whichever module is
 * rotating you. Visible in third person (F5).
 */
public class RotationDisplay {

    private final Minecraft mc = Minecraft.getMinecraft();
    private final ModuleManager modules;

    private boolean active;
    private float yaw;
    private float pitch;
    private float previousYaw;
    private float previousPitch;
    /** The player's real model angles, saved while the server ones are being drawn. */
    private float[] saved;

    public RotationDisplay(ModuleManager modules) {
        this.modules = modules;
    }

    /** Runs after every module has had its say about the rotation. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMotion(MotionEvent.Pre event) {
        boolean changed = event.yaw != mc.thePlayer.rotationYaw || event.pitch != mc.thePlayer.rotationPitch;
        previousYaw = active ? yaw : event.yaw;
        previousPitch = active ? pitch : event.pitch;
        yaw = event.yaw;
        pitch = event.pitch;
        active = changed;
    }

    @SubscribeEvent
    public void onRenderPre(RenderPlayerEvent.Pre event) {
        EntityPlayer player = event.entityPlayer;
        if (!active || player != mc.thePlayer || mc.currentScreen != null
                || !modules.get(Hud.class).showsRotations()) {
            return;
        }
        saved = new float[]{
                player.rotationYawHead, player.prevRotationYawHead,
                player.renderYawOffset, player.prevRenderYawOffset,
                player.rotationPitch, player.prevRotationPitch};
        player.rotationYawHead = yaw;
        player.prevRotationYawHead = previousYaw;
        player.renderYawOffset = yaw;
        player.prevRenderYawOffset = previousYaw;
        player.rotationPitch = pitch;
        player.prevRotationPitch = previousPitch;
    }

    @SubscribeEvent
    public void onRenderPost(RenderPlayerEvent.Post event) {
        EntityPlayer player = event.entityPlayer;
        if (saved == null || player != mc.thePlayer) {
            return;
        }
        player.rotationYawHead = saved[0];
        player.prevRotationYawHead = saved[1];
        player.renderYawOffset = saved[2];
        player.prevRenderYawOffset = saved[3];
        player.rotationPitch = saved[4];
        player.prevRotationPitch = saved[5];
        saved = null;
    }
}
