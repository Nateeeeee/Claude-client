package com.rewoundclient.gui;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.render.ClickGuiModule;
import com.rewoundclient.module.render.Hud;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.setting.Setting;
import com.rewoundclient.util.Logo;
import com.rewoundclient.util.Theme;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Rise and Compact are a single window with tabs down the left and module cards on the right;
 * Dropdown is a draggable column per category. Left click a module to toggle it,
 * right click for its settings, middle click to bind a key. Middle click a setting to show it on
 * the module list. Drag the title to move the window.
 */
public class ClickGui extends GuiScreen {

    private static final int SIDE = 108;
    private static final int HEADER = 40;
    private static final int CARD = 34;
    private static final int ROW = 16;

    private static final int COLUMN = 112;
    private static final int HEAD = 20;
    private static final int ENTRY = 15;

    /** Panel, sidebar, card, hovered card, text, soft text, faint text, track. */
    private static final int[] DARK = {0xFF1F1E1D, 0xFF262624, 0xFF2A2927, 0xFF343330,
            0xFFF0EEE6, 0xFFB0ACA2, 0xFF7D7A72, 0xFF45433F};
    private static final int[] MIDNIGHT = {0xFF0E1018, 0xFF141724, 0xFF191D2C, 0xFF23283C,
            0xFFE8ECFF, 0xFFA0A8C8, 0xFF686F8C, 0xFF30364E};
    private static final int[] LIGHT = {0xFFF5F3EE, 0xFFEBE8E0, 0xFFFFFFFF, 0xFFE4E0D6,
            0xFF1F1E1D, 0xFF55524B, 0xFF8A867D, 0xFFCBC6BA};

    private int PANEL;
    private int SIDEBAR;
    private int CARD_BACK;
    private int CARD_HOVER;
    private int TEXT;
    private int SOFT;
    private int FAINT;
    private int TRACK;

    /** Dropdown columns: one per category, then themes. */
    private static final int[] COLUMN_X = {8, 124, 240, 356, 472};
    private static final int[] COLUMN_Y = {8, 8, 8, 8, 8};
    private static final float[] COLUMN_SCROLL = new float[5];
    private static final float[] COLUMN_HEIGHT = new float[5];

    private static final String[] TABS = {"Search", "Combat", "Movement", "Player", "Render", "Themes"};
    private static final int SEARCH = 0;
    private static final int THEMES = 5;

    private static final SmoothFont TITLE = new SmoothFont(20);
    private static final SmoothFont NAME = new SmoothFont(11);
    private static final SmoothFont SMALL = new SmoothFont(8);

    /** All kept between openings. */
    private static final Set<Module> EXPANDED = new HashSet<Module>();
    private static final float[] SCROLL = new float[TABS.length];
    private static int tab = 1;
    private static int moveX;
    private static int moveY;

    private interface Action {
        void click(int button, int mouseX);
    }

    /** Something clickable, remembered from the last frame drawn. */
    private static final class Hit {
        private final float x;
        private final float y;
        private final float width;
        private final float height;
        private final Action action;

