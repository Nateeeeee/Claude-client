package com.rewoundclient.gui;

import com.rewoundclient.util.ItemRules;
import com.rewoundclient.util.Logo;
import com.rewoundclient.util.Theme;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Every item in the game, with how many of each InvManager and ChestStealer should keep. */
public class ItemListGui extends GuiScreen {

    private static final int ROW = 22;
    private static final int HEADER = 52;
    private static final String[] FILTERS = {"All items", "In my inventory", "Changed"};
    private static final int MOST = 2304;

    private static final int PANEL = 0xFF1F1E1D;
    private static final int CARD = 0xFF2A2927;
    private static final int TRACK = 0xFF45433F;
    private static final int TEXT = 0xFFF0EEE6;
    private static final int FAINT = 0xFF7D7A72;
    private static final int JUNK = 0xFFC0453B;

    private static final SmoothFont TITLE = new SmoothFont(14);
    private static final SmoothFont NAME = new SmoothFont(10);
    private static final SmoothFont SMALL = new SmoothFont(8);

    private static List<ItemStack> everything;
    private static int filter;

    private final List<ItemStack> shown = new ArrayList<ItemStack>();
    private String query = "";
    private float scroll;
    private int left;
    private int top;
    private int wide;
    private int high;

    @Override
    public void initGui() {
        if (everything == null) {
            everything = new ArrayList<ItemStack>();
            for (Object entry : Item.itemRegistry) {
                Item item = (Item) entry;
                if (item.getHasSubtypes()) {
                    List<ItemStack> variants = new ArrayList<ItemStack>();
                    item.getSubItems(item, null, variants);
                    everything.addAll(variants);
                } else {
                    everything.add(new ItemStack(item));
                }
            }
        }
        refresh();
    }

    private void refresh() {
        shown.clear();
        String wanted = query.toLowerCase();
        for (ItemStack stack : everything) {
            if (filter == 1 && !held(stack) || filter == 2 && !ItemRules.isSet(stack)) {
                continue;
            }
            if (wanted.isEmpty() || stack.getDisplayName().toLowerCase().contains(wanted)
                    || ItemRules.key(stack).contains(wanted)) {
                shown.add(stack);
            }
        }
    }

    private boolean held(ItemStack stack) {
        for (ItemStack other : mc.thePlayer.inventory.mainInventory) {
            if (other != null && ItemRules.key(other).equals(ItemRules.key(stack))) {
                return true;
            }
        }
        return false;
    }

