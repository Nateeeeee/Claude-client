package com.rewoundclient.module.combat;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.movement.LongJump;
import com.rewoundclient.module.player.BedNuker;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Rotations;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashSet;
import java.util.Set;

/** Hits fireballs that come near, knocking them back the way you were made to look: at them. */
public class AntiFireball extends Module {

    private final NumberSetting range = add(new NumberSetting("Range", 5.0, 3.0, 6.0, 0.1));
    private final BooleanSetting incoming = add(new BooleanSetting("Only incoming", true));

    private final BooleanSetting withScaffold = add(new BooleanSetting("With Scaffold", true));
    private final BooleanSetting withNuker = add(new BooleanSetting("With BedNuker", true));
    private final BooleanSetting withJump = add(new BooleanSetting("With LongJump", true));

    /** Fireballs you threw yourself, which are left alone. */
    private final Set<Integer> own = new HashSet<Integer>();
    private int threw;
    private EntityFireball ball;
    private int cooldown;
    private float yaw;
    private float pitch;

    public AntiFireball() {
        super("AntiFireball", Category.COMBAT);
    }

    /** KillAura waits while this is true, as the two can't both have the rotation. */
    public boolean isEngaging() {
        return isEnabled() && ball != null;
    }

    /** Chosen at the start of the tick, before anything decides where to look. */
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        if (mc.thePlayer != null) {
            ItemStack held = mc.thePlayer.getHeldItem();
            if (held != null && held.getItem() == Items.fire_charge && (mc.gameSettings.keyBindUseItem.isKeyDown()
                    || RewoundClient.INSTANCE.getModules().get(LongJump.class).isThrowing())) {
                threw = 20;
            } else if (threw > 0) {
                threw--;
            }
        }
        ball = cooldown == 0 && canAct() ? find() : null;
    }

    private boolean canAct() {
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null || mc.thePlayer.isSpectator()) {
            return false;
        }
        ModuleManager modules = RewoundClient.INSTANCE.getModules();
        // While those are on, each is paused for the ticks a fireball is being hit.
        return (withJump.get() || !modules.get(LongJump.class).isEnabled())
                && (withScaffold.get() || !modules.get(Scaffold.class).isEnabled())
                && (withNuker.get() || !modules.get(BedNuker.class).isBreaking());
    }

    /** A fireball appearing right by you just as you throw one is yours. */
    @SubscribeEvent
    public void onSpawn(EntityJoinWorldEvent event) {
        if (event.world.isRemote && event.entity instanceof EntityFireball && mc.thePlayer != null
                && threw > 0 && event.entity.getDistanceToEntity(mc.thePlayer) < 4.0F) {
            own.add(event.entity.getEntityId());
        }
    }

    private EntityFireball find() {
        EntityFireball best = null;
        double nearest = range.get();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityFireball) || entity.isDead || entity.ticksExisted < 1
                    || own.contains(entity.getEntityId())) {
                continue;
            }
            double distance = distance(entity.posX, entity.posY, entity.posZ);
            // Only clearly leaving counts as not incoming: some barely move between server updates.
            if (distance > nearest || incoming.get()
                    && distance > distance(entity.prevPosX, entity.prevPosY, entity.prevPosZ) + 0.05) {
                continue;
            }
            best = (EntityFireball) entity;
            nearest = distance;
        }
        return best;
    }

    /** From your eyes to the middle of something fireball sized at this position. */
    private double distance(double x, double y, double z) {
        double dx = x - mc.thePlayer.posX;
        double dy = y + 0.5 - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight());
        double dz = z - mc.thePlayer.posZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Last of all, so this rotation wins over the others. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPreMotion(MotionEvent.Pre event) {
        if (ball == null) {
            return;
        }
        double dx = ball.posX - mc.thePlayer.posX;
        double dy = ball.posY + ball.height / 2.0 - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight());
        double dz = ball.posZ - mc.thePlayer.posZ;
        float wantedYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float wantedPitch = (float) -Math.toDegrees(Math.atan2(dy, MathHelper.sqrt_double(dx * dx + dz * dz)));
        // There is no time to turn gradually.
        float[] next = Rotations.step(event.yaw, event.pitch, wantedYaw, wantedPitch,
                180.0F, mc.gameSettings.mouseSensitivity);
        yaw = next[0];
        pitch = next[1];
        event.yaw = yaw;
        event.pitch = pitch;
    }

    /** After the movement packet, so the server knows which way to send it. */
    @SubscribeEvent
    public void onPostMotion(MotionEvent.Post event) {
        if (ball == null) {
            return;
        }
        mc.thePlayer.swingItem();
        mc.playerController.attackEntity(mc.thePlayer, ball);
        cooldown = 2;
    }

    @Override
    protected void onDisable() {
        ball = null;
        cooldown = 0;
        threw = 0;
        own.clear();
    }
}
