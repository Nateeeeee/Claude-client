package com.rewoundclient.module.movement;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.MoveUtil;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Saves you from falling into the void.
 *
 * Flag: once you've fallen far enough, sends one impossible position so the anticheat sets
 * you back itself. Nothing is delayed.
 *
 * Blink: movement is held back while you are in the air over the void. Landing sends it all.
 * Falling too far throws it away and puts you back where you last stood.
 *
 * FlyFlag, TeleportBack, OnGroundSpoof, MotionTeleport-Flag, GhostBlock and the landing
 * marker are ported from LiquidBounce (https://github.com/CCBlueX/LiquidBounce, GPL-3.0).
 * They act once you've fallen "Fall distance" with nothing at all to land on.
 */
public class AntiVoid extends Module {

    /** Holding packets longer than this risks being kicked. */
    private static final int MAX_TICKS = 80;

    private final ModeSetting mode = add(new ModeSetting("Mode", "Flag", "Blink", "FlyFlag",
            "TeleportBack", "OnGroundSpoof", "MotionTeleport-Flag", "GhostBlock"));
    private final NumberSetting fallDistance = add(new NumberSetting("Fall distance", 6, 2, 20, 1));

    private final BooleanSetting marker = add(new BooleanSetting("Landing marker", true));

    /** Where the current fall will end, or null if on the ground or no landing is in sight. */
    private BlockPos landing;
    private boolean ghost;
    private boolean hasBack;
    private double backX;
    private double backY;
    private double backZ;

    private final List<Packet> held = new ArrayList<Packet>();
    private boolean holding;
    private boolean sending;
    private boolean hasSafe;
    private double safeX;
    private double safeY;
    private double safeZ;
    private int ticks;
    private int flagCooldown;

    public AntiVoid() {
        super("AntiVoid", Category.MOVEMENT);
    }

    /** Called for every outgoing packet. Returns true if the packet is being held back. */
    public boolean hold(Packet packet) {
        if (!holding || sending) {
            return false;
        }
        if (packet instanceof C03PacketPlayer || packet instanceof C02PacketUseEntity
                || packet instanceof C07PacketPlayerDigging || packet instanceof C08PacketPlayerBlockPlacement
                || packet instanceof C09PacketHeldItemChange || packet instanceof C0APacketAnimation
                || packet instanceof C0BPacketEntityAction) {
            held.add(packet);
            return true;
        }
        return false;
    }

    /** Called when the server moves you: the held movement is out of date. */
    public void onServerTeleport() {
        ghost = false;
        release(false);
        hasSafe = false;
    }

    /** Runs before this tick's movement packet is sent. */
    @SubscribeEvent
    public void onPreMotion(MotionEvent.Pre event) {
        if (!canAct()) {
            release(true);
            hasSafe = false;
            return;
        }
        if ("Flag".equals(mode.get())) {
            release(true);
            flag();
            return;
        }
        if (!"Blink".equals(mode.get())) {
            release(true);
            return;
        }
        if (mc.thePlayer.onGround) {
            release(true);
            if (!overVoid()) {
                safeX = mc.thePlayer.posX;
                safeY = mc.thePlayer.posY;
                safeZ = mc.thePlayer.posZ;
                hasSafe = true;
            }
        } else if (!overVoid()) {
            release(true);
        } else if (hasSafe && !holding && ticks == 0) {
            holding = true;
        }
    }

    /** Asks to be set back, by claiming to be somewhere no real movement could reach. */
    private void flag() {
        if (flagCooldown > 0) {
            flagCooldown--;
        }
        if (mc.thePlayer.onGround) {
            if (!overVoid()) {
                safeY = mc.thePlayer.posY;
                hasSafe = true;
            }
        } else if (hasSafe && flagCooldown == 0 && mc.thePlayer.motionY < 0
                && safeY - mc.thePlayer.posY >= fallDistance.get() && overVoid()) {
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                    mc.thePlayer.posX, mc.thePlayer.posY + 40.0, mc.thePlayer.posZ, false));
            flagCooldown = 20;
        }
    }

    /** Pulls you back once the movement for the tick is over. */
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) {
            return;
        }
        if (mc.thePlayer.onGround) {
            ticks = 0;
        }
        if (!holding) {
            return;
        }
        ticks++;
        if (safeY - mc.thePlayer.posY >= fallDistance.get()) {
            release(false);
            mc.thePlayer.setPosition(safeX, safeY, safeZ);
            mc.thePlayer.motionX = 0.0;
            mc.thePlayer.motionY = 0.0;
            mc.thePlayer.motionZ = 0.0;
            mc.thePlayer.fallDistance = 0.0F;
            ticks = 0;
        } else if (ticks >= MAX_TICKS) {
            release(true);
        }
    }

    /** Follows every fall, and runs the modes that act on the player directly. */
    @SubscribeEvent
    public void onFall(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null || mc.isGamePaused()) {
            return;
        }
        landing = null;
        if (mc.thePlayer.onGround) {
            if (!mc.theWorld.isAirBlock(new BlockPos(mc.thePlayer).down())) {
                backX = mc.thePlayer.prevPosX;
                backY = mc.thePlayer.prevPosY;
                backZ = mc.thePlayer.prevPosZ;
                hasBack = true;
                ghost = false;
            }
            return;
        }
        if (mc.thePlayer.isOnLadder() || mc.thePlayer.isInWater()) {
            return;
        }
        landing = findLanding();
        // A drop with ground under it is left alone, however far it is.
        if (canAct() && landing == null && mc.thePlayer.fallDistance > fallDistance.get() && overVoid()) {
            act();
        }
    }

    private void act() {
        String chosen = mode.get();
        if ("FlyFlag".equals(chosen)) {
            mc.thePlayer.motionY += 0.1;
            mc.thePlayer.fallDistance = 0.0F;
        } else if ("TeleportBack".equals(chosen) && hasBack) {
            mc.thePlayer.setPosition(backX, backY, backZ);
            mc.thePlayer.motionY = 0.0;
            mc.thePlayer.fallDistance = 0.0F;
            // If the server won't accept it, don't keep trying: that only loops.
            hasBack = false;
        } else if ("OnGroundSpoof".equals(chosen)) {
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer(true));
        } else if ("MotionTeleport-Flag".equals(chosen)) {
            mc.thePlayer.setPosition(mc.thePlayer.posX, mc.thePlayer.posY + 1.0, mc.thePlayer.posZ);
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                    mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, true));
            mc.thePlayer.motionY = 0.1;
            MoveUtil.strafe(mc.thePlayer, Math.hypot(mc.thePlayer.motionX, mc.thePlayer.motionZ));
            mc.thePlayer.fallDistance = 0.0F;
        } else if ("GhostBlock".equals(chosen)) {
            ghost = true;
        }
    }

    /** GhostBlock: everything below your block height is solid, but only to you. */
    public void ghostFloor(Entity entity, AxisAlignedBB area, List<AxisAlignedBB> boxes) {
        if (!isEnabled() || !ghost || entity != mc.thePlayer || !"GhostBlock".equals(mode.get())) {
            return;
        }
        double top = Math.floor(mc.thePlayer.posY);
        if (area.minY < top) {
            boxes.add(new AxisAlignedBB(area.minX - 1.0, area.minY - 1.0, area.minZ - 1.0,
                    area.maxX + 1.0, top, area.maxZ + 1.0));
        }
    }

    /** Plays the next three seconds of the fall forward until something is in the way. */
    private BlockPos findLanding() {
        double x = mc.thePlayer.posX;
        double y = mc.thePlayer.posY;
        double z = mc.thePlayer.posZ;
        double mx = mc.thePlayer.motionX;
        double my = mc.thePlayer.motionY;
        double mz = mc.thePlayer.motionZ;
        double half = mc.thePlayer.width / 2.0;
        double[][] corners = {{0, 0}, {half, half}, {half, -half}, {-half, half}, {-half, -half}};
        for (int tick = 0; tick < 60 && y > -5.0; tick++) {
            for (double[] corner : corners) {
                MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(
                        new Vec3(x + corner[0], y, z + corner[1]),
                        new Vec3(x + corner[0] + mx, y + my, z + corner[1] + mz), false, true, false);
                if (hit != null && hit.sideHit == EnumFacing.UP) {
                    return hit.getBlockPos();
                }
            }
            x += mx;
            y += my;
            z += mz;
            my = (my - 0.08) * 0.98;
            mx *= 0.91;
            mz *= 0.91;
        }
        return null;
    }

    private double drop() {
        return mc.thePlayer.fallDistance + mc.thePlayer.posY - (landing.getY() + 1);
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent event) {
        if (!marker.get() || landing == null || drop() < 3.0) {
            return;
        }
        double x = landing.getX() - mc.getRenderManager().viewerPosX;
        double y = landing.getY() + 1.02 - mc.getRenderManager().viewerPosY;
        double z = landing.getZ() - mc.getRenderManager().viewerPosZ;
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 0.15F, 0.15F, 0.4F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3d(x, y, z);
        GL11.glVertex3d(x + 1, y, z);
        GL11.glVertex3d(x + 1, y, z + 1);
        GL11.glVertex3d(x, y, z + 1);
        GL11.glEnd();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onRenderText(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || !marker.get() || landing == null
                || drop() < 3.0) {
            return;
        }
        long fall = (long) Math.floor(drop());
        String text = fall + "m (~" + Math.max(0, fall - 3) + " damage)";
        ScaledResolution screen = new ScaledResolution(mc);
        mc.fontRendererObj.drawStringWithShadow(text,
                (screen.getScaledWidth() - mc.fontRendererObj.getStringWidth(text)) / 2,
                screen.getScaledHeight() / 2 + 14, 0xFFFF5555);
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        clear();
    }

    private boolean canAct() {
        ModuleManager modules = RewoundClient.INSTANCE.getModules();
        return mc.thePlayer.isEntityAlive() && !mc.thePlayer.capabilities.isFlying
                && !mc.thePlayer.isSpectator() && !mc.thePlayer.isRiding()
                // These are meant to carry you over the void.
                && !modules.get(Fly.class).isEnabled() && !modules.get(LongJump.class).isEnabled()
                && !modules.get(Scaffold.class).isEnabled();
    }

    /** Whether there is nothing at all to land on straight below. */
    private boolean overVoid() {
        return mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer,
                mc.thePlayer.getEntityBoundingBox().addCoord(0.0, -mc.thePlayer.posY - 2.0, 0.0)).isEmpty();
    }

    /** Stops holding. Either sends everything, or drops the movement and anything aimed from it. */
    private void release(boolean sendMovement) {
        if (!holding) {
            return;
        }
        holding = false;
        sending = true;
        if (mc.getNetHandler() != null) {
            for (Packet packet : held) {
                if (sendMovement || !(packet instanceof C03PacketPlayer || packet instanceof C02PacketUseEntity
                        || packet instanceof C08PacketPlayerBlockPlacement)) {
                    mc.getNetHandler().addToSendQueue(packet);
                }
            }
        }
        sending = false;
        held.clear();
    }

    private void clear() {
        ghost = false;
        hasBack = false;
        landing = null;
        held.clear();
        holding = false;
        hasSafe = false;
        ticks = 0;
        flagCooldown = 0;
    }

    @Override
    protected void onEnable() {
        clear();
    }

    @Override
    protected void onDisable() {
        release(true);
        clear();
    }
}
