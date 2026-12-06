package com.rewoundclient.module.player;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.combat.AntiFireball;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Rotations;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Breaks beds within reach. It sends the digging packets itself, takes the full break
 * time, looks at the bed and swings, which are the things NoCheatPlus checks.
 * It does not know which bed is yours.
 */
public class BedNuker extends Module {

    private final NumberSetting range = add(new NumberSetting("Range", 4.5, 3.0, 5.0, 0.1));
    private final BooleanSetting throughWalls = add(new BooleanSetting("Thru walls", true));

    private BlockPos target;
    private float progress;
    private boolean started;

    public BedNuker() {
        super("BedNuker", Category.PLAYER);
    }

    public boolean isBreaking() {
        return isEnabled() && target != null;
    }

    /** Runs late so its rotation wins over other modules. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onPreMotion(MotionEvent.Pre event) {
        if (mc.currentScreen != null) {
            abort();
            return;
        }
        if (target != null && !isTarget(target)) {
            abort();
        }
        if (target == null) {
            target = find();
        }
        if (target == null) {
            return;
        }
        float[] rotation = Rotations.toPoint(mc.thePlayer, centre(target));
        event.yaw = rotation[0];
        event.pitch = rotation[1];
    }

    @SubscribeEvent
    public void onPostMotion(MotionEvent.Post event) {
        // This tick's rotation went to a fireball; carry on with the bed next tick.
        if (target == null || RewoundClient.INSTANCE.getModules().get(AntiFireball.class).isEngaging()) {
            return;
        }
        Block block = mc.theWorld.getBlockState(target).getBlock();
        mc.thePlayer.swingItem();
        if (!started) {
            send(C07PacketPlayerDigging.Action.START_DESTROY_BLOCK);
            started = true;
            progress = 0;
        }
        progress += block.getPlayerRelativeBlockHardness(mc.thePlayer, mc.theWorld, target);
        mc.theWorld.sendBlockBreakProgress(mc.thePlayer.getEntityId(), target, (int) (progress * 10) - 1);
        if (progress >= 1.0F) {
            send(C07PacketPlayerDigging.Action.STOP_DESTROY_BLOCK);
            mc.theWorld.setBlockToAir(target);
            target = null;
            started = false;
        }
    }

    private BlockPos find() {
        BlockPos origin = new BlockPos(mc.thePlayer);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = -5; x <= 5; x++) {
            for (int y = -4; y <= 5; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockPos pos = origin.add(x, y, z);
                    if (!isTarget(pos)) {
                        continue;
                    }
                    double distance = mc.thePlayer.getPositionEyes(1.0F).distanceTo(centre(pos));
                    if (distance < bestDistance) {
                        best = pos;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    private boolean isTarget(BlockPos pos) {
        if (!(mc.theWorld.getBlockState(pos).getBlock() instanceof BlockBed)) {
            return false;
        }
        Vec3 eyes = mc.thePlayer.getPositionEyes(1.0F);
        if (eyes.distanceTo(centre(pos)) > range.get()) {
            return false;
        }
        if (throughWalls.get()) {
            return true;
        }
        MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(eyes, centre(pos));
        return hit == null || pos.equals(hit.getBlockPos());
    }

    private static Vec3 centre(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5);
    }

    private void send(C07PacketPlayerDigging.Action action) {
        mc.getNetHandler().addToSendQueue(new C07PacketPlayerDigging(action, target, EnumFacing.UP));
    }

    private void abort() {
        if (target != null && started && mc.thePlayer != null && mc.theWorld != null) {
            send(C07PacketPlayerDigging.Action.ABORT_DESTROY_BLOCK);
            mc.theWorld.sendBlockBreakProgress(mc.thePlayer.getEntityId(), target, -1);
        }
        target = null;
        started = false;
    }

    @Override
    protected void onDisable() {
        abort();
    }
}
