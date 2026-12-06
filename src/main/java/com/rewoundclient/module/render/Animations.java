package com.rewoundclient.module.render;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.combat.KillAura;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Changes how your held item moves in first person. Only you see it. */
public class Animations extends Module {

    private final ModeSetting swing = add(new ModeSetting("Swing", "Smooth", "Vanilla", "Punch", "Push", "Spin"));
    private final ModeSetting block = add(new ModeSetting("Block", "Exhibition", "Vanilla", "1.7", "Swank",
            "Swang", "Slide", "Spin"));
    private final NumberSetting slow = add(new NumberSetting("Swing slowness", 1.0, 0.5, 3.0, 0.1));
    private final BooleanSetting blockSwing = add(new BooleanSetting("Swing while blocking", true));
    private final NumberSetting offsetX = add(new NumberSetting("Item X", 0.0, -0.5, 0.5, 0.05));
    private final NumberSetting offsetY = add(new NumberSetting("Item Y", 0.0, -0.5, 0.5, 0.05));
    private final NumberSetting offsetZ = add(new NumberSetting("Item Z", 0.0, -0.5, 0.5, 0.05));
    private final NumberSetting size = add(new NumberSetting("Item size", 1.0, 0.5, 1.5, 0.05));

    private float partialTicks;

    public Animations() {
        super("Animations", Category.RENDER);
        swing.setListed(false);
        block.setListed(true);
    }

    public void frame(float partial) {
        partialTicks = partial;
    }

    public int swingLength(int vanilla) {
        return isEnabled() ? Math.max(2, (int) Math.round(vanilla * slow.get())) : vanilla;
    }

    private boolean blocking() {
        ItemStack held = mc.thePlayer.getHeldItem();
        return held != null && held.getItem() instanceof ItemSword && (mc.thePlayer.getItemInUseCount() > 0
                || RewoundClient.INSTANCE.getModules().get(KillAura.class).showsBlock());
    }

    /** Whether vanilla's own sideways lunge during a swing should be left out. */
    public boolean replacesLunge() {
        return isEnabled() && !"Vanilla".equals(swing.get());
    }

    /**
     * Stands in for vanilla's placing of the held item. Returns false to let vanilla do it.
     * For a blocking sword, vanilla's turn into the block pose still follows.
     */
    public boolean transform(float equip, float vanillaSwing) {
        if (!isEnabled() || mc.thePlayer == null) {
            return false;
        }
        GlStateManager.translate(offsetX.get(), offsetY.get(), offsetZ.get());
        float progress = mc.thePlayer.getSwingProgress(partialTicks);
        if (blocking()) {
            blockPose(equip, vanillaSwing, progress);
        } else if (mc.thePlayer.getItemInUseCount() > 0) {
            base(equip, vanillaSwing);
        } else {
            swingPose(equip, vanillaSwing, progress);
        }
        float scale = (float) size.get();
        GlStateManager.scale(scale, scale, scale);
        return true;
    }

    private void blockPose(float equip, float vanillaSwing, float progress) {
        String chosen = block.get();
        float wave = MathHelper.sin(MathHelper.sqrt_float(progress) * (float) Math.PI);
        if ("1.7".equals(chosen)) {
            base(equip, progress);
        } else if ("Exhibition".equals(chosen)) {
            base(equip / 2.0F, 0.0F);
            GlStateManager.translate(0.0F, 0.3F, 0.0F);
            GlStateManager.rotate(-wave * 31.0F, 1.0F, 0.0F, 2.0F);
            GlStateManager.rotate(-wave * 33.0F, 1.5F, wave / 1.1F, 0.0F);
        } else if ("Swank".equals(chosen)) {
            base(equip / 2.0F, progress);
            GlStateManager.rotate(wave * 15.0F, -wave, 0.0F, 9.0F);
            GlStateManager.rotate(wave * 40.0F, 1.0F, -wave / 2.0F, 0.0F);
        } else if ("Swang".equals(chosen)) {
            base(equip / 2.0F, 0.0F);
            GlStateManager.rotate(wave * 30.0F, -wave, 0.0F, 9.0F);
            GlStateManager.rotate(wave * 40.0F, 1.0F, -wave / 2.0F, 0.0F);
        } else if ("Slide".equals(chosen)) {
            base(equip, 0.0F);
            GlStateManager.translate(-0.1F * wave, 0.15F * wave, 0.0F);
            GlStateManager.rotate(-wave * 55.0F, 0.0F, 0.0F, 1.0F);
        } else if ("Spin".equals(chosen)) {
            base(equip, 0.0F);
            GlStateManager.rotate((System.currentTimeMillis() % 720L) / 2.0F, 0.0F, 0.0F, 1.0F);
        } else {
            base(equip, vanillaSwing);
        }
    }

    private void swingPose(float equip, float vanillaSwing, float progress) {
        String chosen = swing.get();
        if ("Vanilla".equals(chosen)) {
            base(equip, vanillaSwing);
            return;
        }
        // Rises and falls evenly, so there is no snap at either end.
        float ease = MathHelper.sin(progress * (float) Math.PI);
        ease *= ease;
        base(equip, 0.0F);
        if ("Smooth".equals(chosen)) {
            GlStateManager.rotate(-ease * 20.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(-ease * 20.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.rotate(-ease * 60.0F, 1.0F, 0.0F, 0.0F);
        } else if ("Punch".equals(chosen)) {
            GlStateManager.translate(-0.5F * ease, 0.2F * ease, -0.9F * ease);
        } else if ("Push".equals(chosen)) {
            GlStateManager.translate(0.0F, 0.0F, -0.5F * ease);
            GlStateManager.rotate(-ease * 30.0F, 1.0F, 0.0F, 0.0F);
        } else {
            GlStateManager.rotate(-progress * 360.0F, 1.0F, 0.0F, 0.0F);
        }
    }

    /** Vanilla's placing of an item in the right hand. */
    private static void base(float equip, float progress) {
        GlStateManager.translate(0.56F, -0.52F, -0.71999997F);
        GlStateManager.translate(0.0F, equip * -0.6F, 0.0F);
        GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
        float slowWave = MathHelper.sin(progress * progress * (float) Math.PI);
        float wave = MathHelper.sin(MathHelper.sqrt_float(progress) * (float) Math.PI);
        GlStateManager.rotate(slowWave * -20.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(wave * -20.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(wave * -80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.4F, 0.4F, 0.4F);
    }

    /** Vanilla won't swing while you block; this shows it anyway, without sending anything. */
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && mc.thePlayer != null && blockSwing.get()
                && mc.currentScreen == null && mc.gameSettings.keyBindAttack.isKeyDown() && blocking()
                && !mc.thePlayer.isSwingInProgress) {
            mc.thePlayer.swingProgressInt = -1;
            mc.thePlayer.isSwingInProgress = true;
        }
    }
}
