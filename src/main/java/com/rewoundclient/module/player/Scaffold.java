package com.rewoundclient.module.player;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.combat.AntiFireball;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.MoveUtil;
import com.rewoundclient.util.Rotations;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Places blocks under you from the hotbar. Rotations are silent and movement is not
 * corrected to match them, so you always walk where the camera points.
 *
 * Keep-Y: sprint jumps; faces forward on the ground, turns back in the air to place.
 * Vanilla: sprint jumps while always facing backwards to the server (omnisprint).
 * Fast: Keep-Y with the jumps pushed to "Fast speed", turning instantly and looking further ahead.
 * Only Snap turns instantly; the other modes turn at the rotate speed.
 * Snap: normal sprinting, snapping round to place only at the very edge.
 * Float: never jumps. Strafes along the ground with edge protection while changing the
 * height it reports by a tiny amount (A: constantly, B: on alternate ticks).
 *
 * Holding jump builds upwards with the chosen tower mode.
 */
public class Scaffold extends Module {

    private static final EnumFacing[] SIDES = {
            EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST};
    private static final double REACH = 4.5;

    private final ModeSetting mode = add(new ModeSetting("Mode", "Keep-Y", "Fast", "Vanilla", "Snap", "Float"));
    private final NumberSetting fastSpeed = add(new NumberSetting("Fast speed", 0.34, 0.28, 0.60, 0.01));
    /** Your screen keeps showing what you had in hand; the server still sees the block. */
    private final BooleanSetting silent = add(new BooleanSetting("Silent", true));
    private final ModeSetting towerMode = add(new ModeSetting("Tower", "Lowhop", "Vanilla", "Extra", "None"));
    private final NumberSetting towerSpeed = add(new NumberSetting("Tower speed", 0.36, 0.20, 0.60, 0.02));
    private final NumberSetting rotateSpeed = add(new NumberSetting("Rotate speed", 90, 30, 180, 10));
    private final ModeSetting floatType = add(new ModeSetting("Float type", "B", "A"));
    private final NumberSetting floatMotion = add(new NumberSetting("Float motion", 0.26, 0.10, 0.60, 0.01));

    private final Tower tower = new Tower();

    private Placement pending;
    private float yaw;
    private float pitch;
    private boolean rotating;
    private int originalSlot = -1;
    /** The slot really held while the screen is being shown another one, or -1. */
    private int shownFrom = -1;
    /** The block layer being built on while jumping or floating. */
    private int level;
    private int airTicks;
    /** Whether this tick is a Float ground tick. */
    private boolean floating;
    /** Float B: whether this tick reports a raised position. */
    private boolean lifted;

    /** A block face to click, which creates a block on the other side of it. */
    private static final class Placement {
        private final BlockPos support;
        private final EnumFacing face;

        private Placement(BlockPos support, EnumFacing face) {
            this.support = support;
            this.face = face;
        }

        private Vec3 point() {
            return new Vec3(
                    support.getX() + 0.5 + face.getFrontOffsetX() * 0.5,
                    support.getY() + 0.5 + face.getFrontOffsetY() * 0.5,
                    support.getZ() + 0.5 + face.getFrontOffsetZ() * 0.5);
        }
    }

    public Scaffold() {
        super("Scaffold", Category.PLAYER);
        floatType.showWhen(() -> "Float".equals(mode.get()));
        floatMotion.showWhen(() -> "Float".equals(mode.get()));
        fastSpeed.showWhen(() -> "Fast".equals(mode.get()));
    }

    /** Whether this tick's rotation is needed to place a block. */
    public boolean isPlacing() {
        return isEnabled() && pending != null;
    }

    public boolean wantsOmniSprint() {
        return isEnabled() && ("Vanilla".equals(mode.get()) || "Float".equals(mode.get())) && !towering();
    }

    public boolean wantsSafeWalk() {
        return isEnabled() && "Float".equals(mode.get()) && mc.thePlayer.onGround && !towering();
    }

    private boolean towering() {
        return !"None".equals(towerMode.get()) && mc.currentScreen == null
                && mc.gameSettings.keyBindJump.isKeyDown() && isUsable(mc.thePlayer.getHeldItem());
    }

