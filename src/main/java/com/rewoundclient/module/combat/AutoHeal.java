package com.rewoundclient.module.combat;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.item.ItemAppleGold;
import net.minecraft.item.ItemSoup;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Uses a head, golden apple or soup from your hotbar when your health runs low. */
public class AutoHeal extends Module {

    private final NumberSetting health = add(new NumberSetting("Health", 10, 2, 19, 1));
    private final BooleanSetting heads = add(new BooleanSetting("Heads", true));
    private final BooleanSetting apples = add(new BooleanSetting("Golden apples", true));
    private final BooleanSetting soup = add(new BooleanSetting("Soup", true));

    private int back = -1;
    private boolean usingHead;
    private int ticks;
    private int cooldown;

    public AutoHeal() {
        super("AutoHeal", Category.COMBAT);
    }

    /** KillAura holds off while this is true, so it doesn't interrupt the meal. */
    public boolean isEating() {
        return isEnabled() && back >= 0;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null || mc.currentScreen != null) {
            stop();
            return;
        }
        if (back >= 0 && usingHead) {
            // A head is used the moment it's clicked.
            if (++ticks >= 3) {
                stop();
            }
            return;
        }
        if (back >= 0) {
            ItemStack held = mc.thePlayer.getHeldItem();
            // A meal takes 32 ticks; soup is gone at once.
            if (++ticks > 36 || !food(held) || ticks > 3 && !mc.thePlayer.isUsingItem()) {
                stop();
            }
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (mc.thePlayer.getHealth() > health.get() || mc.thePlayer.capabilities.isCreativeMode) {
            return;
        }
        for (int slot = 0; heads.get() && slot < 9; slot++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (head(stack) && !mc.thePlayer.isPotionActive(Potion.regeneration)) {
                back = mc.thePlayer.inventory.currentItem;
                ticks = 0;
                usingHead = true;
                mc.thePlayer.inventory.currentItem = slot;
                // Used in the air only: holding the key would place it as a block.
                mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, stack);
                return;
            }
        }
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            boolean apple = stack != null && stack.getItem() instanceof ItemAppleGold;
            if (!food(stack) || apple && mc.thePlayer.isPotionActive(Potion.regeneration)) {
                continue;
            }
            back = mc.thePlayer.inventory.currentItem;
            ticks = 0;
            mc.thePlayer.inventory.currentItem = slot;
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), true);
            mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, stack);
            return;
        }
    }

    private boolean head(ItemStack stack) {
        return stack != null && stack.getItem() == Items.skull && stack.getMetadata() == 3;
    }

    private boolean food(ItemStack stack) {
        return stack != null && (apples.get() && stack.getItem() instanceof ItemAppleGold
                || soup.get() && stack.getItem() instanceof ItemSoup);
    }

    private void stop() {
        if (back < 0) {
            return;
        }
        if (!usingHead) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), false);
        }
        if (mc.thePlayer != null) {
            mc.thePlayer.inventory.currentItem = back;
        }
        back = -1;
        cooldown = usingHead ? 20 : 10;
        usingHead = false;
    }

    @Override
    protected void onDisable() {
        stop();
    }
}
