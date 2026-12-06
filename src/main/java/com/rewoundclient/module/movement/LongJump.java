package com.rewoundclient.module.movement;

import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.MoveUtil;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Fireball long jump: looks down behind you, throws a fire charge from the hotbar, and
 * when the blast hits, carries you forward until you land.
 */
public class LongJump extends Module {

    private static final int TIMEOUT = 40;

    private final NumberSetting boost = add(new NumberSetting("Boost", 1.4, 0.5, 3.0, 0.1));
    private final NumberSetting height = add(new NumberSetting("Height", 0.8, 0.4, 1.5, 0.1));
    private final NumberSetting glide = add(new NumberSetting("Glide ticks", 20, 0, 60, 5));
    private final NumberSetting aim = add(new NumberSetting("Aim pitch", 80, 60, 90, 2));

    private enum State {
        AIM, WAIT, FLY
    }

    private State state = State.AIM;
    private int ticks;
    private double speed;
    private int previousSlot = -1;

    public LongJump() {
        super("LongJump", Category.MOVEMENT);
    }

    @Override
    public boolean restoresEnabled() {
        return false;
    }

    /** True from the throw until landing, so knockback must arrive untouched. */
    public boolean wantsKnockback() {
        return isEnabled();
    }

    /** True while aiming and throwing, before the blast arrives. */
    public boolean isThrowing() {
        return isEnabled() && state != State.FLY;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onPreMotion(MotionEvent.Pre event) {
        if (state == State.AIM || (state == State.WAIT && ticks < 3)) {
            event.yaw = mc.thePlayer.rotationYaw + 180.0F;
            event.pitch = (float) aim.get();
        }
    }

    @SubscribeEvent
    public void onPostMotion(MotionEvent.Post event) {
        // One tick after aiming, so the server already has the downward rotation.
        if (state != State.AIM || ++ticks < 2) {
            return;
        }
        int slot = findFireCharge();
        if (slot < 0) {
            say("LongJump: no fire charge in your hotbar.");
            setEnabled(false);
            return;
        }
        previousSlot = mc.thePlayer.inventory.currentItem;
        mc.thePlayer.inventory.currentItem = slot;
        mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem());
        state = State.WAIT;
        ticks = 0;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null) {
            return;
        }
        if (state == State.WAIT) {
            ticks++;
            if (ticks == 2) {
                restoreSlot();
            }
            if (mc.thePlayer.hurtTime > 0) {
                state = State.FLY;
                ticks = 0;
                speed = boost.get();
                mc.thePlayer.motionY = height.get();
                MoveUtil.strafe(mc.thePlayer, speed);
            } else if (ticks > TIMEOUT) {
                say("LongJump: the fireball didn't hit you.");
                setEnabled(false);
            }
        } else if (state == State.FLY) {
            ticks++;
            if (ticks > 5 && mc.thePlayer.onGround) {
                setEnabled(false);
                return;
            }
            // While gliding, fall slowly once past the top of the arc.
            if (ticks <= glide.get() + 10 && mc.thePlayer.motionY < -0.1) {
                mc.thePlayer.motionY = -0.1;
            }
            speed = Math.max(0.28, speed * 0.975);
            MoveUtil.strafe(mc.thePlayer, speed);
        }
    }

    private int findFireCharge() {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (stack != null && stack.getItem() == Items.fire_charge) {
                return slot;
            }
        }
        return -1;
    }

    private void restoreSlot() {
        if (previousSlot >= 0 && mc.thePlayer != null) {
            mc.thePlayer.inventory.currentItem = previousSlot;
        }
        previousSlot = -1;
    }

    private void say(String text) {
        mc.thePlayer.addChatMessage(new ChatComponentText("[Claude] " + text));
    }

    @Override
    protected void onEnable() {
        state = State.AIM;
        ticks = 0;
        previousSlot = -1;
    }

    @Override
    protected void onDisable() {
        restoreSlot();
    }
}
