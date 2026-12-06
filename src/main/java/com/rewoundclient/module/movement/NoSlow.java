package com.rewoundclient.module.movement;

import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.ModeSetting;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Keeps full speed while blocking, eating or drawing a bow. NCP mode also drops the sword
 * block around each movement packet, so the server doesn't see you moving while blocking.
 */
public class NoSlow extends Module {

    private final ModeSetting mode = add(new ModeSetting("Mode", "NCP", "Vanilla"));

    private boolean released;

    public NoSlow() {
        super("NoSlow", Category.MOVEMENT);
    }

    @SubscribeEvent
    public void onPreMotion(MotionEvent.Pre event) {
        released = false;
        if ("NCP".equals(mode.get()) && blockingWithSword()) {
            mc.getNetHandler().addToSendQueue(new C07PacketPlayerDigging(
                    C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
            released = true;
        }
    }

    /** Runs last, so the block goes back up after KillAura has attacked. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPostMotion(MotionEvent.Post event) {
        if (released && blockingWithSword()) {
            mc.getNetHandler().addToSendQueue(new C08PacketPlayerBlockPlacement(mc.thePlayer.getHeldItem()));
        }
        released = false;
    }

    private boolean blockingWithSword() {
        return mc.thePlayer != null && mc.thePlayer.isUsingItem() && mc.thePlayer.getHeldItem() != null
                && mc.thePlayer.getHeldItem().getItem() instanceof ItemSword;
    }
}
