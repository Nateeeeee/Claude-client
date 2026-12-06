package com.rewoundclient.module.movement;

import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import java.util.List;
import net.minecraft.block.BlockLiquid;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Walks on water and lava. Sneak to go under. */
public class Jesus extends Module {

    private boolean standing;
    private boolean dip;

    public Jesus() {
        super("Jesus", Category.MOVEMENT);
    }

    /** Makes the surface of any liquid below your feet solid. */
    public void surface(Entity entity, AxisAlignedBB area, List<AxisAlignedBB> boxes) {
        if (!isEnabled() || entity != mc.thePlayer || mc.thePlayer.isSneaking() || mc.thePlayer.isInWater()
                || mc.thePlayer.isInLava() || mc.thePlayer.fallDistance > 3.0F) {
            return;
        }
        double feet = entity.getEntityBoundingBox().minY;
        int y = MathHelper.floor_double(feet - 0.01);
        for (int x = MathHelper.floor_double(area.minX); x <= MathHelper.floor_double(area.maxX); x++) {
            for (int z = MathHelper.floor_double(area.minZ); z <= MathHelper.floor_double(area.maxZ); z++) {
                if (liquid(x, y, z) && y + 1 <= feet + 0.01) {
                    boxes.add(new AxisAlignedBB(x, y, z, x + 1, y + 1, z + 1));
                }
            }
        }
    }

    private boolean liquid(int x, int y, int z) {
        return mc.theWorld.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof BlockLiquid;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null) {
            return;
        }
        standing = mc.thePlayer.onGround && liquid(MathHelper.floor_double(mc.thePlayer.posX),
                MathHelper.floor_double(mc.thePlayer.posY - 0.01), MathHelper.floor_double(mc.thePlayer.posZ));
        if ((mc.thePlayer.isInWater() || mc.thePlayer.isInLava()) && !mc.thePlayer.isSneaking()) {
            mc.thePlayer.motionY = 0.11;
        }
    }

    /** Reports a slight bob on every other tick, which old NoCheatPlus accepts as swimming. */
    @SubscribeEvent
    public void onPreMotion(MotionEvent.Pre event) {
        if (standing) {
            dip = !dip;
            event.onGround = false;
            if (dip) {
                event.y -= 0.015;
            }
        }
    }
}