    private boolean jumpingMode() {
        return "Keep-Y".equals(mode.get()) || "Fast".equals(mode.get()) || "Vanilla".equals(mode.get());
    }

    /** Movement changes, made just before the player moves. */
    public void beforeMove() {
        if (!isEnabled() || mc.currentScreen != null) {
            return;
        }
        if (towering()) {
            floating = false;
            if (!mc.thePlayer.isCollidedHorizontally) {
                tower.move(towerMode.get(), mc.thePlayer, towerSpeed.get());
            }
            return;
        }
        tower.reset();
        if (jumpingMode()) {
            boolean moving = MoveUtil.isMoving(mc.thePlayer) && !mc.thePlayer.isSneaking();
            boolean jumped = mc.thePlayer.onGround && moving;
            if (jumped) {
                mc.thePlayer.jump();
            }
            if (moving && "Fast".equals(mode.get())) {
                double speed = fastSpeed.get();
                // A push off the ground, then never slower than the chosen speed in the air.
                MoveUtil.strafe(mc.thePlayer, jumped ? speed + 0.12
                        : Math.max(speed, Math.hypot(mc.thePlayer.motionX, mc.thePlayer.motionZ)));
            }
        } else if ("Float".equals(mode.get())) {
            floatMove();
        }
    }

    private void floatMove() {
        floating = mc.thePlayer.onGround && MoveUtil.isMoving(mc.thePlayer) && !mc.thePlayer.isSneaking();
        if (!floating) {
            lifted = false;
            return;
        }
        double speed = floatMotion.get();
        MoveUtil.strafe(mc.thePlayer, speed);
        if ("A".equals(floatType.get())) {
            lifted = false;
            return;
        }
        double heading = Math.toDegrees(Math.atan2(mc.thePlayer.motionZ, mc.thePlayer.motionX));
        double fromAxis = Math.abs(heading % 90.0);
        boolean diagonal = fromAxis > 20.0 && fromAxis < 70.0;
        boolean airBelow = isReplaceable(new BlockPos(mc.thePlayer.posX, mc.thePlayer.posY - 1.0, mc.thePlayer.posZ));
        // Never two raised ticks in a row, and none while crossing a gap in a straight line.
        lifted = !lifted && (diagonal || !airBelow);
        if (lifted) {
            MoveUtil.strafe(mc.thePlayer, speed * 0.62);
        }
    }

    @SubscribeEvent
    public void onPreMotion(MotionEvent.Pre event) {
        pending = null;
        if (mc.currentScreen != null) {
            return;
        }
        boolean up = towering();
        airTicks = mc.thePlayer.onGround ? 0 : airTicks + 1;
        if (mc.thePlayer.onGround || up) {
            level = MathHelper.floor_double(mc.thePlayer.posY + 0.01) - 1;
        }
        if (floating && !up && "Float".equals(mode.get()) && mc.thePlayer.onGround && event.y % 1.0 == 0.0) {
            if ("A".equals(floatType.get())) {
                event.y += 1.0E-13;
            } else if (lifted) {
                event.y += 0.001;
                event.onGround = false;
            }
        }

        // Keep-Y looks forward on the ground and just before landing.
        boolean fast = !up && "Fast".equals(mode.get());
        boolean keepY = !up && ("Keep-Y".equals(mode.get()) || "Fast".equals(mode.get()));
        boolean facingForward = keepY && (airTicks < 2 || mc.thePlayer.motionY < -0.45);
        boolean snap = !up && "Snap".equals(mode.get());
        // These never look ahead: Vanilla and Float always, Keep-Y while it is turned round.
        boolean alwaysBack = !up && ("Vanilla".equals(mode.get()) || "Float".equals(mode.get()));
        boolean holdBack = keepY && !facingForward;

        BlockPos gap = facingForward ? null : findGap(up);
        if (gap != null && selectBlock()) {
            pending = find(gap, alwaysBack || holdBack);
        }

        if (snap && pending == null) {
            rotating = false;
            return;
        }
        if (!rotating) {
            if (snap || pending != null || alwaysBack || holdBack) {
                yaw = event.yaw;
                pitch = event.pitch;
                rotating = true;
            } else {
                return;
            }
        }
        float[] wanted;
        if (pending != null) {
            wanted = Rotations.toPoint(mc.thePlayer, pending.point());
        } else if (alwaysBack || holdBack) {
            wanted = new float[]{backwardsYaw(), 80.0F};
        } else if (up) {
            // Keep looking down and back, so the next placement is only a small turn away.
            wanted = new float[]{backwardsYaw(), 82.0F};
        } else {
            wanted = new float[]{event.yaw, event.pitch};
        }
        float speed = snap || fast ? 180.0F : (float) rotateSpeed.get();
        float[] next = Rotations.step(yaw, pitch, wanted[0], wanted[1], speed, mc.gameSettings.mouseSensitivity);
        yaw = next[0];
        pitch = next[1];
        float off = Math.abs(MathHelper.wrapAngleTo180_float(wanted[0] - yaw));
        // Don't place until the rotation has arrived.
        // Looking almost straight down, yaw hardly matters.
        if (pending != null && off > 15 && !(up && wanted[1] > 80)) {
            pending = null;
        }
        // Once Keep-Y has turned back to the front, hand the rotation over to the camera.
        if (pending == null && !alwaysBack && !holdBack && !up && off < 1) {
            rotating = false;
            return;
        }
        event.yaw = yaw;
        event.pitch = pitch;
    }

