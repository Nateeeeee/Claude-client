package com.rewoundclient.module.player;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Holds the fastest tool in your hotbar while you mine. */
public class AutoTool extends Module {

    private final BooleanSetting restore = add(new BooleanSetting("Switch back", true));

    private int back = -1;

    public AutoTool() {
        super("AutoTool", Category.PLAYER);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null) {
            return;
        }
        if (mc.currentScreen != null || !mc.gameSettings.keyBindAttack.isKeyDown() || mc.objectMouseOver == null
                || mc.objectMouseOver.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            if (back >= 0 && restore.get() && !mc.gameSettings.keyBindAttack.isKeyDown()) {
                mc.thePlayer.inventory.currentItem = back;
            }
            if (!mc.gameSettings.keyBindAttack.isKeyDown()) {
                back = -1;
            }
            return;
        }
        Block block = mc.theWorld.getBlockState(mc.objectMouseOver.getBlockPos()).getBlock();
        int best = mc.thePlayer.inventory.currentItem;
        float speed = speed(best, block);
        for (int slot = 0; slot < 9; slot++) {
            if (speed(slot, block) > speed) {
                best = slot;
                speed = speed(slot, block);
            }
        }
        if (best != mc.thePlayer.inventory.currentItem) {
            if (back < 0) {
                back = mc.thePlayer.inventory.currentItem;
            }
            mc.thePlayer.inventory.currentItem = best;
        }
    }

    private float speed(int slot, Block block) {
        ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
        return stack == null ? 1.0F : stack.getStrVsBlock(block);
    }
}
