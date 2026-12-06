package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.util.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Shows where an arrow, pearl, snowball, egg or fireball would go. */
public class Trajectories extends Module {

    public Trajectories() {
        super("Trajectories", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held == null) {
            return;
        }
        Item item = held.getItem();
        double speed = 1.5;
        double gravity = 0.03;
        double drag = 0.99;
        if (item == Items.bow) {
            float charge = mc.thePlayer.isUsingItem() ? mc.thePlayer.getItemInUseDuration() / 20.0F : 1.0F;
            charge = Math.min(1.0F, (charge * charge + charge * 2.0F) / 3.0F);
            if (charge < 0.1F) {
                return;
            }
            speed = charge * 3.0;
            gravity = 0.05;
        } else if (item == Items.fire_charge) {
            gravity = 0.0;
            drag = 1.0;
        } else if (item != Items.ender_pearl && item != Items.snowball && item != Items.egg) {
            return;
        }
        float pt = event.partialTicks;
        float yaw = mc.thePlayer.prevRotationYaw + (mc.thePlayer.rotationYaw - mc.thePlayer.prevRotationYaw) * pt;
        float pitch = mc.thePlayer.prevRotationPitch + (mc.thePlayer.rotationPitch - mc.thePlayer.prevRotationPitch) * pt;
        float rad = (float) Math.PI / 180.0F;
        Vec3 start = Draw.at(mc.thePlayer, pt).addVector(-MathHelper.cos(yaw * rad) * 0.16,
                mc.thePlayer.getEyeHeight() - 0.1, -MathHelper.sin(yaw * rad) * 0.16);
        double mx = -MathHelper.sin(yaw * rad) * MathHelper.cos(pitch * rad) * speed;
        double my = -MathHelper.sin(pitch * rad) * speed;
        double mz = MathHelper.cos(yaw * rad) * MathHelper.cos(pitch * rad) * speed;

        List<Vec3> path = new ArrayList<Vec3>();
        path.add(start);
        Vec3 pos = start;
        boolean entityHit = false;
        boolean landed = false;
        for (int i = 0; i < 100 && !landed; i++) {
            Vec3 next = pos.addVector(mx, my, mz);
            MovingObjectPosition block = mc.theWorld.rayTraceBlocks(pos, next);
            if (block != null) {
                next = block.hitVec;
                landed = true;
            }
            for (Entity entity : mc.theWorld.loadedEntityList) {
                if (entity == mc.thePlayer || !(entity instanceof EntityLivingBase)) {
                    continue;
                }
                AxisAlignedBB bounds = entity.getEntityBoundingBox().expand(0.3, 0.3, 0.3);
                MovingObjectPosition hit = bounds.calculateIntercept(pos, next);
                if (hit != null) {
                    next = hit.hitVec;
                    landed = true;
                    entityHit = true;
                }
            }
            path.add(next);
            pos = next;
            mx *= drag;
            my = my * drag - gravity;
            mz *= drag;
        }

        int rgb = entityHit ? 0xFF3030 : Theme.color(0);
        Draw.begin(2.0F);
        Esp.paint(rgb, 0.9F);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (Vec3 point : path) {
            Draw.vertex(point.xCoord, point.yCoord, point.zCoord);
        }
        GL11.glEnd();
        if (landed) {
            double x = pos.xCoord - mc.getRenderManager().viewerPosX;
            double y = pos.yCoord - mc.getRenderManager().viewerPosY;
            double z = pos.zCoord - mc.getRenderManager().viewerPosZ;
            Esp.paint(rgb, 0.35F);
            Esp.faces(x - 0.2, y - 0.2, z - 0.2, x + 0.2, y + 0.2, z + 0.2);
        }
        Draw.end();
    }
}
