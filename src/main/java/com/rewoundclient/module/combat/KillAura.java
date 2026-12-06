package com.rewoundclient.module.combat;

import com.rewoundclient.util.Teams;
import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.mixin.AccessorPlayerController;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.movement.LongJump;
import com.rewoundclient.module.player.BedNuker;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Rotations;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;

public class KillAura extends Module {

    private final ModuleManager modules;
    private final Random random = new Random();

    private final NumberSetting range = add(new NumberSetting("Range", 4.0, 3.0, 6.0, 0.1));
    private final NumberSetting minCps = add(new NumberSetting("Min CPS", 9, 1, 20, 1));
    private final NumberSetting maxCps = add(new NumberSetting("Max CPS", 13, 1, 20, 1));
    private final ModeSetting priority = add(new ModeSetting("Priority", "Distance", "Health", "Angle", "Hurt time"));
    private final ModeSetting targeting = add(new ModeSetting("Targeting", "Single", "Switch"));
    /** Switch mode moves on from targets whose hurt time is above this. */
    private final NumberSetting hurtTime = add(new NumberSetting("Hurt time", 5, 0, 10, 1));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn speed", 90, 10, 180, 10));
    private final NumberSetting fov = add(new NumberSetting("FOV", 360, 30, 360, 30));
    private final BooleanSetting autoBlock = add(new BooleanSetting("Autoblock", true));
    private final BooleanSetting showBlock = add(new BooleanSetting("Show block", true));
    private final BooleanSetting players = add(new BooleanSetting("Players", true));
    private final BooleanSetting others = add(new BooleanSetting("Mobs", false));
    private final BooleanSetting invisibles = add(new BooleanSetting("Invisibles", false));
    private final BooleanSetting teams = add(new BooleanSetting("Skip team", true));

    private final BooleanSetting whileScaffold = add(new BooleanSetting("While scaffolding", true));

    private final BooleanSetting scaffoldSword = add(new BooleanSetting("Scaffold sword", true));

    /** The slot to go back to after attacking with the sword, or -1. */
    private int swappedFrom = -1;
    private EntityLivingBase target;
    private boolean rotating;
    private boolean blocking;
    private float yaw;
    private float pitch;
    private double clickCredit;

    public KillAura(ModuleManager modules) {
        super("KillAura", Category.COMBAT);
        this.modules = modules;
    }

    // Runs after Scaffold, so it's known whether this tick is placing a block.
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onPreMotion(MotionEvent.Pre event) {
        // Drop the block before the movement packet and raise it again after attacking,
        // so the server never sees movement while blocking.
        unblock();
        swapBack();
        target = canAct() ? findTarget() : null;
        if (target != null && scaffoldSword.get() && modules.get(Scaffold.class).isEnabled()) {
            takeSword();
        }
        if (target == null) {
            rotating = false;
            clickCredit = 1.0;
            return;
        }
        if (!rotating) {
            yaw = event.yaw;
            pitch = event.pitch;
            rotating = true;
        }
        float[] wanted = Rotations.to(mc.thePlayer, target);
        float[] next = Rotations.step(yaw, pitch, wanted[0], wanted[1],
                // Between placements there's no time to turn gradually.
                modules.get(Scaffold.class).isEnabled() ? 180.0F : (float) turnSpeed.get(),
                mc.gameSettings.mouseSensitivity);
        yaw = next[0];
        pitch = next[1];
        event.yaw = yaw;
        event.pitch = pitch;
    }

    /** Attacks after the movement packet, so the server already has the new rotation. */
    @SubscribeEvent
    public void onPostMotion(MotionEvent.Post event) {
        if (target == null) {
            return;
        }
        double low = Math.min(minCps.get(), maxCps.get());
        double high = Math.max(minCps.get(), maxCps.get());
        clickCredit = Math.min(clickCredit + (low + random.nextDouble() * (high - low)) / 20.0, 2.0);

        if (clickCredit >= 1.0 && Rotations.hits(mc.thePlayer, target, yaw, pitch, range.get())) {
            clickCredit -= 1.0;
            unblock();
            mc.thePlayer.swingItem();
            mc.playerController.attackEntity(mc.thePlayer, target);
        }
        if (swappedFrom >= 0) {
            // Blocking with a sword that is about to be put away would only get in the way.
            swapBack();
        } else {
            block();
        }
    }

