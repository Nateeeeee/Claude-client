package com.rewoundclient.module.movement;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.util.MoveUtil;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Gets you through blocks.
 * Vanilla, Skip, Spartan, Clip, AAC, Mineplex and FullBlock are ported from LiquidBounce
 * (https://github.com/CCBlueX/LiquidBounce, GPL-3.0). Down and Up move you through a floor
 * or ceiling once, then switch off.
 * Blink: walk into a wall and you pass through it while your movement is held back; it is
 * sent once you are out the other side.
 */
public class Phase extends Module {

    private final ModeSetting mode = add(new ModeSetting("Mode", "Blink", "Vanilla", "Skip", "Spartan", "Clip",
            "AAC3.5.0", "Mineplex", "FullBlock", "Down", "Up"));

    private final ModeSetting send = add(new ModeSetting("Blink sends", "All", "End only"));

    /** Blink: give up and let go after this long. */
    private static final int MAX_HELD = 100;

    private final List<Packet> held = new ArrayList<Packet>();
    private boolean holding;
    private boolean releasing;
    private boolean entered;
    private int heldTicks;
    private int ticks;
    private boolean mineplexClip;
    private int mineplexTicks;
    private int clipState;
    private double clipValue;
    private double clipYaw;

    public Phase() {
        super("Phase", Category.MOVEMENT);
    }

    /** Being left on from last time could drop you through the world on joining. */
    @Override
    public boolean restoresEnabled() {
        return false;
    }

    private boolean is(String name) {
        return name.equals(mode.get());
    }

    private boolean vertical() {
        return is("Down") || is("Up");
    }

    /** Whether blocks should be unable to shove you out of themselves. */
    public boolean blocksPushOut() {
        return isEnabled() && !vertical();
    }

    /** While you are inside a block, nothing reaches above your feet. */
    public void filter(Entity entity, List<AxisAlignedBB> boxes) {
        if (!isEnabled() || entity != mc.thePlayer || vertical() || is("FullBlock") || is("Mineplex")
                || !(is("Blink") ? holding : insideBlock())) {
            return;
        }
        double feet = entity.getEntityBoundingBox().minY;
        for (int i = boxes.size() - 1; i >= 0; i--) {
            AxisAlignedBB box = boxes.get(i);
            if (box.minY >= feet) {
                boxes.remove(i);
            } else if (box.maxY > feet) {
                boxes.set(i, new AxisAlignedBB(box.minX, box.minY, box.minZ, box.maxX, feet, box.maxZ));
            }
        }
    }

    private boolean insideBlock() {
        AxisAlignedBB box = mc.thePlayer.getEntityBoundingBox();
        return touches(box, MathHelper.floor_double(box.minY));
    }

    /** Whether any part of you, not just your feet, is in a block. */
    private boolean stuck() {
        AxisAlignedBB box = mc.thePlayer.getEntityBoundingBox().contract(0.001, 0.001, 0.001);
        for (int y = MathHelper.floor_double(box.minY); y <= MathHelper.floor_double(box.maxY); y++) {
            if (touches(box, y)) {
                return true;
            }
        }
        return false;
    }

    private boolean touches(AxisAlignedBB player, int y) {
        for (int x = MathHelper.floor_double(player.minX); x <= MathHelper.floor_double(player.maxX); x++) {
            for (int z = MathHelper.floor_double(player.minZ); z <= MathHelper.floor_double(player.maxZ); z++) {
                BlockPos pos = new BlockPos(x, y, z);
                IBlockState state = mc.theWorld.getBlockState(pos);
                Block block = state.getBlock();
                if (block == Blocks.air) {
                    continue;
                }
                AxisAlignedBB box = block.getCollisionBoundingBox(mc.theWorld, pos, state);
                if (box != null && player.intersectsWith(box)) {
                    return true;
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null || mc.isGamePaused()) {
            return;
        }
        if (vertical()) {
            through(is("Down") ? -1 : 1);
            setEnabled(false);
            return;
        }
        if (is("Blink")) {
            blink();
            return;
        }
        release();
        if (is("FullBlock")) {
            return;
        }
        boolean inside = insideBlock();
        if (inside && !is("Mineplex")) {
            mc.thePlayer.motionY = 0.0;
            mc.thePlayer.onGround = false;
        }
        boolean ready = ticks >= 2 && mc.thePlayer.isCollidedHorizontally
                && (!inside || mc.thePlayer.isSneaking());
        if (ready) {
            if ((is("Vanilla") || is("Spartan")) && mc.thePlayer.onGround) {
                flagClip(is("Vanilla") ? 0.2 : -0.2);
                ticks = 0;
            } else if (is("Skip") && mc.thePlayer.onGround) {
                skip();
                ticks = 0;
            } else if (is("Clip")) {
                clip();
                ticks = 0;
            } else if (is("AAC3.5.0")) {
                move(1.0, yaw());
                ticks = 0;
            }
        }
        ticks++;
    }

    private void blink() {
        if (!holding) {
            if (mc.thePlayer.isCollidedHorizontally && mc.thePlayer.onGround
                    && MoveUtil.isMoving(mc.thePlayer)) {
                holding = true;
                entered = false;
                heldTicks = 0;
            }
            return;
        }
        heldTicks++;
        boolean now = stuck();
        entered |= now;
        if (!now && (entered || heldTicks > 10) || heldTicks > MAX_HELD) {
            release();
        }
    }

    /** Called for every outgoing packet. Returns true if Blink is holding it back. */
    public boolean hold(Packet packet) {
        if (!holding || releasing
                || !(packet instanceof C03PacketPlayer || packet instanceof C0BPacketEntityAction)) {
            return false;
        }
        held.add(packet);
        return true;
    }

    /** The server moved you: what is held is out of date. */
    public void onServerTeleport() {
        held.clear();
        holding = false;
    }

    private void release() {
        if (!holding) {
            return;
        }
        holding = false;
        releasing = true;
        if (mc.getNetHandler() != null) {
            Packet end = null;
            for (Packet packet : held) {
                if (packet instanceof C03PacketPlayer && ((C03PacketPlayer) packet).isMoving()) {
                    end = packet;
                }
            }
            for (Packet packet : held) {
                if ("All".equals(send.get()) || packet == end || !(packet instanceof C03PacketPlayer)) {
                    mc.getNetHandler().addToSendQueue(packet);
                }
            }
        }
        releasing = false;
        held.clear();
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            onServerTeleport();
            setEnabled(false);
        }
    }

    @Override
    protected void onDisable() {
        release();
    }

    private void flagClip(double lift) {
        double x = mc.thePlayer.posX;
        double y = mc.thePlayer.posY;
        double z = mc.thePlayer.posZ;
        send(x, y, z);
        send(0.5, 0.0, 0.5);
        send(x, y, z);
        send(x, y + lift, z);
        send(0.5, 0.0, 0.5);
        send(x + 0.5, y, z + 0.5);
        move(0.04, yaw());
    }

    private void skip() {
        double x = mc.thePlayer.posX;
        double y = mc.thePlayer.posY;
        double z = mc.thePlayer.posZ;
        double dx = -Math.sin(direction()) * 0.3;
        double dz = Math.cos(direction()) * 0.3;
        for (int i = 0; i <= 2; i++) {
            send(x, y + 0.06, z);
            send(x + dx * i, y, z + dz * i);
        }
        mc.thePlayer.setPosition(x + dx, y, z + dz);
    }

    private void clip() {
        double x = mc.thePlayer.posX;
        double y = mc.thePlayer.posY;
        double z = mc.thePlayer.posZ;
        for (int i = 1; i <= 10; i++) {
            double tx = x - Math.sin(yaw()) * i;
            double tz = z + Math.cos(yaw()) * i;
            if (mc.theWorld.isAirBlock(new BlockPos(tx, y, tz))
                    && mc.theWorld.isAirBlock(new BlockPos(tx, y + 1, tz))) {
                mc.thePlayer.setPosition(tx, y, tz);
                return;
            }
        }
    }

    /** AAC3.5.0 nudges every position it reports by a hair. */
    public double nudge(boolean xAxis) {
        if (!isEnabled() || !is("AAC3.5.0")) {
            return 0.0;
        }
        return xAxis ? -Math.sin(direction()) * 1.0E-8 : Math.cos(direction()) * 1.0E-8;
    }

    /** Called before the player moves; returns the sideways movement to use. */
    public double[] onMove(double x, double z) {
        if (!isEnabled()) {
            return new double[]{x, z};
        }
        if (is("Mineplex")) {
            if (mc.thePlayer.isCollidedHorizontally) {
                mineplexClip = true;
            }
            if (!mineplexClip) {
                return new double[]{x, z};
            }
            mineplexTicks++;
            if (mineplexTicks >= 3) {
                mineplexTicks = 0;
                mineplexClip = false;
            } else if (mineplexTicks >= 1) {
                move(mineplexTicks >= 2 ? 1.6 : 0.06, direction());
            }
            return new double[]{0.0, 0.0};
        }
        if (is("FullBlock")) {
            if (mc.thePlayer.isCollidedHorizontally) {
                clipState++;
            }
            if (clipState == 1) {
                boolean carryOn = false;
                double angle = direction();
                for (double far = 0.025; far <= 2.0; far += 0.025) {
                    if (!MoveUtil.isMoving(mc.thePlayer)
                            || !free(-Math.sin(angle) * far, 0.0, Math.cos(angle) * far)) {
                        continue;
                    }
                    move(0.06, angle);
                    if (far > 0.06) {
                        clipValue = far;
                        clipYaw = angle;
                        carryOn = true;
                    }
                    x = 0.0;
                    z = 0.0;
                    break;
                }
                clipState = carryOn ? 2 : 0;
            } else if (clipState >= 2) {
                move(MoveUtil.isMoving(mc.thePlayer) ? clipValue : -0.06, clipYaw);
                clipState = 0;
            }
        }
        return new double[]{x, z};
    }

    private double yaw() {
        return Math.toRadians(mc.thePlayer.rotationYaw);
    }

    /** The way you are trying to walk, in radians. */
    private double direction() {
        return yaw() + Math.atan2(-mc.thePlayer.movementInput.moveStrafe, mc.thePlayer.movementInput.moveForward);
    }

    private void move(double distance, double angle) {
        mc.thePlayer.setPosition(mc.thePlayer.posX - Math.sin(angle) * distance, mc.thePlayer.posY,
                mc.thePlayer.posZ + Math.cos(angle) * distance);
    }

    private void through(int way) {
        boolean passed = false;
        for (int blocks = 1; blocks <= 12; blocks++) {
            double dy = way * blocks;
            if (!free(0.0, dy, 0.0)) {
                passed = true;
            } else if (passed && (way < 0 || !free(0.0, dy - 0.1, 0.0)) && mc.thePlayer.posY + dy > 0) {
                mc.thePlayer.setPosition(mc.thePlayer.posX, Math.floor(mc.thePlayer.posY + dy + 0.001),
                        mc.thePlayer.posZ);
                mc.thePlayer.motionY = 0.0;
                return;
            }
        }
        mc.thePlayer.addChatMessage(new ChatComponentText("[Claude] Phase: no free space that way."));
    }

    private boolean free(double dx, double dy, double dz) {
        return mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer,
                mc.thePlayer.getEntityBoundingBox().offset(dx, dy, dz).contract(0.001, 0.001, 0.001)).isEmpty();
    }

    private void send(double x, double y, double z) {
        mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(x, y, z, true));
    }

    /** Standing inside a block would otherwise cover the screen with it. */
    @SubscribeEvent
    public void onOverlay(RenderBlockOverlayEvent event) {
        if (event.overlayType == RenderBlockOverlayEvent.OverlayType.BLOCK) {
            event.setCanceled(true);
        }
    }

    @Override
    protected void onEnable() {
        ticks = 0;
        mineplexClip = false;
        mineplexTicks = 0;
        clipState = 0;
    }
}