    /** Whether looking at this point would keep the player facing away from where they're going. */
    private boolean isBehind(Placement placement) {
        if (!MoveUtil.isMoving(mc.thePlayer)) {
            return true;
        }
        float wanted = Rotations.toPoint(mc.thePlayer, placement.point())[0];
        return Math.abs(MathHelper.wrapAngleTo180_float(wanted - backwardsYaw())) <= 120;
    }

    private float backwardsYaw() {
        if (!MoveUtil.isMoving(mc.thePlayer)) {
            return mc.thePlayer.rotationYaw + 180.0F;
        }
        return (float) Math.toDegrees(Math.atan2(-mc.thePlayer.motionZ, -mc.thePlayer.motionX)) - 90.0F;
    }

    /** The first empty spot under you now, or where you're about to be. */
    private BlockPos findGap(boolean up) {
        boolean heldLevel = !up && jumpingMode();
        int y = heldLevel ? level : MathHelper.floor_double(mc.thePlayer.posY + 0.001) - 1;
        int lookAhead = up ? 0 : "Fast".equals(mode.get()) ? 2 : 1;
        for (int i = 0; i <= lookAhead; i++) {
            BlockPos pos = new BlockPos(
                    mc.thePlayer.posX + mc.thePlayer.motionX * i, y, mc.thePlayer.posZ + mc.thePlayer.motionZ * i);
            if (isReplaceable(pos) && (up || !supported(mc.thePlayer.posX + mc.thePlayer.motionX * i, y,
                    mc.thePlayer.posZ + mc.thePlayer.motionZ * i))) {
                return pos;
            }
        }
        return null;
    }

    /** Places after the movement packet, so the server already has the new rotation. */
    @SubscribeEvent
    public void onPostMotion(MotionEvent.Post event) {
        // This tick's rotation went to a fireball, so a block can't be placed with it.
        if (pending == null || RewoundClient.INSTANCE.getModules().get(AntiFireball.class).isEngaging()) {
            return;
        }
        ItemStack stack = mc.thePlayer.getHeldItem();
        if (isUsable(stack) && mc.playerController.onPlayerRightClick(
                mc.thePlayer, mc.theWorld, stack, pending.support, pending.face, pending.point())) {
            mc.thePlayer.swingItem();
            if (stack.stackSize == 0) {
                mc.thePlayer.inventory.mainInventory[mc.thePlayer.inventory.currentItem] = null;
            }
        }
        pending = null;
    }