        private Hit(float x, float y, float width, float height, Action action) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.action = action;
        }
    }

    private final List<Hit> hits = new ArrayList<Hit>();
    private String query = "";
    private Module binding;
    private NumberSetting sliding;
    private float slideX;
    private float slideWidth;
    private boolean moving;
    private int grabX;
    private int grabY;
    private int dragged = -1;
    private int clickY;
    private boolean dropdown;
    private boolean compact;
    private float shownScroll = SCROLL[tab];
    private long lastFrame;

    private int left;
    private int top;
    private int wide;
    private int high;

    public boolean isTyping() {
        return !dropdown && tab == SEARCH;
    }

    private static ClickGuiModule options() {
        return RewoundClient.INSTANCE.getModules().get(ClickGuiModule.class);
    }

    private void palette() {
        String chosen = options().colors();
        int[] c = "Light".equals(chosen) ? LIGHT : "Midnight".equals(chosen) ? MIDNIGHT : DARK;
        PANEL = c[0];
        SIDEBAR = c[1];
        CARD_BACK = c[2];
        CARD_HOVER = c[3];
        TEXT = c[4];
        SOFT = c[5];
        FAINT = c[6];
        TRACK = c[7];
    }

    private int cardHeight() {
        return compact ? 21 : CARD;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (!Mouse.isButtonDown(0)) {
            sliding = null;
            moving = false;
            dragged = -1;
        }
        palette();
        dropdown = "Dropdown".equals(options().style());
        compact = "Compact".equals(options().style());
        if (dropdown) {
            if (sliding != null) {
                sliding.setFraction((mouseX - slideX) / slideWidth);
            }
            hits.clear();
            drawRect(0, 0, width, height, options().shade());
            drawColumns(mouseX, mouseY);
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }
        wide = Math.min(460, width - 12);
        high = Math.min(300, height - 12);
        if (moving) {
            moveX = mouseX - grabX;
            moveY = mouseY - grabY;
        }
        left = clamp((width - wide) / 2 + moveX, 0, width - wide);
        top = clamp((height - high) / 2 + moveY, 0, height - high);
        if (sliding != null) {
            sliding.setFraction((mouseX - slideX) / slideWidth);
        }
        hits.clear();

        drawRect(0, 0, width, height, options().shade());
        int accent = 0xFF000000 | Theme.color(0);
        for (int i = 7; i > 0; i--) {
            Shapes.rounded(left - i, top - i, wide + i * 2, high + i * 2, 12 + i,
                    0x0C000000 | Theme.color(i));
        }
        Shapes.rounded(left, top, wide, high, 12, PANEL);
        Shapes.rounded(left, top, SIDE, high, 12, SIDEBAR);
        drawRect(left + SIDE - 12, top, left + SIDE, top + high, SIDEBAR);

        Logo.draw(left + 19, top + 20, 9, Logo.ORANGE);
        TITLE.draw("Claude", left + 33, top + 5, TEXT);
        SMALL.draw("Client " + RewoundClient.VERSION, left + 34, top + 27, accent);
        SMALL.draw("Made by " + RewoundClient.AUTHOR, left + 12, top + high - 14, 0xFF000000 | Logo.ORANGE);
        drawTabs(mouseX, mouseY);
        drawHeader();
        drawList(mouseX, mouseY);
        SMALL.draw("Right click: settings    Middle click: bind, or show a setting on the module list",
                left + SIDE + 8, top + high - 12, FAINT);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawTabs(int mouseX, int mouseY) {
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            int x = left + 9;
            int y = top + 48 + i * 23;
            float width = 30 + NAME.width(TABS[i]);
            boolean chosen = tab == i;
            boolean hover = inside(mouseX, mouseY, x, y, SIDE - 18, 19);
            if (chosen) {
                Shapes.rounded(x - 2, y - 2, width + 4, 23, 8, 0x40000000 | Theme.color(0));
                Shapes.rounded(x, y, width, 19, 6, 0xFF000000 | Theme.blend(0, Theme.color(0), 0.5F));
            }
            int ink = chosen || hover ? TEXT : SOFT;
            icon(i, x + 11, y + 9.5F, ink);
            NAME.draw(TABS[i], x + 22, y + 2, ink);
            hits.add(new Hit(x, y, SIDE - 18, 19, (button, mx) -> open(index)));
        }
    }

    private void open(int index) {
        SCROLL[tab] = Math.max(0, SCROLL[tab]);
        tab = index;
        shownScroll = SCROLL[tab];
        binding = null;
        if (tab == SEARCH) {
            // Walking keys held through GuiMove would otherwise stay down.
            KeyBinding.unPressAllKeys();
        }
    }

    private void icon(int index, float x, float y, int ink) {
        switch (index) {
            case 0:
                Shapes.circle(ink, x - 1, y - 1, 3.5F);
                Shapes.line(ink, x + 1.5F, y + 1.5F, x + 4.5F, y + 4.5F);
                break;
            case 1:
                Shapes.line(ink, x - 4, y - 4, x + 4, y + 4);
                Shapes.line(ink, x + 4, y - 4, x - 4, y + 4);
                break;
            case 2:
                Shapes.line(ink, x - 4, y - 4, x, y, x - 4, y + 4);
                Shapes.line(ink, x + 1, y - 4, x + 5, y, x + 1, y + 4);
                break;
            case 3:
                Shapes.circle(ink, x, y - 2.5F, 2.2F);
                Shapes.line(ink, x - 4, y + 4.5F, x - 2, y + 1.5F, x + 2, y + 1.5F, x + 4, y + 4.5F);
                break;
            case 4:
                Shapes.line(ink, x - 5, y, x - 2, y - 3, x + 2, y - 3, x + 5, y, x + 2, y + 3, x - 2, y + 3, x - 5, y);
                Shapes.circle(ink, x, y, 1.2F);
                break;
            default:
                Shapes.circle(ink, x, y, 4.5F);
                Shapes.circle(ink, x - 1.5F, y - 1, 0.8F);
                Shapes.circle(ink, x + 1.8F, y + 1, 0.8F);
                break;
        }
    }

    private void drawHeader() {
        int x = left + SIDE;
        if (tab == SEARCH) {
            boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
            String text = query.isEmpty() ? "Start typing to search..." : query;
            float start = x + (wide - SIDE - NAME.width(text)) / 2;
            NAME.draw(text, start, top + 13, query.isEmpty() ? FAINT : TEXT);
            if (caret) {
                float at = query.isEmpty() ? start - 2 : start + NAME.width(query) + 1;
                drawRect((int) at, top + 14, (int) at + 1, top + 27, TEXT);
            }
        } else {
            NAME.draw(TABS[tab], x + 12, top + 13, TEXT);
        }
    }

    private List<Module> listed() {
        List<Module> result = new ArrayList<Module>();
        if (tab == SEARCH) {
            String wanted = query.toLowerCase().replace(" ", "");
            for (Module module : RewoundClient.INSTANCE.getModules().all()) {
                String about = (module.getName() + Descriptions.of(module.getName())).toLowerCase().replace(" ", "");
                if (about.contains(wanted)) {
                    result.add(module);
                }
            }
        } else {
            result.addAll(RewoundClient.INSTANCE.getModules().in(Category.values()[tab - 1]));
        }
        Collections.sort(result, new Comparator<Module>() {
            @Override
            public int compare(Module a, Module b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        return result;
    }

    private void drawList(int mouseX, int mouseY) {
        final int x = left + SIDE + 8;
        final int y = top + HEADER;
        final int width = wide - SIDE - 18;
        final int height = high - HEADER - 16;

        long now = System.currentTimeMillis();
        shownScroll += (SCROLL[tab] - shownScroll) * Math.min(1.0F, (now - lastFrame) / 60.0F);
        lastFrame = now;

        int scale = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, mc.displayHeight - (y + height) * scale, width * scale + 8 * scale, height * scale);
        boolean over = inside(mouseX, mouseY, x, y, width, height);
        float at = y - shownScroll;
        float total = 0;
        if (tab == THEMES) {
            for (String theme : Theme.NAMES) {
                themeCard(theme, x, at, width, over ? mouseX : -1, mouseY, y, height);
                at += CARD + 5;
                total += CARD + 5;
            }
        } else {
            for (Module module : listed()) {
                float size = card(module, x, at, width, over ? mouseX : -1, mouseY, y, height);
                at += size + 5;
                total += size + 5;
            }
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        SCROLL[tab] = Math.max(0, Math.min(SCROLL[tab], Math.max(0, total - height)));
        if (total > height) {
            float bar = Math.max(16, height * height / total);
            float where = y + (height - bar) * Math.max(0, Math.min(1, shownScroll / (total - height)));
            Shapes.rounded(x + width + 3, where, 2.5F, bar, 1.2F, TRACK);
        }
    }

    /** Adds a click area, cut down to the part of it inside the scrolling list. */
    private void hit(float x, float y, float width, float height, int viewY, int viewHeight, Action action) {
        float from = Math.max(y, viewY);
        float to = Math.min(y + height, viewY + viewHeight);
        if (to > from) {
            hits.add(new Hit(x, from, width, to - from, action));
        }
    }

    private void themeCard(final String theme, int x, float y, int width, int mouseX, int mouseY, int viewY, int viewHeight) {
        final Hud hud = RewoundClient.INSTANCE.getModules().get(Hud.class);
        boolean chosen = theme.equals(hud.theme());
        Shapes.rounded(x, y, width, CARD, 6, inside(mouseX, mouseY, x, y, width, CARD) ? CARD_HOVER : CARD_BACK);
        NAME.draw(theme, x + 10, y + 4, chosen ? 0xFF000000 | Theme.color(theme, 0) : TEXT);
        SMALL.draw(chosen ? "Selected" : "Click to use", x + 10, y + 19, FAINT);
        for (int i = 0; i < 12; i++) {
            Shapes.rounded(x + width - 130 + i * 10, y + 11, 12, 12, 4, 0xFF000000 | Theme.color(theme, i));
        }
        hit(x, y, width, CARD, viewY, viewHeight, (button, mx) -> hud.setTheme(theme));
    }

    /** Draws one module and returns its height. */
    private float card(final Module module, final int x, final float y, final int width, int mouseX, int mouseY,
                       int viewY, int viewHeight) {
        boolean expanded = EXPANDED.contains(module);
        final int card = cardHeight();
        float height = expanded ? card + settingsHeight(module, width) + 5 : card;
        if (y + height < viewY || y > viewY + viewHeight) {
            return height;
        }
        int accent = 0xFF000000 | Theme.color(0);
        Shapes.rounded(x, y, width, height, 6, inside(mouseX, mouseY, x, y, width, card) ? CARD_HOVER : CARD_BACK);
        if (module.isEnabled()) {
            Shapes.rounded(x + 2, y + 5, 2.5F, card - 10, 1.2F, accent);
        }
        NAME.draw(module.getName(), x + 10, y + 3, module.isEnabled() ? accent : TEXT);
        SMALL.draw("(" + module.getCategory().getTitle() + ")", x + 14 + NAME.width(module.getName()), y + 6, FAINT);
        if (!compact) {
            SMALL.draw(Descriptions.of(module.getName()), x + 10, y + 19, module.isEnabled() ? SOFT : FAINT);
        }
        final String key = module.getKey() == Keyboard.KEY_NONE ? "" : Keyboard.getKeyName(module.getKey());
        String tag = module == binding ? "press a key" : key;
        if (!tag.isEmpty()) {
            float tagWidth = SMALL.width(tag) + 10;
            Shapes.rounded(x + width - tagWidth - 8, y + (compact ? 4 : 6), tagWidth, 14, 4, TRACK);
            SMALL.draw(tag, x + width - tagWidth - 3, y + (compact ? 5 : 7), SOFT);
        }
        hit(x, y, width, card, viewY, viewHeight, (button, mx) -> pressed(module, button));
        if (!expanded) {
            return height;
        }
        drawRect(x + 10, (int) (y + card - 2), x + width - 10, (int) (y + card - 1), TRACK);
        settings(module, x, y + card, width, viewY, viewHeight);
        return height;
    }

    private void pressed(Module module, int button) {
        if (button == 0) {
            module.toggle();
        } else if (button == 1) {
            if (!EXPANDED.remove(module)) {
                EXPANDED.add(module);
            }
        } else if (button == 2) {
            binding = module;
        }
    }

    private float settingsHeight(Module module, int width) {
        float total = 3 * ROW;
        for (Setting setting : module.getSettings()) {
            if (!setting.isVisible()) {
                continue;
            }
            total += width < 200 && setting instanceof NumberSetting ? ROW + 6 : ROW;
        }
        return total;
    }

    /** The settings of an opened module. Narrow ones put sliders under their names. */
    private void settings(final Module module, final int x, float top, final int width, int viewY, int viewHeight) {
        final boolean narrow = width < 200;
        final int accent = 0xFF000000 | Theme.color(0);
        final String key = module.getKey() == Keyboard.KEY_NONE ? "" : Keyboard.getKeyName(module.getKey());
        final int inset = narrow ? 6 : 16;
        float row = top;
        for (final Setting setting : module.getSettings()) {
            if (!setting.isVisible()) {
                continue;
            }
            final boolean slider = setting instanceof NumberSetting;
            final float size = narrow && slider ? ROW + 6 : ROW;
            SMALL.draw(setting.getName(), x + inset, row + 2, SOFT);
            if (setting.isListed()) {
                Shapes.rounded(x + (narrow ? 1 : 8), row + 6, 4, 4, 2, 0xFFFFD54F);
            }
            final float track = narrow ? x + inset : x + width - 112;
            final float length = narrow ? width - inset * 2 : 100;
            if (setting instanceof BooleanSetting) {
                toggle(x + width - 32, row + 3, ((BooleanSetting) setting).get(), accent);
            } else if (slider) {
                float done = (float) (length * ((NumberSetting) setting).fraction());
                float line = narrow ? row + 15 : row + 7;
                Shapes.rounded(track, line, length, 3, 1.5F, TRACK);
                Shapes.rounded(track, line, Math.max(3, done), 3, 1.5F, accent);
                Shapes.rounded(track + done - 3.5F, line - 2, 7, 7, 3.5F, TEXT);
                if (narrow) {
                    value(setting.display(), x + width - 6, row + 2, TEXT);
                } else {
                    SMALL.draw(setting.display(), track - 8 - SMALL.width(setting.display()), row + 2, TEXT);
                }
            } else {
                value(setting.display(), x + width - (narrow ? 6 : 12), row + 2, accent);
            }
            hit(x, row, width, size, viewY, viewHeight, (button, mx) -> {
                if (button == 2) {
                    setting.setListed(!setting.isListed());
                } else if (button == 0 && slider) {
                    // Only the slider itself drags, so a stray click can't fling the value.
                    if (mx >= track - 6) {
                        sliding = (NumberSetting) setting;
                        slideX = track;
                        slideWidth = length;
                    }
                } else if (button == 0 || button == 1) {
                    setting.click(button);
                }
            });
            row += size;
        }
        final int edge = narrow ? 26 : 32;
        SMALL.draw("Bind", x + inset, row + 2, SOFT);
        value(module == binding ? "press a key" : key.isEmpty() ? "none" : key, x + width - (narrow ? 6 : 12),
                row + 2, TEXT);
        hit(x, row, width, ROW, viewY, viewHeight, (button, mx) -> binding = module);
        row += ROW;
        SMALL.draw(narrow ? "Reminder" : "Remind at top of screen", x + inset, row + 2, SOFT);
        toggle(x + width - edge, row + 3, module.isReminder(), accent);
        hit(x, row, width, ROW, viewY, viewHeight, (button, mx) -> module.setReminder(!module.isReminder()));
        row += ROW;
        SMALL.draw(narrow ? "In module list" : "Show in module list", x + inset, row + 2, SOFT);
        toggle(x + width - edge, row + 3, !module.isHidden(), accent);
        hit(x, row, width, ROW, viewY, viewHeight, (button, mx) -> module.setHidden(!module.isHidden()));
    }

    private void drawColumns(int mouseX, int mouseY) {
        if (dragged >= 0) {
            COLUMN_X[dragged] = mouseX - grabX;
            COLUMN_Y[dragged] = mouseY - grabY;
        }
        int accent = 0xFF000000 | Theme.color(0);
        int scale = new ScaledResolution(mc).getScaleFactor();
        for (int i = 0; i < COLUMN_X.length; i++) {
            final int index = i;
            boolean themes = i == COLUMN_X.length - 1;
            final int x = clamp(COLUMN_X[i], 0, width - COLUMN);
            final int y = clamp(COLUMN_Y[i], 0, height - HEAD);
            int view = (int) Math.max(0, Math.min(COLUMN_HEIGHT[i], height - y - HEAD - 6));
            Shapes.rounded(x, y, COLUMN, HEAD + view + 4, 6, PANEL);
            drawRect(x, y + HEAD - 2, x + COLUMN, y + HEAD - 1, accent);
            NAME.draw(themes ? "Themes" : TABS[i + 1], x + 8, y + 3, TEXT);
            hits.add(new Hit(x, y, COLUMN, HEAD, (button, mx) -> {
                dragged = index;
                grabX = mx - x;
                grabY = clickY - y;
            }));
            COLUMN_SCROLL[i] = Math.max(0, Math.min(COLUMN_SCROLL[i], COLUMN_HEIGHT[i] - view));
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(x * scale, mc.displayHeight - (y + HEAD + view) * scale, COLUMN * scale, view * scale);
            boolean over = inside(mouseX, mouseY, x, y + HEAD, COLUMN, view);
            float at = y + HEAD - COLUMN_SCROLL[i];
            float total = 0;
            if (themes) {
                final Hud hud = RewoundClient.INSTANCE.getModules().get(Hud.class);
                for (final String theme : Theme.NAMES) {
                    if (over && inside(mouseX, mouseY, x, at, COLUMN, ENTRY)) {
                        drawRect(x, (int) at, x + COLUMN, (int) at + ENTRY, CARD_HOVER);
                    }
                    SMALL.draw(theme, x + 8, at + 2,
                            theme.equals(hud.theme()) ? 0xFF000000 | Theme.color(theme, 0) : SOFT);
                    hit(x, at, COLUMN, ENTRY, y + HEAD, view, (button, mx) -> hud.setTheme(theme));
                    at += ENTRY;
                    total += ENTRY;
                }
            } else {
                List<Module> modules = new ArrayList<Module>(
                        RewoundClient.INSTANCE.getModules().in(Category.values()[i]));
                Collections.sort(modules, new Comparator<Module>() {
                    @Override
                    public int compare(Module a, Module b) {
                        return a.getName().compareToIgnoreCase(b.getName());
                    }
                });
                for (final Module module : modules) {
                    boolean hover = over && inside(mouseX, mouseY, x, at, COLUMN, ENTRY);
                    if (module.isEnabled() || hover) {
                        drawRect(x, (int) at, x + COLUMN, (int) at + ENTRY,
                                module.isEnabled() ? 0xFF000000 | Theme.blend(0, Theme.color(0), 0.5F) : CARD_HOVER);
                    }
                    SMALL.draw(module == binding ? "press a key" : module.getName(), x + 8, at + 2,
                            module.isEnabled() ? 0xFFFFFFFF : SOFT);
                    value(EXPANDED.contains(module) ? "-" : "+", x + COLUMN - 6, at + 2,
                            module.isEnabled() ? 0xFFFFFFFF : FAINT);
                    hit(x, at, COLUMN, ENTRY, y + HEAD, view, (button, mx) -> pressed(module, button));
                    at += ENTRY;
                    total += ENTRY;
                    if (EXPANDED.contains(module)) {
                        float size = settingsHeight(module, COLUMN);
                        drawRect(x, (int) at, x + COLUMN, (int) (at + size), CARD_BACK);
                        settings(module, x, at, COLUMN, y + HEAD, view);
                        at += size;
                        total += size;
                    }
                }
            }
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            COLUMN_HEIGHT[i] = total;
        }
    }

    private void value(String text, float right, float y, int color) {
        SMALL.draw(text, right - SMALL.width(text), y, color);
    }

    private void toggle(float x, float y, boolean on, int accent) {
        Shapes.rounded(x, y, 20, 10, 5, on ? accent : TRACK);
        Shapes.rounded(x + (on ? 11 : 1), y + 1, 8, 8, 4, TEXT);
    }

    private static boolean inside(int mouseX, int mouseY, float x, float y, float width, float height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static int clamp(int value, int low, int high) {
        return Math.max(low, Math.min(high, value));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        clickY = mouseY;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (inside(mouseX, mouseY, hit.x, hit.y, hit.width, hit.height)) {
                hit.action.click(button, mouseX);
                return;
            }
        }
        if (!dropdown && button == 0 && inside(mouseX, mouseY, left, top, wide, HEADER)) {
            moving = true;
            grabX = mouseX - (left - (width - wide) / 2);
            grabY = mouseY - (top - (height - high) / 2);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (binding != null) {
            // Escape or Delete clears the bind.
            if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_DELETE) {
                binding.clearKey();
            } else if (keyCode != Keyboard.KEY_NONE) {
                binding.setKey(keyCode);
            }
            binding = null;
            return;
        }
        if (!dropdown && tab == SEARCH) {
            if (keyCode == Keyboard.KEY_BACK) {
                query = isCtrlKeyDown() || query.isEmpty() ? "" : query.substring(0, query.length() - 1);
                SCROLL[SEARCH] = 0;
                return;
            }
            if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && query.length() < 30) {
                query += typedChar;
                SCROLL[SEARCH] = 0;
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && dropdown) {
            int x = Mouse.getEventX() * width / mc.displayWidth;
            for (int i = COLUMN_X.length - 1; i >= 0; i--) {
                int from = clamp(COLUMN_X[i], 0, width - COLUMN);
                if (x >= from && x < from + COLUMN) {
                    COLUMN_SCROLL[i] = Math.max(0, COLUMN_SCROLL[i] + (wheel > 0 ? -30 : 30));
                    break;
                }
            }
        } else if (wheel != 0) {
            SCROLL[tab] = Math.max(0, SCROLL[tab] + (wheel > 0 ? -40 : 40));
        }
    }

    @Override
    public void onGuiClosed() {
        sliding = null;
        dragged = -1;
        RewoundClient.INSTANCE.getConfig().save("default");
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
