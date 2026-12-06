package com.rewoundclient.module.render;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.combat.KillAura;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A panel about whoever you're fighting. */
public class TargetHud extends Module {

    private static final int WIDTH = 140;
    private static final int HEIGHT = 40;

    private final NumberSetting offsetX = add(new NumberSetting("X offset", 20, -300, 300, 5));
    private final NumberSetting offsetY = add(new NumberSetting("Y offset", 20, -200, 200, 5));

    private EntityLivingBase target;
    private long seen;
    private float shownHealth;

    public TargetHud() {
        super("TargetHUD", Category.RENDER);
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (event.entityPlayer == mc.thePlayer && event.target instanceof EntityLivingBase) {
            track((EntityLivingBase) event.target);
        }
    }

    private void track(EntityLivingBase entity) {
        if (entity != target) {
            target = entity;
            shownHealth = entity.getHealth();
        }
        seen = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) {
            return;
        }
        EntityLivingBase aura = RewoundClient.INSTANCE.getModules().get(KillAura.class).getTarget();
        if (aura != null) {
            track(aura);
        }
        if (target == null || target.worldObj != mc.theWorld || System.currentTimeMillis() - seen > 2000L) {
            target = null;
            return;
        }
        ScaledResolution screen = new ScaledResolution(mc);
        int x = screen.getScaledWidth() / 2 + (int) offsetX.get();
        int y = screen.getScaledHeight() / 2 + (int) offsetY.get();
        Gui.drawRect(x, y, x + WIDTH, y + HEIGHT, 0xC0101010);
        Gui.drawRect(x, y, x + WIDTH, y + 1, 0xFF000000 | Theme.color(0));

        int left = x + 4;
        if (target instanceof AbstractClientPlayer) {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            mc.getTextureManager().bindTexture(((AbstractClientPlayer) target).getLocationSkin());
            Gui.drawScaledCustomSizeModalRect(x + 4, y + 4, 8, 8, 8, 8, 32, 32, 64, 64);
            Gui.drawScaledCustomSizeModalRect(x + 4, y + 4, 40, 8, 8, 8, 32, 32, 64, 64);
            left = x + 40;
        }
        float health = target.getHealth() + target.getAbsorptionAmount();
        float mine = mc.thePlayer.getHealth() + mc.thePlayer.getAbsorptionAmount();
        mc.fontRendererObj.drawStringWithShadow(
                mc.fontRendererObj.trimStringToWidth(target.getName(), x + WIDTH - left - 4), left, y + 5, 0xFFFFFFFF);
        String state = mine > health ? "\u00a7aWinning" : mine < health ? "\u00a7cLosing" : "\u00a7eEven";
        mc.fontRendererObj.drawStringWithShadow(String.format("%.1f HP  %.1fm  %s", health,
                mc.thePlayer.getDistanceToEntity(target), ""), left, y + 16, 0xFFCCCCCC);
        mc.fontRendererObj.drawStringWithShadow(state, left, y + 26, 0xFFFFFFFF);

        // The bar eases towards the real value, leaving a trace of the last hit.
        shownHealth += (target.getHealth() - shownHealth) * 0.08F;
        int full = WIDTH - 8;
        int now = (int) (full * Math.max(0.0F, Math.min(1.0F, target.getHealth() / target.getMaxHealth())));
        int trace = (int) (full * Math.max(0.0F, Math.min(1.0F, shownHealth / target.getMaxHealth())));
        Gui.drawRect(x + 4, y + HEIGHT - 3, x + 4 + full, y + HEIGHT - 1, 0xFF303030);
        Gui.drawRect(x + 4, y + HEIGHT - 3, x + 4 + trace, y + HEIGHT - 1, 0xFFFFFFFF);
        Gui.drawRect(x + 4, y + HEIGHT - 3, x + 4 + now, y + HEIGHT - 1, 0xFF000000 | Targets.healthColor(target));
    }

    @Override
    protected void onDisable() {
        target = null;
    }
}