    /**
     * Whether the middle of the player's feet still rests on something. Without this, moving
     * diagonally fills every corner the centre merely clips.
     */
    private boolean supported(double x, int y, double z) {
        for (double dx = -0.15; dx <= 0.15; dx += 0.3) {
            for (double dz = -0.15; dz <= 0.15; dz += 0.3) {
                if (!isReplaceable(new BlockPos(x + dx, y, z + dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A face next to the gap, or failing that one that starts a bridge towards it. */
    private Placement find(BlockPos gap, boolean behindOnly) {
        if (adjacent(gap, false) != null) {
            // The gap can be filled directly. If that means looking too far round, wait.
            return adjacent(gap, behindOnly);
        }
        // Join up through one block beside the gap (never one underneath, which stacks extras).
        Placement best = null;
        double nearest = Double.MAX_VALUE;
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            BlockPos step = gap.offset(side);
            if (isReplaceable(step)) {
                Placement placement = adjacent(step, behindOnly);
                double distance = mc.thePlayer.getDistanceSqToCenter(step);
                if (placement != null && distance < nearest) {
                    best = placement;
                    nearest = distance;
                }
            }
        }
        return best;
    }

    private Placement adjacent(BlockPos gap, boolean behindOnly) {
        Vec3 eyes = mc.thePlayer.getPositionEyes(1.0F);
        for (EnumFacing side : SIDES) {
            BlockPos support = gap.offset(side);
            if (!isReplaceable(support)) {
                Placement placement = new Placement(support, side.getOpposite());
                if (eyes.distanceTo(placement.point()) <= REACH && (!behindOnly || isBehind(placement))) {
                    return placement;
                }
            }
        }
        return null;
    }

    private boolean isReplaceable(BlockPos pos) {
        return mc.theWorld.getBlockState(pos).getBlock().getMaterial().isReplaceable();
    }

    private boolean isUsable(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof ItemBlock)) {
            return false;
        }
        Block block = ((ItemBlock) stack.getItem()).getBlock();
        return block.isFullCube() && !(block instanceof BlockFalling);
    }

    /** Swaps the slot you started with back in, for drawing only. Pair with endShow(). */
    public void startShow() {
        // originalSlot is only set once Scaffold has had to change slots.
        if (!isEnabled() || !silent.get() || shownFrom >= 0 || originalSlot < 0 || mc.thePlayer == null) {
            return;
        }
        shownFrom = mc.thePlayer.inventory.currentItem;
        mc.thePlayer.inventory.currentItem = originalSlot;
    }

    public void endShow() {
        if (shownFrom >= 0 && mc.thePlayer != null) {
            mc.thePlayer.inventory.currentItem = shownFrom;
        }
        shownFrom = -1;
    }

    @SubscribeEvent
    public void onHotbarPre(RenderGameOverlayEvent.Pre event) {
        if (event.type == RenderGameOverlayEvent.ElementType.HOTBAR) {
            startShow();
        }
    }

    @SubscribeEvent
    public void onHotbarPost(RenderGameOverlayEvent.Post event) {
        if (event.type == RenderGameOverlayEvent.ElementType.HOTBAR) {
            endShow();
        }
    }

    @SubscribeEvent
    public void onModelPre(RenderPlayerEvent.Pre event) {
        if (event.entityPlayer == mc.thePlayer) {
            startShow();
        }
    }

    @SubscribeEvent
    public void onModelPost(RenderPlayerEvent.Post event) {
        if (event.entityPlayer == mc.thePlayer) {
            endShow();
        }
    }

    /** Makes sure a placeable block is in hand. */
    private boolean selectBlock() {
        if (isUsable(mc.thePlayer.getHeldItem())) {
            return true;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (isUsable(mc.thePlayer.inventory.getStackInSlot(slot))) {
                if (originalSlot < 0) {
                    originalSlot = mc.thePlayer.inventory.currentItem;
                }
                mc.thePlayer.inventory.currentItem = slot;
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onEnable() {
        pending = null;
        rotating = false;
        floating = false;
        lifted = false;
        originalSlot = -1;
        airTicks = 0;
        tower.reset();
        if (mc.thePlayer != null) {
            level = MathHelper.floor_double(mc.thePlayer.posY + 0.01) - 1;
            selectBlock();
        }
    }

    @Override
    protected void onDisable() {
        endShow();
        if (mc.thePlayer != null && originalSlot >= 0) {
            mc.thePlayer.inventory.currentItem = originalSlot;
        }
        originalSlot = -1;
        pending = null;
        rotating = false;
        floating = false;
    }
}
