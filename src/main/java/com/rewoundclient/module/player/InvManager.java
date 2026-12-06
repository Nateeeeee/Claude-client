package com.rewoundclient.module.player;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.gui.ItemListGui;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.combat.KillAura;
import com.rewoundclient.setting.ActionSetting;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.InvUtil;
import com.rewoundclient.util.ItemRules;
import com.rewoundclient.util.MoveUtil;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Wears your best armour, puts chosen items in chosen hotbar slots and throws out worse gear.
 * One click per delay. Slot numbers run 1 to 9; 0 leaves that item alone.
 * Silent works with no screen shown: it tells the server the inventory is open, clicks, and
 * closes it again once there is nothing left to do.
 */
public class InvManager extends Module {

    private static final int ARMOR_START = 5;
    private static final int MAIN_START = 9;
    private static final int HOTBAR_START = 36;
    private static final int END = 45;

    private static final int SHIFT = 1;
    private static final int SWAP = 2;
    private static final int DROP = 4;

    private final NumberSetting delay = add(new NumberSetting("Delay ms", 150, 0, 500, 10));
    private final BooleanSetting silent = add(new BooleanSetting("Silent", false));
    private final BooleanSetting stillOnly = add(new BooleanSetting("Silent only still", false));
    private final BooleanSetting openOnly = add(new BooleanSetting("Inv open only", true));
    private final BooleanSetting armor = add(new BooleanSetting("Auto armor", true));
    private final BooleanSetting drop = add(new BooleanSetting("Drop junk", true));
    /** Surplus goes a stack at a time, so a little over a limit may be kept. */
    private final BooleanSetting wholeStacks = add(new BooleanSetting("Drop whole stacks", true));
    /** Blocks of all kinds together; 0 means no limit. */
    private final NumberSetting maxBlocks;
    // Declared in order of priority: if two share a slot number, the earlier one gets it.
    private final List<Sort> sorts = new ArrayList<Sort>();

    private long lastClick;
    /** Whether the server has been told the inventory is open, with no screen shown. */
    private boolean opened;

