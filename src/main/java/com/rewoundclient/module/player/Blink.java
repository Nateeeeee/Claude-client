package com.rewoundclient.module.player;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.network.INetHandler;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C01PacketChatMessage;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.network.play.server.S40PacketDisconnect;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds back packets and lets them go all at once.
 * Sent holds yours (others see you stand still), Received holds the server's (the world
 * freezes for you), Both does both. Pulse releases them on a timer.
 * Ported from LiquidBounce (https://github.com/CCBlueX/LiquidBounce, GPL-3.0).
 */
public class Blink extends Module {

    private static final int FAKE_ID = -69420;

    private final ModeSetting mode = add(new ModeSetting("Mode", "Sent", "Received", "Both"));
    private final BooleanSetting pulse = add(new BooleanSetting("Pulse", false));
    private final NumberSetting delay = add(new NumberSetting("Pulse ms", 1000, 500, 5000, 100));
    private final BooleanSetting fakePlayer = add(new BooleanSetting("Fake player", true));
    private final BooleanSetting path = add(new BooleanSetting("Show path", true));

    private final List<Packet> sent = new ArrayList<Packet>();
    private final List<Packet> received = new ArrayList<Packet>();
    private final List<Vec3> positions = new ArrayList<Vec3>();
    private volatile boolean active;
    private boolean releasing;
    private long since;
    private Entity fake;

    public Blink() {
        super("Blink", Category.PLAYER);
    }

    /** Never restored from the config: joining a server frozen would be a surprise. */
    @Override
    public boolean restoresEnabled() {
        return false;
    }

    public boolean isFake(Entity entity) {
        return entity != null && entity == fake;
    }

    private boolean holdsSent() {
        return !"Received".equals(mode.get());
    }

    private boolean holdsReceived() {
        return !"Sent".equals(mode.get());
    }

    /** Called for every outgoing packet. Returns true if it is being held back. */
    public boolean holdSent(Packet packet) {
        if (!active || releasing || !holdsSent() || mc.thePlayer == null || mc.thePlayer.isDead
                || packet instanceof C01PacketChatMessage) {
            return false;
        }
        synchronized (sent) {
            sent.add(packet);
        }
        if (packet instanceof C03PacketPlayer && ((C03PacketPlayer) packet).isMoving()) {
            C03PacketPlayer move = (C03PacketPlayer) packet;
            positions.add(new Vec3(move.getPositionX(), move.getPositionY(), move.getPositionZ()));
        }
        return true;
    }

    /** Called on the network thread for every incoming packet. */
    public boolean holdReceived(Packet packet) {
        if (!active || !holdsReceived() || mc.thePlayer == null || mc.thePlayer.ticksExisted <= 10
                || !packet.getClass().getName().startsWith("net.minecraft.network.play.server.")
                || packet instanceof S02PacketChat) {
            return false;
        }
        if (packet instanceof S29PacketSoundEffect
                && "game.player.hurt".equals(((S29PacketSoundEffect) packet).getSoundName())) {
            return false;
        }
        if (packet instanceof S01PacketJoinGame || packet instanceof S07PacketRespawn
                || packet instanceof S40PacketDisconnect) {
            // Let go of everything first, so the held packets don't land in the next world.
            mc.addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    setEnabled(false);
                }
            });
            return false;
        }
        synchronized (received) {
            received.add(packet);
        }
        return true;
    }

    /** The server moved you: the movement being held is out of date. */
    public void onServerTeleport() {
        synchronized (sent) {
            for (int i = sent.size() - 1; i >= 0; i--) {
                if (sent.get(i) instanceof C03PacketPlayer) {
                    sent.remove(i);
                }
            }
        }
        positions.clear();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) {
            return;
        }
        if (mc.thePlayer.isDead || mc.thePlayer.ticksExisted <= 10) {
            release();
            return;
        }
        // Switching mode lets go of whatever the new one doesn't hold.
        if (!holdsSent()) {
            releaseSent();
        }
        if (!holdsReceived()) {
            releaseReceived();
        }
        if (pulse.get() && System.currentTimeMillis() - since >= delay.get()) {
            release();
            spawnFake();
        }
    }

    private void releaseSent() {
        List<Packet> out;
        synchronized (sent) {
            out = new ArrayList<Packet>(sent);
            sent.clear();
        }
        if (mc.getNetHandler() == null) {
            return;
        }
        releasing = true;
        for (Packet packet : out) {
            mc.getNetHandler().addToSendQueue(packet);
        }
        releasing = false;
    }

    @SuppressWarnings("unchecked")
    private void releaseReceived() {
        List<Packet> in;
        synchronized (received) {
            in = new ArrayList<Packet>(received);
            received.clear();
        }
        for (Packet packet : in) {
            if (mc.getNetHandler() == null) {
                return;
            }
            try {
                ((Packet<INetHandler>) packet).processPacket(mc.getNetHandler());
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }
    }

    private void release() {
        releaseReceived();
        releaseSent();
        positions.clear();
        removeFake();
        since = System.currentTimeMillis();
    }

    private void spawnFake() {
        if (!fakePlayer.get() || !holdsSent() || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        EntityOtherPlayerMP copy = new EntityOtherPlayerMP(mc.theWorld, mc.thePlayer.getGameProfile());
        copy.copyLocationAndAnglesFrom(mc.thePlayer);
        copy.rotationYawHead = mc.thePlayer.rotationYawHead;
        copy.renderYawOffset = mc.thePlayer.renderYawOffset;
        copy.inventory = mc.thePlayer.inventory;
        fake = copy;
        mc.theWorld.addEntityToWorld(FAKE_ID, copy);
    }

    private void removeFake() {
        if (fake != null && mc.theWorld != null) {
            mc.theWorld.removeEntityFromWorld(FAKE_ID);
        }
        fake = null;
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        if (!path.get() || positions.size() < 2) {
            return;
        }
        int rgb = Theme.color(0);
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(2.0F);
        GlStateManager.color((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, 1.0F);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (Vec3 at : positions) {
            GL11.glVertex3d(at.xCoord - mc.getRenderManager().viewerPosX,
                    at.yCoord - mc.getRenderManager().viewerPosY, at.zCoord - mc.getRenderManager().viewerPosZ);
        }
        GL11.glEnd();
        GL11.glLineWidth(1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    /** Leaving the world: nothing held is worth sending any more. */
    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            drop();
            setEnabled(false);
        }
    }

    private void drop() {
        synchronized (sent) {
            sent.clear();
        }
        synchronized (received) {
            received.clear();
        }
        positions.clear();
        fake = null;
    }

    @Override
    protected void onEnable() {
        drop();
        since = System.currentTimeMillis();
        active = true;
        spawnFake();
    }

    @Override
    protected void onDisable() {
        active = false;
        if (mc.thePlayer == null) {
            drop();
        } else {
            release();
        }
    }
}
