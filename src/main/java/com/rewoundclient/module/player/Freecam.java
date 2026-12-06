package com.rewoundclient.module.player;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.MoveUtil;
import java.util.List;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Flies the camera through anything while your body stays put. Nothing you do is sent. */
public class Freecam extends Module {

    private static final int BODY_ID = -69421;

    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1));

    private EntityOtherPlayerMP body;

    public Freecam() {
        super("Freecam", Category.PLAYER);
    }

    @Override
    public boolean restoresEnabled() {
        return false;
    }

    public boolean isBody(Entity entity) {
        return entity != null && entity == body;
    }

    /** Returns true for packets that would give away what the camera is doing. */
    public boolean hold(Packet packet) {
        return body != null && (packet instanceof C03PacketPlayer || packet instanceof C02PacketUseEntity
                || packet instanceof C07PacketPlayerDigging || packet instanceof C08PacketPlayerBlockPlacement
                || packet instanceof C0BPacketEntityAction);
    }

    public void ghost(Entity entity, List<AxisAlignedBB> boxes) {
        if (body != null && entity == mc.thePlayer) {
            boxes.clear();
        }
    }

    public boolean isFlying() {
        return body != null;
    }

    /** The server moved you: go back to your body and accept it. */
    public void onServerTeleport() {
        if (body != null) {
            body = null;
            mc.theWorld.removeEntityFromWorld(BODY_ID);
            setEnabled(false);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null || body == null) {
            return;
        }
        double y = 0.0;
        if (mc.gameSettings.keyBindJump.isKeyDown()) {
            y += speed.get() / 2.0;
        }
        if (mc.gameSettings.keyBindSneak.isKeyDown()) {
            y -= speed.get() / 2.0;
        }
        mc.thePlayer.motionY = y;
        MoveUtil.strafe(mc.thePlayer, MoveUtil.isMoving(mc.thePlayer) ? speed.get() : 0.0);
        mc.thePlayer.fallDistance = 0.0F;
    }

    @SubscribeEvent
    public void onOverlay(RenderBlockOverlayEvent event) {
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            body = null;
            setEnabled(false);
        }
    }

    @Override
    protected void onEnable() {
        if (mc.thePlayer == null) {
            return;
        }
        EntityOtherPlayerMP copy = new EntityOtherPlayerMP(mc.theWorld, mc.thePlayer.getGameProfile());
        copy.copyLocationAndAnglesFrom(mc.thePlayer);
        copy.rotationYawHead = mc.thePlayer.rotationYawHead;
        copy.inventory = mc.thePlayer.inventory;
        mc.theWorld.addEntityToWorld(BODY_ID, copy);
        body = copy;
    }

    @Override
    protected void onDisable() {
        if (body == null || mc.thePlayer == null) {
            return;
        }
        mc.thePlayer.setPositionAndRotation(body.posX, body.posY, body.posZ, body.rotationYaw, body.rotationPitch);
        mc.thePlayer.motionX = 0.0;
        mc.thePlayer.motionY = 0.0;
        mc.thePlayer.motionZ = 0.0;
        mc.theWorld.removeEntityFromWorld(BODY_ID);
        body = null;
    }
}
