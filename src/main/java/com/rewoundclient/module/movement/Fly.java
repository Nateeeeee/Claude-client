package com.rewoundclient.module.movement;

import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.mixin.AccessorMinecraft;
import com.rewoundclient.mixin.AccessorPlayerController;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.setting.Setting;
import com.rewoundclient.util.MoveUtil;
import com.rewoundclient.util.Theme;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.potion.Potion;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Vanilla: free flight with jump and sneak for height.
 *
 * Rewound: the fly from Adjust client, used with its owner's permission.
 *
 * Damage: from the ground, takes a little self damage, then glides level with a burst of speed
 * that wears off. Nothing but you turns the fly off.
 * Disabler: triggered by a thrown ender pearl or fireball, or by hovering still in mid-air for
 * about four seconds, after which you can fly freely for three seconds.
 * Drop: switched on during a long fall, flies level while holding your packets back.
 */
public class Fly extends Module {

    private static final long DISABLED_FOR = 3000L;
    private static final long HOVER_NEEDED = 3920L;
    private static final long HOVER_SHOWN = 4250L;

    private enum State {
        DAMAGE, DROP, PEARL, FIREBALL, HOVER, DISABLED
    }

    private enum Throw {
        ROTATE, THROW, WAITING
    }

    private final ModeSetting mode = add(new ModeSetting("Mode", "Rewound", "Vanilla"));
    private final NumberSetting vanillaSpeed = add(new NumberSetting("Vanilla speed", 1.0, 0.2, 3.0, 0.1));
    private final NumberSetting vanillaUp = add(new NumberSetting("Vanilla up speed", 0.5, 0.1, 2.0, 0.1));
    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.5, 5.0, 0.05));
    private final ModeSetting damage = add(new ModeSetting("Damage", "Normal", "Wait", "None"));
    private final BooleanSetting timerOn = add(new BooleanSetting("Timer", true));
    private final NumberSetting timerSpeed = add(new NumberSetting("Timer speed", 2.0, 0.5, 10.0, 0.05));
    private final NumberSetting timerTime = add(new NumberSetting("Timer ms", 500, 5, 2000, 5));
    private final BooleanSetting drop = add(new BooleanSetting("Drop", true));
    private final NumberSetting dropSpeed = add(new NumberSetting("Drop speed", 4.0, 0.5, 10.0, 0.1));
    private final BooleanSetting disabler = add(new BooleanSetting("Disabler", true));
    private final BooleanSetting usePearl = add(new BooleanSetting("Ender pearl", true));
    private final BooleanSetting useFireball = add(new BooleanSetting("Fireball", true));
    private final BooleanSetting useHover = add(new BooleanSetting("Hover packet", true));
    private final NumberSetting flat = add(new NumberSetting("Fly speed", 4.0, 0.5, 10.0, 0.1));
    private final NumberSetting rise = add(new NumberSetting("Up speed", 2.0, 0.5, 10.0, 0.1));
    private final BooleanSetting progress = add(new BooleanSetting("Progress", true));
    private final BooleanSetting bobbing = add(new BooleanSetting("Bobbing", false));

    private final Random random = new Random();
    private final List<Packet> held = new ArrayList<Packet>();

    private State state;
    private boolean started;
    private int stage;
    private int levelTicks;
    private double moveSpeed;
    private double lastDistance;
    private boolean waitingForDamage;
    private long boostUntil;
    private long since;
    private int ticksSinceSetback;
    private Throw throwing;
    private int throwSlot;
    private int slotBefore = -1;
    private boolean overrideMove;
    private double moveX;
    private double moveZ;
    private boolean timerChanged;
    private boolean holding;
    private boolean releasing;
    private boolean flewFreely;
    private boolean toldWaiting;
    /** Climb logging: what the fly asked for this tick, and how many lines have been written. */
    private double askedY;
    private double beforeY = Double.NaN;
    private int climbLines;

    /** Kept up to date even while the module is off, so an earlier throw still counts. */
    private long pearlThrown;
    private long fireballThrown;
    private long disabledUntil;

    public Fly() {
        super("Fly", Category.MOVEMENT);
        shownWith(timerOn, timerSpeed, timerTime);
        shownWith(drop, dropSpeed);
        shownWith(disabler, usePearl, useFireball, useHover, flat, rise, progress);
        for (Setting setting : getSettings()) {
            if (setting == mode) {
                continue;
            }
            if (setting == vanillaSpeed || setting == vanillaUp) {
                setting.showWhen(() -> vanilla());
            } else if (setting != timerSpeed && setting != timerTime && setting != dropSpeed
                    && setting != usePearl && setting != useFireball && setting != useHover
                    && setting != flat && setting != rise && setting != progress) {
                setting.showWhen(() -> !vanilla());
            }
        }
    }

    private boolean vanilla() {
        return "Vanilla".equals(mode.get());
    }

    private static void shownWith(final BooleanSetting owner, Setting... settings) {
        for (Setting setting : settings) {
            // Only Rewound has settings that depend on another.
            setting.showWhen(() -> owner.isVisible() && owner.get());
        }
    }

    /** Never restored from the config, so joining a server can't start it by surprise. */
    @Override
    public boolean restoresEnabled() {
        return false;
    }

    @Override
    protected void onEnable() {
        state = null;
        started = false;
        stage = 0;
        levelTicks = 0;
        moveSpeed = 0.0;
        waitingForDamage = false;
        boostUntil = 0;
        since = 0;
        ticksSinceSetback = 100;
        slotBefore = -1;
        overrideMove = false;
        holding = false;
        held.clear();
        flewFreely = false;
        toldWaiting = false;
        beforeY = Double.NaN;
        climbLines = 0;
    }

    @Override
    protected void onDisable() {
        if (mc.thePlayer != null && flewFreely) {
            mc.thePlayer.motionX = 0.0;
            mc.thePlayer.motionY = 0.0;
            mc.thePlayer.motionZ = 0.0;
        }
        flewFreely = false;
        endRewound();
    }

    /** Puts back whatever a Rewound flight changed. */
    private void endRewound() {
        if (mc.thePlayer != null && started) {
            if (MoveUtil.speed(mc.thePlayer) > baseSpeed()) {
                mc.thePlayer.motionX = 0.0;
                mc.thePlayer.motionZ = 0.0;
                if (state == State.DISABLED) {
                    mc.thePlayer.motionY = 0.0;
                }
            }
        }
        restoreSlot();
        if (timerChanged) {
            timer(1.0F);
        }
        release();
        started = false;
        state = null;
    }

    /** Works out what this activation is going to do. */
    private void start() {
        started = true;
        if (disabler.get()) {
            if (System.currentTimeMillis() < disabledUntil) {
                state = State.DISABLED;
                return;
            }
            if (!mc.thePlayer.onGround && useHover.get() && !MoveUtil.isMoving(mc.thePlayer)
                    && (mc.thePlayer.fallDistance < 4.0F || !drop.get())) {
                state = State.HOVER;
                return;
            }
            if (usePearl.get() && prepareThrow(ItemEnderPearl.class)) {
                state = State.PEARL;
                return;
            }
            if (useFireball.get() && prepareThrow(ItemFireball.class)) {
                state = State.FIREBALL;
                return;
            }
        }
        if (mc.thePlayer.onGround) {
            state = State.DAMAGE;
        } else if (drop.get() && mc.thePlayer.fallDistance > 4.0F) {
            state = State.DROP;
            since = System.currentTimeMillis();
        }
    }

    private boolean prepareThrow(Class<? extends Item> type) {
        for (int offset = 0; offset < 9; offset++) {
            int slot = (mc.thePlayer.inventory.currentItem + offset) % 9;
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (stack != null && type.isInstance(stack.getItem())) {
                throwSlot = slot;
                throwing = Throw.ROTATE;
                since = System.currentTimeMillis();
                return true;
            }
        }
        return false;
    }

    private double baseSpeed() {
        double base = 0.2873;
        if (mc.thePlayer.isPotionActive(Potion.moveSpeed)) {
            base *= 1.0 + 0.2 * (mc.thePlayer.getActivePotionEffect(Potion.moveSpeed).getAmplifier() + 1);
        }
        return base;
    }

    private double jumpMotion() {
        double jump = 0.42F;
        if (mc.thePlayer.isPotionActive(Potion.jump)) {
            jump += (mc.thePlayer.getActivePotionEffect(Potion.jump).getAmplifier() + 1) * 0.1F;
        }
        return jump;
    }

    /** Runs just before the player's movement is worked out. */
    public void beforeMove() {
        overrideMove = false;
        if (!isEnabled() || mc.thePlayer == null) {
            return;
        }
        beforeY = mc.thePlayer.posY;
        askedY = Double.NaN;
        if (timerChanged) {
            timer(1.0F);
        }
        if (vanilla()) {
            if (started) {
                // Switched over in mid-flight.
                endRewound();
            }
            flewFreely = true;
            hover(vanillaSpeed.get(), vanillaUp.get());
            return;
        }
        flewFreely = false;
        if (!started) {
            stage = 0;
            start();
        }
        if (state == null) {
            if (!toldWaiting) {
                toldWaiting = true;
                say("Fly: waiting. Stand on the ground, or hold a pearl or fireball.");
            }
            started = false;
            return;
        }
        ticksSinceSetback++;
        long now = System.currentTimeMillis();
        switch (state) {
            case DAMAGE:
                glide(now);
                break;
            case DISABLED:
                hover(flat.get(), rise.get());
                break;
            case DROP:
                dropFly(now);
                break;
            case PEARL:
            case FIREBALL:
                if (now - since > 5000L) {
                    say("Fly: the throw didn't trigger the disabler, gliding instead.");
                    carryOn();
                    return;
                }
                if (state == State.FIREBALL || throwing != Throw.WAITING) {
                    horizontal(0.0);
                }
                break;
            case HOVER:
                if (since != 0 && now - since > HOVER_SHOWN + 4000L) {
                    say("Fly: hovering didn't trigger the disabler, gliding instead.");
                    carryOn();
                    return;
                }
                mc.thePlayer.motionY = 0.0;
                horizontal(0.0);
                break;
            default:
                break;
        }
    }

    /** Level flight, with jump and sneak for height. */
    private void hover(double across, double vertical) {
        double y = 0.0;
        if (mc.gameSettings.keyBindJump.isKeyDown()) {
            y += vertical;
        }
        if (mc.gameSettings.keyBindSneak.isKeyDown()) {
            y -= vertical;
        }
        mc.thePlayer.motionY = y;
        askedY = y;
        horizontal(across);
    }

    private void glide(long now) {
        double base = baseSpeed();
        if (stage == 0) {
            moveSpeed = waitingForDamage ? 0.0 : base;
        } else if (stage == 1) {
            mc.thePlayer.motionY = 0.0;
            moveSpeed = speed.get();
        } else if (stage == 2) {
            mc.thePlayer.motionY = jumpMotion();
            moveSpeed *= 2.145;
        } else if (stage == 3) {
            mc.thePlayer.motionY = 0.0;
            moveSpeed = lastDistance - (lastDistance - base) * 0.66;
        } else {
            moveSpeed = Math.min(Math.max(lastDistance - lastDistance / 160.0,
                    lastDistance - (lastDistance - base) / 33.3),
                    lastDistance - (lastDistance - base) * 0.02) - 0.00001;
            mc.thePlayer.motionY = 0.0;
        }
        // Just after a setback, go no faster than walking.
        if (ticksSinceSetback < 10) {
            moveSpeed = waitingForDamage ? 0.0 : base;
        } else if (!waitingForDamage) {
            moveSpeed = Math.max(moveSpeed, base);
        }
        horizontal(moveSpeed);
        if (stage >= 1) {
            if (now < boostUntil) {
                timer((float) timerSpeed.get());
            }
            stage++;
        }
    }

    private void dropFly(long now) {
        // Packets can't be held for long without being kicked.
        if (mc.thePlayer.onGround || now - since > 3000L) {
            carryOn();
            return;
        }
        mc.thePlayer.motionY = 0.0;
        horizontal(dropSpeed.get());
        if (mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer,
                mc.thePlayer.getEntityBoundingBox().offset(moveX, 0.0, moveZ)).isEmpty()) {
            holding = true;
        } else {
            release();
        }
    }

    /** Whatever was being tried is over: send anything held and glide level, with no new damage. */
    private void carryOn() {
        restoreSlot();
        release();
        state = State.DAMAGE;
        stage = 4;
        waitingForDamage = false;
    }

    private void horizontal(double amount) {
        MoveUtil.strafe(mc.thePlayer, amount);
        moveX = mc.thePlayer.motionX;
        moveZ = mc.thePlayer.motionZ;
        overrideMove = true;
    }

    /** This tick's horizontal movement as {x, z}, or null to leave it alone. */
    public double[] move() {
        if (!overrideMove || !isEnabled()) {
            return null;
        }
        overrideMove = false;
        mc.thePlayer.motionX = moveX;
        mc.thePlayer.motionZ = moveZ;
        return new double[]{moveX, moveZ};
    }

    /** Runs late so the downward look for a throw wins over other modules. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPreMotion(MotionEvent.Pre event) {
        if (!started || state == null) {
            return;
        }
        lastDistance = Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX,
                mc.thePlayer.posZ - mc.thePlayer.prevPosZ);
        if (state == State.DAMAGE) {
            damageMotion(event);
        } else if (state == State.HOVER && since == 0) {
            double x = mc.thePlayer.posX;
            double y = mc.thePlayer.posY;
            double z = mc.thePlayer.posZ;
            sendDirect(new C03PacketPlayer.C04PacketPlayerPosition(x, y + 0.2, z, false));
            sendDirect(new C03PacketPlayer.C04PacketPlayerPosition(x, y + 0.1, z, false));
            mc.thePlayer.setPosition(x, y + 0.1, z);
            event.y = y + 0.1;
            since = System.currentTimeMillis();
            say("Fly: getting ready, hold still.");
        } else if ((state == State.PEARL || state == State.FIREBALL) && throwing != Throw.WAITING) {
            event.pitch = 90.0F;
            slotBefore = slotBefore < 0 ? mc.thePlayer.inventory.currentItem : slotBefore;
            mc.thePlayer.inventory.currentItem = throwSlot;
            ((AccessorPlayerController) mc.playerController).rewound$syncCurrentPlayItem();
        }
        if (bobbing.get()) {
            mc.thePlayer.cameraYaw = 0.1F;
        }
    }

    /** One tick to turn down, the next to throw, so the server has the new look first. */
    @SubscribeEvent
    public void onPostMotion(MotionEvent.Post event) {
        if (!started || state != State.PEARL && state != State.FIREBALL) {
            return;
        }
        if (throwing == Throw.ROTATE) {
            throwing = Throw.THROW;
        } else if (throwing == Throw.THROW) {
            ItemStack stack = mc.thePlayer.getHeldItem();
            if (stack != null) {
                mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, stack);
            }
            throwing = Throw.WAITING;
            restoreSlot();
        }
    }

    private void damageMotion(MotionEvent.Pre event) {
        if (stage == 0) {
            if (!mc.thePlayer.onGround || lastDistance <= 0.0) {
                return;
            }
            if (!"None".equals(damage.get())) {
                hurtSelf();
                if ("Wait".equals(damage.get())) {
                    waitingForDamage = true;
                } else {
                    stage = 1;
                }
            } else {
                moveSpeed = 0.0;
                stage = 4;
            }
            if (timerOn.get()) {
                boostUntil = System.currentTimeMillis() + (long) timerTime.get();
            }
            return;
        }
        if ((levelTicks & 1) == 0) {
            double offset = 1.0E-9 - random.nextDouble() * 9.9999E-10;
            mc.thePlayer.setPosition(mc.thePlayer.posX, mc.thePlayer.posY + offset, mc.thePlayer.posZ);
            event.y += offset;
        }
        levelTicks++;
    }

    /** Many tiny drops adding up to just over a safe fall, then a landing. */
    private void hurtSelf() {
        double x = mc.thePlayer.posX;
        double y = mc.thePlayer.posY;
        double z = mc.thePlayer.posZ;
        double fall = 3.1;
        if (mc.thePlayer.isPotionActive(Potion.jump)) {
            fall += mc.thePlayer.getActivePotionEffect(Potion.jump).getAmplifier() + 1;
        }
        double step = 0.06249;
        int sent = 0;
        for (double done = 0.0; done < fall; done += step) {
            sendDirect(new C03PacketPlayer.C04PacketPlayerPosition(x, y + step, z, false));
            sendDirect(new C03PacketPlayer.C04PacketPlayerPosition(x, y, z, false));
            sent += 2;
        }
        sendDirect(new C03PacketPlayer.C04PacketPlayerPosition(x, y, z, true));
        // The game is slowed for a moment to make room for all those packets.
        float slow = (sent + 1) * 0.001F;
        timer(slow > 0.2F ? 0.8F : 1.0F - slow);
    }

    /** Past every module's packet hooks. */
    private void sendDirect(Packet packet) {
        mc.getNetHandler().getNetworkManager().sendPacket(packet);
    }

    /** Sees every outgoing packet. Returns true if Drop is holding it back. */
    public boolean holds(Packet packet) {
        if (packet instanceof C08PacketPlayerBlockPlacement
                && ((C08PacketPlayerBlockPlacement) packet).getPlacedBlockDirection() == 255
                && mc.thePlayer != null && mc.thePlayer.getHeldItem() != null) {
            Item item = mc.thePlayer.getHeldItem().getItem();
            if (item instanceof ItemEnderPearl) {
                pearlThrown = System.currentTimeMillis();
            } else if (item instanceof ItemFireball) {
                fireballThrown = System.currentTimeMillis();
            }
        }
        if (!isEnabled() || !holding || releasing) {
            return false;
        }
        if (packet instanceof C03PacketPlayer || packet instanceof C02PacketUseEntity
                || packet instanceof C07PacketPlayerDigging || packet instanceof C08PacketPlayerBlockPlacement
                || packet instanceof C0APacketAnimation || packet instanceof C0BPacketEntityAction) {
            held.add(packet);
            return true;
        }
        return false;
    }

    private void release() {
        holding = false;
        if (held.isEmpty()) {
            return;
        }
        releasing = true;
        if (mc.getNetHandler() != null) {
            for (Packet packet : held) {
                mc.getNetHandler().addToSendQueue(packet);
            }
        }
        held.clear();
        releasing = false;
    }

    /** The server has moved you. */
    public void onSetback() {
        long now = System.currentTimeMillis();
        // A pearl landing arrives this way.
        if (now - pearlThrown < 5000L) {
            pearlThrown = 0;
            disable(now);
            return;
        }
        if (!isEnabled() || !started) {
            return;
        }
        // A setback never turns the fly off: it carries on, briefly at walking speed.
        ticksSinceSetback = 0;
        if (state == State.HOVER && since != 0 && now - since >= HOVER_NEEDED) {
            disable(now);
        }
    }

    /** Knockback or an explosion, which is how a fireball arrives. */
    public void onKnockback() {
        long now = System.currentTimeMillis();
        if (now - fireballThrown < 3000L) {
            fireballThrown = 0;
            disable(now);
        }
    }

    /** The server says you were hurt. */
    public void onHurt() {
        if (isEnabled() && state == State.DAMAGE && stage == 0 && waitingForDamage) {
            waitingForDamage = false;
            stage = 1;
        }
    }

    /** The movement checks are off for the next few seconds. */
    private void disable(long now) {
        disabledUntil = now + DISABLED_FOR;
        if (isEnabled() && started && disabler.get()) {
            restoreSlot();
            release();
            state = State.DISABLED;
            say("Fly: you can fly for 3 seconds.");
        }
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || !progress.get() || !started) {
            return;
        }
        long now = System.currentTimeMillis();
        float done;
        if (state == State.HOVER && since != 0) {
            done = (now - since) / (float) HOVER_SHOWN;
        } else if (state == State.DISABLED && now < disabledUntil) {
            done = (disabledUntil - now) / (float) DISABLED_FOR;
        } else {
            return;
        }
        ScaledResolution screen = new ScaledResolution(mc);
        int left = screen.getScaledWidth() / 2 - 50;
        int top = screen.getScaledHeight() / 2 + 24;
        Gui.drawRect(left, top, left + 100, top + 4, 0x90000000);
        Gui.drawRect(left, top, left + (int) (100 * MathHelper.clamp_float(done, 0.0F, 1.0F)), top + 4,
                0xFF000000 | Theme.color(0));
    }

    /**
     * Writes a line to the game log whenever you rise while flying without holding jump, with
     * enough to tell what moved you.
     */
    @SubscribeEvent
    public void logClimb(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || climbLines >= 60) {
            return;
        }
        double rose = mc.thePlayer.posY - mc.thePlayer.prevPosY;
        if (rose < 0.001 || mc.gameSettings.keyBindJump.isKeyDown()) {
            return;
        }
        climbLines++;
        LogManager.getLogger("ClaudeFly").info("climb rose=" + rose + " asked=" + askedY
                + " sinceBeforeMove=" + (mc.thePlayer.posY - beforeY) + " motionY=" + mc.thePlayer.motionY
                + " mode=" + mode.get() + " state=" + state + " stage=" + stage
                + " forward=" + mc.thePlayer.movementInput.moveForward
                + " inputJump=" + mc.thePlayer.movementInput.jump
                + " sneak=" + mc.thePlayer.movementInput.sneak
                + " ground=" + mc.thePlayer.onGround + " wall=" + mc.thePlayer.isCollidedHorizontally
                + " step=" + mc.thePlayer.stepHeight + " creativeFly=" + mc.thePlayer.capabilities.isFlying
                + " pitch=" + mc.thePlayer.rotationPitch + " y=" + mc.thePlayer.posY);
    }

    /** After dying, the fly starts afresh. */
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && started && mc.thePlayer != null
                && !mc.thePlayer.isEntityAlive()) {
            endRewound();
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            held.clear();
            disabledUntil = 0;
            pearlThrown = 0;
            fireballThrown = 0;
            slotBefore = -1;
            started = false;
            state = null;
            toldWaiting = false;
            if (timerChanged) {
                timer(1.0F);
            }
        }
    }

    private void restoreSlot() {
        if (slotBefore >= 0 && mc.thePlayer != null) {
            mc.thePlayer.inventory.currentItem = slotBefore;
        }
        slotBefore = -1;
    }

    private void timer(float value) {
        ((AccessorMinecraft) mc).rewound$getTimer().timerSpeed = value;
        timerChanged = value != 1.0F;
    }

    private void say(String text) {
        mc.thePlayer.addChatMessage(new ChatComponentText("[Claude] " + text));
    }
}
