package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Your potion effects and the time left on each. */
public class PotionHud extends Module {

    private final NumberSetting y = add(new NumberSetting("Y position", 40, 14, 300, 2));

    public PotionHud() {
        super("PotionHUD", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) {
            return;
        }
        int line = (int) y.get();
        for (PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
            Potion potion = Potion.potionTypes[effect.getPotionID()];
            if (potion == null) {
                continue;
            }
            String level = effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "";
            String text = I18n.format(potion.getName()) + level + " \u00a77" + Potion.getDurationString(effect);
            mc.fontRendererObj.drawStringWithShadow(text, 4, line, 0xFF000000 | potion.getLiquidColor());
            line += 11;
        }
    }
}