    private int listHeight() {
        return high - HEADER - 20;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        wide = Math.min(380, width - 12);
        high = Math.min(300, height - 12);
        left = (width - wide) / 2;
        top = (height - high) / 2;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, shown.size() * ROW - listHeight())));
        int accent = 0xFF000000 | Theme.color(0);

        drawRect(0, 0, width, height, 0x60000000);
        Shapes.rounded(left, top, wide, high, 12, PANEL);
        Logo.draw(left + 15, top + 15, 7, Logo.ORANGE);
        TITLE.draw("Item list", left + 28, top + 5, TEXT);

        Shapes.rounded(left + wide - 168, top + 7, 160, 17, 5, CARD);
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        SMALL.draw(query.isEmpty() ? "Type to search..." : query + (caret ? "_" : ""),
                left + wide - 162, top + 10, query.isEmpty() ? FAINT : TEXT);

        float x = left + 8;
        for (int i = 0; i < FILTERS.length; i++) {
            float w = SMALL.width(FILTERS[i]) + 14;
            Shapes.rounded(x, top + 30, w, 16, 5, filter == i ? 0xFF000000 | Theme.blend(0, Theme.color(0), 0.55F) : CARD);
            SMALL.draw(FILTERS[i], x + 7, top + 32, TEXT);
            x += w + 5;
        }

        int viewTop = top + HEADER;
        int scale = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(left * scale, mc.displayHeight - (viewTop + listHeight()) * scale, wide * scale,
                listHeight() * scale);
        for (int i = (int) scroll / ROW; i < shown.size() && i * ROW - scroll < listHeight(); i++) {
            ItemStack stack = shown.get(i);
            int y = viewTop + i * ROW - (int) scroll;
            int limit = ItemRules.limit(stack);
            Shapes.rounded(left + 8, y, wide - 16, ROW - 2, 5, CARD);
            icon(stack, left + 12, y + 2);
            String name = stack.getDisplayName();
            while (name.length() > 3 && NAME.width(name) > wide - 170) {
                name = name.substring(0, name.length() - 1);
            }
            NAME.draw(name, left + 34, y + 3, limit == 0 ? JUNK : ItemRules.isSet(stack) ? accent : TEXT);

            int right = left + wide - 12;
            button(right - 14, y + 3, 14, "x", ItemRules.isSet(stack) ? TRACK : CARD);
            button(right - 52, y + 3, 34, "Junk", limit == 0 ? JUNK : TRACK);
            button(right - 70, y + 3, 14, "+", TRACK);
            String amount = limit == ItemRules.ALL ? "all" : String.valueOf(limit);
            SMALL.draw(amount, right - 88 - SMALL.width(amount) / 2, y + 4, TEXT);
            button(right - 120, y + 3, 14, "-", TRACK);
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        if (shown.isEmpty()) {
            NAME.draw("Nothing here", left + wide / 2 - NAME.width("Nothing here") / 2, viewTop + 30, FAINT);
        }
        SMALL.draw("- and + change how many to keep (Shift: by one)    x resets    Esc goes back",
                left + 10, top + high - 14, FAINT);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void button(float x, float y, float w, String label, int color) {
        Shapes.rounded(x, y, w, 14, 4, color);
        SMALL.draw(label, x + (w - SMALL.width(label)) / 2, y + 1, TEXT);
    }

    private void icon(ItemStack stack, int x, int y) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) {
            return;
        }
        float x = left + 8;
        for (int i = 0; i < FILTERS.length; i++) {
            float w = SMALL.width(FILTERS[i]) + 14;
            if (mouseX >= x && mouseX < x + w && mouseY >= top + 30 && mouseY < top + 46) {
                filter = i;
                scroll = 0;
                refresh();
                return;
            }
            x += w + 5;
        }
        int viewTop = top + HEADER;
        if (mouseY < viewTop || mouseY >= viewTop + listHeight()) {
            return;
        }
        int index = (mouseY - viewTop + (int) scroll) / ROW;
        if (index < 0 || index >= shown.size()) {
            return;
        }
        ItemStack stack = shown.get(index);
        int from = mouseX - (left + wide - 12);
        int limit = ItemRules.limit(stack);
        int stackSize = stack.getMaxStackSize();
        int step = isShiftKeyDown() ? 1 : Math.max(1, stackSize / 4);
        if (from >= -14 && from < 0) {
            ItemRules.reset(stack);
        } else if (from >= -52 && from < -18) {
            ItemRules.set(stack, limit == 0 ? ItemRules.ALL : 0);
        } else if (from >= -70 && from < -56) {
            if (limit != ItemRules.ALL) {
                ItemRules.set(stack, limit + step > MOST ? ItemRules.ALL : limit + step);
            }
        } else if (from >= -120 && from < -106) {
            // Counting down from "all" starts at one stack.
            ItemRules.set(stack, limit == ItemRules.ALL ? stackSize : Math.max(0, limit - step));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(new ClickGui());
        } else if (keyCode == Keyboard.KEY_BACK) {
            if (!query.isEmpty()) {
                query = isCtrlKeyDown() ? "" : query.substring(0, query.length() - 1);
                scroll = 0;
                refresh();
            }
        } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && query.length() < 24) {
            query += typedChar;
            scroll = 0;
            refresh();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll += wheel > 0 ? -ROW * 3 : ROW * 3;
        }
    }

    @Override
    public void onGuiClosed() {
        ItemRules.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