    public InvManager() {
        super("InvManager", Category.PLAYER);
        add(new ActionSetting("Item list", "open", new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new ItemListGui());
            }
        }));
        maxBlocks = add(new NumberSetting("Max blocks", 0, 0, 640, 32));
        gear("Sword slot", 1, ItemSword.class);
        stacks("Block slot", 9, new Match() {
            public boolean test(ItemStack stack) {
                return stack.getItem() instanceof ItemBlock
                        && ((ItemBlock) stack.getItem()).getBlock().isFullCube();
            }
        });
        items("Gapple slot", Items.golden_apple);
        gear("Pickaxe slot", 0, ItemPickaxe.class);
        gear("Axe slot", 0, ItemAxe.class);
        gear("Shovel slot", 0, ItemSpade.class);
        gear("Bow slot", 0, ItemBow.class);
        gear("Rod slot", 0, ItemFishingRod.class);
        items("Pearl slot", Items.ender_pearl);
        items("Fireball slot", Items.fire_charge);
        stacks("Food slot", 0, new Match() {
            public boolean test(ItemStack stack) {
                return stack.getItem() instanceof ItemFood && stack.getItem() != Items.golden_apple
                        && !InvUtil.isTrash(stack);
            }
        });
        items("Snowball slot", Items.snowball, Items.egg);
        items("Water slot", Items.water_bucket);
    }

    private void gear(String name, int slot, final Class<? extends Item> type) {
        sort(name, slot, true, new Match() {
            public boolean test(ItemStack stack) {
                return type.isInstance(stack.getItem());
            }
        });
    }

    private void items(String name, final Item... wanted) {
        stacks(name, 0, new Match() {
            public boolean test(ItemStack stack) {
                return Arrays.asList(wanted).contains(stack.getItem());
            }
        });
    }

    private void stacks(String name, int slot, Match match) {
        sort(name, slot, false, match);
    }

    private void sort(String name, int slot, boolean ranked, Match match) {
        sorts.add(new Sort(add(new NumberSetting(name, slot, 0, 9, 1)), ranked, match));
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.thePlayer.capabilities.isCreativeMode) {
            return;
        }
        boolean open = mc.currentScreen instanceof GuiInventory;
        if (open) {
            // The real inventory has taken over, and closing it tells the server itself.
            opened = false;
        } else if (silent.get() ? mc.currentScreen != null || busy() : openOnly.get() || mc.currentScreen != null) {
            close();
            return;
        }
        // Another container is open (a silently opened chest), or the player is holding an item.
        if (mc.thePlayer.openContainer != mc.thePlayer.inventoryContainer
                || mc.thePlayer.inventory.getItemStack() != null) {
            close();
            return;
        }
        if (System.currentTimeMillis() - lastClick < delay.get()) {
            return;
        }
        if (armor.get() && equip() || arrange() || drop.get() && clean()) {
            lastClick = System.currentTimeMillis();
        } else {
            close();
        }
    }

    /** Times when an open inventory would clash with what you're doing. */
    private boolean busy() {
        ModuleManager modules = RewoundClient.INSTANCE.getModules();
        return mc.thePlayer.isUsingItem() || mc.gameSettings.keyBindAttack.isKeyDown()
                || mc.gameSettings.keyBindUseItem.isKeyDown()
                || modules.get(KillAura.class).getTarget() != null
                || modules.get(Scaffold.class).isEnabled()
                || stillOnly.get() && (MoveUtil.isMoving(mc.thePlayer) || !mc.thePlayer.onGround);
    }

    private void close() {
        if (!opened) {
            return;
        }
        opened = false;
        // The server closes whatever is open, so say nothing if a chest has appeared since.
        if (mc.thePlayer != null && mc.getNetHandler() != null
                && mc.thePlayer.openContainer == mc.thePlayer.inventoryContainer) {
            mc.getNetHandler().addToSendQueue(
                    new C0DPacketCloseWindow(mc.thePlayer.inventoryContainer.windowId));
        }
    }

    @Override
    protected void onDisable() {
        close();
    }

    private ItemStack stack(int slot) {
        return mc.thePlayer.inventoryContainer.getSlot(slot).getStack();
    }

    private void click(int slot, int button, int type) {
        if (!opened && !(mc.currentScreen instanceof GuiInventory)) {
            // Without Silent, clicking with no screen up sends nothing extra.
            if (silent.get()) {
                mc.getNetHandler().addToSendQueue(new C16PacketClientStatus(
                        C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
                opened = true;
            }
        }
        mc.playerController.windowClick(mc.thePlayer.inventoryContainer.windowId, slot, button, type, mc.thePlayer);
    }

    /** The slot holding the best item of a kind, or -1. */
    private int best(String kind, int preferred) {
        int best = -1;
        double score = -1.0;
        for (int slot = ARMOR_START; slot < END; slot++) {
            ItemStack stack = stack(slot);
            if (stack == null || !kind.equals(InvUtil.kind(stack)) || InvUtil.isTrash(stack)) {
                continue;
            }
            double value = InvUtil.score(stack);
            if (value > score || value == score && slot == preferred) {
                best = slot;
                score = value;
            }
        }
        return best;
    }

    private boolean equip() {
        for (int type = 0; type < 4; type++) {
            int worn = ARMOR_START + type;
            int best = best("armor" + type, worn);
            if (best < 0 || best == worn) {
                continue;
            }
            if (stack(worn) == null) {
                click(best, 0, SHIFT);
            } else if (mc.thePlayer.inventory.getFirstEmptyStack() >= 0) {
                click(worn, 0, SHIFT);
            } else if (drop.get()) {
                click(worn, 1, DROP);
            } else {
                continue;
            }
            return true;
        }
        return false;
    }

    /** Moves one item to the hotbar slot chosen for it. */
    private boolean arrange() {
        boolean[] claimed = new boolean[10];
        for (Sort sort : sorts) {
            int wanted = (int) sort.slot.get();
            if (wanted == 0 || claimed[wanted]) {
                continue;
            }
            claimed[wanted] = true;
            int target = HOTBAR_START + wanted - 1;
            // Stacks only need topping up once the slot has none; gear should be the best one.
            if (!sort.ranked && stack(target) != null && sort.match.test(stack(target))
                    && !InvUtil.isTrash(stack(target))) {
                continue;
            }
            int found = -1;
            double value = -1.0;
            for (int slot = MAIN_START; slot < END; slot++) {
                ItemStack stack = stack(slot);
                if (stack == null || !sort.match.test(stack) || InvUtil.isTrash(stack)) {
                    continue;
                }
                double score = sort.ranked ? InvUtil.score(stack) : stack.stackSize;
                if (score > value || score == value && slot == target) {
                    found = slot;
                    value = score;
                }
            }
            if (found >= 0 && found != target) {
                click(found, wanted - 1, SWAP);
                return true;
            }
        }
        return false;
    }

    /** Throws out one piece of junk, outclassed gear or surplus. Renamed items are left alone. */
    private boolean clean() {
        for (int slot = MAIN_START; slot < END; slot++) {
            final ItemStack stack = stack(slot);
            if (stack == null || stack.hasDisplayName()) {
                continue;
            }
            String kind = InvUtil.kind(stack);
            if (InvUtil.isTrash(stack)
                    || kind != null && !ItemRules.isSet(stack) && best(kind, slot) != slot) {
                click(slot, 1, DROP);
                return true;
            }
            int limit = ItemRules.limit(stack);
            if (limit > 0 && trim(limit, new Match() {
                public boolean test(ItemStack other) {
                    return ItemRules.key(other).equals(ItemRules.key(stack));
                }
            })) {
                return true;
            }
        }
        return maxBlocks.get() > 0 && trim((int) maxBlocks.get(), new Match() {
            public boolean test(ItemStack other) {
                return isBlock(other);
            }
        });
    }

    /**
     * If more than the limit match, drops the smallest stack, as long as the limit is still met.
     * Otherwise, only without "Drop whole stacks", it thins that stack one item at a time.
     */
    private boolean trim(int limit, Match match) {
        int total = 0;
        int smallest = -1;
        for (int slot = MAIN_START; slot < END; slot++) {
            ItemStack stack = stack(slot);
            if (stack == null || stack.hasDisplayName() || !match.test(stack)) {
                continue;
            }
            total += stack.stackSize;
            // Ties go to the main inventory, so the hotbar is emptied last.
            if (smallest < 0 || stack.stackSize < stack(smallest).stackSize) {
                smallest = slot;
            }
        }
        if (total <= limit) {
            return false;
        }
        boolean whole = total - stack(smallest).stackSize >= limit;
        if (!whole && wholeStacks.get()) {
            return false;
        }
        click(smallest, whole ? 1 : 0, DROP);
        return true;
    }

    private static boolean isBlock(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemBlock
                && ((ItemBlock) stack.getItem()).getBlock().isFullCube();
    }

    private interface Match {
        boolean test(ItemStack stack);
    }

    private static final class Sort {
        private final NumberSetting slot;
        private final boolean ranked;
        private final Match match;

        private Sort(NumberSetting slot, boolean ranked, Match match) {
            this.slot = slot;
            this.ranked = ranked;
            this.match = match;
        }
    }
}
