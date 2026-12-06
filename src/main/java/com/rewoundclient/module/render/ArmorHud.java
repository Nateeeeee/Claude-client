package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Your armour and held item, with the durability left, above the hotbar. */
public class ArmorHud extends Module {

    public ArmorHud() {
        super("ArmorHUD", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) {
            return;
        }
        ScaledResolution screen = new ScaledResolution(mc);
        int x = screen.getScaledWidth() / 2 + 8;
        int y = screen.getScaledHeight() - 70;
        for (int i = 4; i >= 0; i--) {
            ItemStack stack = i == 4 ? mc.thePlayer.getHeldItem() : mc.thePlayer.inventory.armorInventory[i];
            if (stack == null) {
                continue;
            }
            Draw.item(stack, x, y);
            if (stack.isItemStackDamageable()) {
                int left = stack.getMaxDamage() - stack.getItemDamage();
                String text = String.valueOf(left);
                mc.fontRendererObj.drawStringWithShadow(text, x + 8 - mc.fontRendererObj.getStringWidth(text) / 2, y - 9,
                        left * 4 < stack.getMaxDamage() ? 0xFFFF5555 : 0xFFFFFFFF);
            }
            x += 19;
        }
    }
}
