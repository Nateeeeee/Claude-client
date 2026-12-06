package com.rewoundclient.module.combat;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.movement.Fly;
import com.rewoundclient.module.movement.LongJump;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.MoveUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/**
 * Circles KillAura's target while you hold a movement key. Speed is whatever you already
 * have, only redirected, so it works alongside the Speed module. A and D choose the way round.
 */
public class TargetStrafe extends Module {

    private final NumberSetting radius = add(new NumberSetting("Radius", 2.5, 1.0, 5.0, 0.1));
    private final BooleanSetting needJump = add(new BooleanSetting("Hold jump", false));
    private final BooleanSetting avoidVoid = add(new BooleanSetting("Avoid void", true));
    private final BooleanSetting circle = add(new BooleanSetting("Circle", true));

    private int side = 1;
    private int lastKey;
    private int cooldown;
    private boolean turned;
    private boolean strafing;
    private float cameraYaw;

    public TargetStrafe() {
        super("TargetStrafe", Category.COMBAT);
    }

    /** Points this tick's movement round the target. Followed by {@link #afterMove()}. */
    public void beforeMove() {
        turned = false;
        strafing = false;
        if (!isEnabled() || mc.currentScreen != null || !MoveUtil.isMoving(mc.thePlayer)
                || needJump.get() && !mc.gameSettings.keyBindJump.isKeyDown()) {
            return;
        }
        ModuleManager modules = RewoundClient.INSTANCE.getModules();
        EntityLivingBase target = modules.get(KillAura.class).getTarget();
        if (target == null || target.isDead || modules.get(Scaffold.class).isEnabled()
                || modules.get(Fly.class).isEnabled() || modules.get(LongJump.class).isEnabled()) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        // Pressing A or D switches direction on the same tick. Only a fresh press counts,
        // so a wall or edge can still turn you back while the key stays down.
        int key = (int) Math.signum(mc.thePlayer.movementInput.moveStrafe);
        if (key != 0 && key != lastKey) {
            side = -key;
            cooldown = 0;
        }
        lastKey = key;
        float heading = heading(target, side);
        if (cooldown == 0 && (mc.thePlayer.isCollidedHorizontally || avoidVoid.get() && overDrop(heading))) {
            side = -side;
            cooldown = 10;
            heading = heading(target, side);
        }
        double speed = MoveUtil.speed(mc.thePlayer);
        // Both ways lead off an edge: hold still.
        if (avoidVoid.get() && overDrop(heading)) {
            speed = 0.0;
        }
        double radians = Math.toRadians(heading);
        mc.thePlayer.motionX = -Math.sin(radians) * speed;
        mc.thePlayer.motionZ = Math.cos(radians) * speed;

        // Turn the player for the length of the move, so key input pushes the same way.
        float input = (float) Math.toDegrees(Math.atan2(-mc.thePlayer.moveStrafing, mc.thePlayer.moveForward));
        cameraYaw = mc.thePlayer.rotationYaw;
        mc.thePlayer.rotationYaw = heading - input;
        turned = true;
        strafing = true;
    }

    public void afterMove() {
        if (turned) {
            mc.thePlayer.rotationYaw = cameraYaw;
            turned = false;
        }
    }

    /** The ring being strafed round: green while circling, white otherwise. */
    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        if (!circle.get() || mc.thePlayer == null) {
            return;
        }
        EntityLivingBase target = RewoundClient.INSTANCE.getModules().get(KillAura.class).getTarget();
        if (target == null || target.isDead) {
            return;
        }
        float pt = event.partialTicks;
        double x = target.lastTickPosX + (target.posX - target.lastTickPosX) * pt - mc.getRenderManager().viewerPosX;
        double y = target.lastTickPosY + (target.posY - target.lastTickPosY) * pt - mc.getRenderManager().viewerPosY;
        double z = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * pt - mc.getRenderManager().viewerPosZ;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(2.5F);
        GlStateManager.color(strafing ? 0.2F : 1.0F, 1.0F, strafing ? 0.3F : 1.0F, 0.9F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 64; i++) {
            double angle = Math.PI * 2.0 * i / 64;
            GL11.glVertex3d(x + Math.cos(angle) * radius.get(), y + 0.05, z + Math.sin(angle) * radius.get());
        }
        GL11.glEnd();
        GL11.glLineWidth(1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    @Override
    protected void onDisable() {
        strafing = false;
    }

    /** Straight at a distant target, round it at the radius, outwards when too close. */
    private float heading(EntityLivingBase target, int direction) {
        double dx = target.posX - mc.thePlayer.posX;
        double dz = target.posZ - mc.thePlayer.posZ;
        float towards = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        double gap = Math.sqrt(dx * dx + dz * dz) - radius.get();
        float offset = 90.0F - MathHelper.clamp_float((float) gap * 60.0F, -90.0F, 90.0F);
        return towards + direction * offset;
    }

    /** Whether there is nothing within a few blocks below the spot just ahead. */
    private boolean overDrop(float heading) {
        double radians = Math.toRadians(heading);
        return mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, mc.thePlayer.getEntityBoundingBox()
                .offset(-Math.sin(radians) * 0.8, 0.0, Math.cos(radians) * 0.8)
                .addCoord(0.0, -5.0, 0.0)).isEmpty();
    }
}
