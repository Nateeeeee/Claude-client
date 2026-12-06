package com.rewoundclient.module.player;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.ChestPreview;
import com.rewoundclient.util.InvUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Empties chests into your inventory, one stack per delay. Silent mode never shows the chest
 * screen, so you can keep moving: its contents float above it while they are taken.
 */
public class ChestStealer extends Module {

    /** How long the preview stays after the chest has been closed. */
    private static final long LINGER = 600L;

    private final ModeSetting mode = add(new ModeSetting("Mode", "Normal", "Silent"));
    private final NumberSetting delay = add(new NumberSetting("Delay ms", 100, 0, 500, 10));
    private final BooleanSetting skipJunk = add(new BooleanSetting("Skip junk", true));
    private final BooleanSetting close = add(new BooleanSetting("Auto close", true));
    private final BooleanSetting checkName = add(new BooleanSetting("Chests only", true));

    private final ChestPreview preview = new ChestPreview();

    private int window = -1;
    private long lastClick;

    /** The chest open without a screen, or null. */
    private ContainerChest silent;
    private ContainerChest shown;
    private long shownUntil;
    private Vec3 anchor;
    private BlockPos clicked;
    private long clickedAt;

    public ChestStealer() {
        super("ChestStealer", Category.PLAYER);
    }

    /** Remembers which chest was used, to know where to float the preview. */
    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || !event.world.isRemote) {
            return;
        }
        Block block = event.world.getBlockState(event.pos).getBlock();
        if (block instanceof BlockChest || block instanceof BlockEnderChest) {
            clicked = event.pos;
            clickedAt = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (mc.thePlayer == null || !(event.gui instanceof GuiContainer)) {
            return;
        }
        if ("Silent".equals(mode.get()) && event.gui instanceof GuiChest) {
            ContainerChest chest = (ContainerChest) ((GuiChest) event.gui).inventorySlots;
            if (wanted(chest)) {
                // The screen would normally do this. The game then gives it the server's window id.
                mc.thePlayer.openContainer = chest;
                event.setCanceled(true);
                silent = chest;
                shown = chest;
                window = -1;
                anchor = System.currentTimeMillis() - clickedAt < 3000L ? above(clicked) : null;
                return;
            }
        }
        // Another inventory is about to take over: finish with the hidden chest first.
        closeSilent();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.thePlayer == null) {
            silent = null;
            shown = null;
            return;
        }
        // The server closed it, or we changed world.
        if (silent != null && mc.thePlayer.openContainer != silent) {
            silent = null;
            shownUntil = System.currentTimeMillis() + LINGER;
        }
        if (!(mc.thePlayer.openContainer instanceof ContainerChest)
                || silent == null && mc.currentScreen == null) {
            window = -1;
            return;
        }
        ContainerChest chest = (ContainerChest) mc.thePlayer.openContainer;
        if (!wanted(chest)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (window != chest.windowId) {
            // Give the contents a moment to arrive.
            window = chest.windowId;
            lastClick = now + 100L;
            return;
        }
        if (now - lastClick < delay.get()) {
            return;
        }
        int size = chest.getLowerChestInventory().getSizeInventory();
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = chest.getSlot(slot).getStack();
            if (stack == null || !fits(stack)
                    || skipJunk.get() && InvUtil.isUseless(stack, InvUtil.owned(mc.thePlayer))) {
                continue;
            }
            mc.playerController.windowClick(chest.windowId, slot, 0, 1, mc.thePlayer);
            lastClick = now;
            return;
        }
        if (now - lastClick >= 100L) {
            if (silent != null) {
                // With no screen there is nothing to close by hand, so always close.
                closeSilent();
            } else if (close.get()) {
                mc.thePlayer.closeScreen();
            }
        }
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent event) {
        if (previewing()) {
            preview.project(anchor);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type == RenderGameOverlayEvent.ElementType.TEXT && previewing()) {
            preview.draw(shown);
        }
    }

    private boolean previewing() {
        return mc.thePlayer != null && shown != null
                && (silent != null || System.currentTimeMillis() < shownUntil);
    }

    /** Closes the hidden chest without touching whatever screen is up. */
    private void closeSilent() {
        if (silent == null) {
            return;
        }
        if (mc.thePlayer != null && mc.thePlayer.openContainer == silent) {
            mc.getNetHandler().addToSendQueue(new C0DPacketCloseWindow(silent.windowId));
            mc.thePlayer.openContainer = mc.thePlayer.inventoryContainer;
        }
        silent = null;
        shownUntil = System.currentTimeMillis() + LINGER;
    }

    @Override
    protected void onDisable() {
        closeSilent();
        shown = null;
        window = -1;
    }

    /** Just over the top of a chest, centred over both halves of a double one. */
    private Vec3 above(BlockPos pos) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        if (block instanceof BlockChest) {
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                if (mc.theWorld.getBlockState(pos.offset(side)).getBlock() == block) {
                    x += side.getFrontOffsetX() * 0.5;
                    z += side.getFrontOffsetZ() * 0.5;
                    break;
                }
            }
        }
        return new Vec3(x, pos.getY() + 1.2, z);
    }

    /** Shops and server menus are chests too, but under other names. */
    private boolean wanted(ContainerChest chest) {
        if (!checkName.get()) {
            return true;
        }
        String name = chest.getLowerChestInventory().getDisplayName().getUnformattedText();
        return name.equals(I18n.format("container.chest")) || name.equals(I18n.format("container.chestDouble"))
                || name.equals(I18n.format("container.enderchest"));
    }

    private boolean fits(ItemStack stack) {
        if (mc.thePlayer.inventory.getFirstEmptyStack() >= 0) {
            return true;
        }
        for (ItemStack held : mc.thePlayer.inventory.mainInventory) {
            if (held != null && held.stackSize < held.getMaxStackSize() && held.isItemEqual(stack)
                    && ItemStack.areItemStackTagsEqual(held, stack)) {
                return true;
            }
        }
        return false;
    }
}