    /**
     * Holds your best hotbar sword for this tick's attack. It is chosen before the movement
     * packet, which is when the server takes up the new item's damage.
     */
    private void takeSword() {
        int best = -1;
        double bestDamage = -1.0;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (stack != null && stack.getItem() instanceof ItemSword) {
                double damage = ((ItemSword) stack.getItem()).getDamageVsEntity()
                        + 1.25 * EnchantmentHelper.getEnchantmentLevel(Enchantment.sharpness.effectId, stack);
                if (damage > bestDamage) {
                    best = slot;
                    bestDamage = damage;
                }
            }
        }
        if (best < 0 || best == mc.thePlayer.inventory.currentItem) {
            return;
        }
        swappedFrom = mc.thePlayer.inventory.currentItem;
        mc.thePlayer.inventory.currentItem = best;
        ((AccessorPlayerController) mc.playerController).rewound$syncCurrentPlayItem();
    }

    /** The server hears about this with the next tick, after the attack. */
    private void swapBack() {
        if (swappedFrom >= 0 && mc.thePlayer != null) {
            mc.thePlayer.inventory.currentItem = swappedFrom;
        }
        swappedFrom = -1;
    }

    private boolean canAct() {
        return mc.thePlayer != null && mc.theWorld != null && mc.currentScreen == null
                && mc.thePlayer.isEntityAlive() && !mc.thePlayer.isSpectator()
                // Scaffold gets the rotation on the ticks it places; the rest are free to attack.
                && (!modules.get(Scaffold.class).isEnabled()
                        || whileScaffold.get() && !modules.get(Scaffold.class).isPlacing())
                && !modules.get(BedNuker.class).isBreaking()
                && !modules.get(LongJump.class).isEnabled()
                && !modules.get(AntiFireball.class).isEngaging()
                && !modules.get(AutoHeal.class).isEating()
                && !modules.get(com.rewoundclient.module.player.Freecam.class).isFlying();
    }

    private EntityLivingBase findTarget() {
        EntityLivingBase best = null;
        double bestScore = Double.MAX_VALUE;
        boolean switching = "Switch".equals(targeting.get());
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!isValid(entity)) {
                continue;
            }
            EntityLivingBase living = (EntityLivingBase) entity;
            double score;
            if ("Health".equals(priority.get())) {
                score = living.getHealth();
            } else if ("Hurt time".equals(priority.get())) {
                // Whoever can take a hit soonest; distance settles ties.
                score = living.hurtTime * 100.0 + Rotations.distance(mc.thePlayer, living);
            } else if ("Angle".equals(priority.get())) {
                score = Rotations.yawDifference(mc.thePlayer, living);
            } else {
                score = Rotations.distance(mc.thePlayer, living);
            }
            // Targets ready to be hit come first; failing that, whoever is closest to ready.
            if (switching && living.hurtTime > hurtTime.get()) {
                score = 100000.0 + living.hurtTime;
            }
            if (score < bestScore) {
                best = living;
                bestScore = score;
            }
        }
        return best;
    }

    private boolean isValid(Entity entity) {
        if (!(entity instanceof EntityLivingBase) || entity == mc.thePlayer || entity instanceof EntityArmorStand) {
            return false;
        }
        EntityLivingBase living = (EntityLivingBase) entity;
        if (!living.isEntityAlive() || living.getHealth() <= 0) {
            return false;
        }
        boolean isPlayer = living instanceof EntityPlayer;
        if (isPlayer ? !players.get() : !others.get()) {
            return false;
        }
        if (living.isInvisible() && !invisibles.get()) {
            return false;
        }
        if (teams.get() && Teams.isTeammate(living)) {
            return false;
        }
        if (isPlayer && ((EntityPlayer) living).isSpectator()) {
            return false;
        }
        return Rotations.distance(mc.thePlayer, living) <= range.get()
                && Rotations.yawDifference(mc.thePlayer, living) <= fov.get() / 2.0
                && !modules.get(AntiBot.class).isBot(living);
    }

    /** Whether the sword should be drawn blocking, without you holding right click. */
    public boolean showsBlock() {
        return isEnabled() && showBlock.get() && blocking && mc.thePlayer != null && holdingSword();
    }

    /** Who is being attacked, or null. */
    public EntityLivingBase getTarget() {
        return isEnabled() ? target : null;
    }

    private boolean holdingSword() {
        return mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemSword;
    }

    private void block() {
        // Leave blocking alone while the player is holding right click themselves.
        if (!autoBlock.get() || blocking || !holdingSword() || mc.thePlayer.isUsingItem()) {
            return;
        }
        mc.getNetHandler().addToSendQueue(new C08PacketPlayerBlockPlacement(mc.thePlayer.getHeldItem()));
        blocking = true;
    }

    private void unblock() {
        if (!blocking) {
            return;
        }
        blocking = false;
        if (mc.thePlayer != null && mc.getNetHandler() != null) {
            mc.getNetHandler().addToSendQueue(new C07PacketPlayerDigging(
                    C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
        }
    }

    @Override
    protected void onEnable() {
        target = null;
        rotating = false;
        blocking = false;
        swappedFrom = -1;
        clickCredit = 1.0;
    }

    @Override
    protected void onDisable() {
        unblock();
        swapBack();
        target = null;
        rotating = false;
    }
}
