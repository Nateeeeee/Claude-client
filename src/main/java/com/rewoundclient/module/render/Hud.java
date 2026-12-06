package com.rewoundclient.module.render;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.gui.Shapes;
import com.rewoundclient.gui.SmoothFont;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.Setting;
import com.rewoundclient.util.Logo;
import com.rewoundclient.util.Theme;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Watermark in the top left, the list of enabled modules in the top right, and the theme. */
public class Hud extends Module {

    private static final int LINE = 11;

    private final ModuleManager modules;
    private final ModeSetting style = add(new ModeSetting("Style", "Normal", "Rise", "Exhibition"));
    private final SmoothFont title = new SmoothFont(18);
    private final SmoothFont text = new SmoothFont(9);
    private final ModeSetting theme = add(new ModeSetting("Color theme", Theme.NAMES));
    private final BooleanSetting watermark = add(new BooleanSetting("Watermark", true));
    private final BooleanSetting stats = add(new BooleanSetting("FPS and ping", true));
    private final BooleanSetting position = add(new BooleanSetting("Coords and speed", true));
    private final BooleanSetting moduleList = add(new BooleanSetting("Module list", true));
    private final BooleanSetting info = add(new BooleanSetting("List info", true));
    private final BooleanSetting background = add(new BooleanSetting("List background", true));
    private final BooleanSetting sideBar = add(new BooleanSetting("List side bar", true));

    private final BooleanSetting rotations = add(new BooleanSetting("Show rotate", true));

    /** How far each row has slid in, from 0 to 1. */
    private final Map<Module, Float> slide = new HashMap<Module, Float>();
    private long lastFrame;

    public boolean showsRotations() {
        return isEnabled() && rotations.get();
    }

    public String theme() {
        return theme.get();
    }

    public void setTheme(String name) {
        theme.set(name);
    }

    public Hud(ModuleManager modules) {
        super("HUD", Category.RENDER);
        this.modules = modules;
    }

    /** The settings picked for the list, in grey after the module's name. */
    private static String suffix(Module module) {
        StringBuilder text = new StringBuilder();
        boolean lastShort = false;
        for (Setting setting : module.getSettings()) {
            String part = setting.isListed() && setting.isVisible() ? setting.info() : null;
            if (part != null) {
                text.append(text.length() == 0 ? " \u00a77" : lastShort && setting.isShort() ? " " : ", ")
                        .append(part);
                lastShort = setting.isShort();
            }
        }
        return text.toString();
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) {
            return;
        }
        FontRenderer font = mc.fontRendererObj;
        if ("Rise".equals(style.get())) {
            drawRise();
            return;
        }
        boolean exhibition = "Exhibition".equals(style.get());
        int y = 4;
        if (watermark.get() && exhibition) {
            String first = RewoundClient.NAME.substring(0, 1);
            font.drawStringWithShadow(first, 3, y, 0xFF000000 | Theme.color(0));
            font.drawStringWithShadow(RewoundClient.NAME.substring(1) + " \u00a77[\u00a7f1.8.9\u00a77] [\u00a7f"
                    + Minecraft.getDebugFPS() + " FPS\u00a77] [\u00a7f" + ping() + "ms\u00a77]",
                    3 + font.getStringWidth(first), y, 0xFFFFFFFF);
            y += LINE;
        } else if (watermark.get()) {
            Logo.draw(8, y + 4, 5, Logo.ORANGE);
            int x = 16;
            String name = RewoundClient.NAME + " " + RewoundClient.VERSION;
            for (int i = 0; i < name.length(); i++) {
                String letter = name.substring(i, i + 1);
                font.drawStringWithShadow(letter, x, y, 0xFF000000 | Theme.color(i / 2));
                x += font.getStringWidth(letter);
            }
            y += LINE;
        }
        if (stats.get() && !(exhibition && watermark.get())) {
            font.drawStringWithShadow("FPS \u00a7f" + Minecraft.getDebugFPS() + "  \u00a7rPing \u00a7f"
                    + ping(), 4, y, 0xFF000000 | Theme.color(4));
            y += LINE;
        }
        if (position.get()) {
            double speed = Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX,
                    mc.thePlayer.posZ - mc.thePlayer.prevPosZ) * 20.0;
            font.drawStringWithShadow(String.format("XYZ \u00a7f%.0f %.0f %.0f  \u00a7rBPS \u00a7f%.1f",
                    mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, speed), 4, y, 0xFF000000 | Theme.color(6));
        }
        if (moduleList.get()) {
            drawList(font);
        }
    }

    private int ping() {
        NetworkPlayerInfo me = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        return me == null ? 0 : me.getResponseTime();
    }

    /** Moves each row's slide along, and returns the modules with something to draw. */
    private List<Module> rows() {
        long now = System.currentTimeMillis();
        float step = Math.min(1.0F, (now - lastFrame) / 150.0F);
        lastFrame = now;
        List<Module> shown = new ArrayList<Module>();
        for (Module module : modules.all()) {
            boolean on = module.isEnabled() && module != this && !module.isHidden();
            Float before = slide.get(module);
            float amount = before == null ? 0.0F : before;
            amount = on ? Math.min(1.0F, amount + step) : Math.max(0.0F, amount - step);
            slide.put(module, amount);
            if (amount > 0.0F) {
                shown.add(module);
            }
        }
        return shown;
    }

    private void drawList(final FontRenderer font) {
        final Map<Module, String> rows = new HashMap<Module, String>();
        List<Module> shown = rows();
        for (Module module : shown) {
            rows.put(module, module.getName() + (info.get() ? suffix(module) : ""));
        }
        // Longest row first.
        Collections.sort(shown, new Comparator<Module>() {
            @Override
            public int compare(Module a, Module b) {
                return font.getStringWidth(rows.get(b)) - font.getStringWidth(rows.get(a));
            }
        });
        boolean exhibition = "Exhibition".equals(style.get());
        int right = new ScaledResolution(mc).getScaledWidth() - (!exhibition && sideBar.get() ? 2 : 0);
        int y = exhibition ? 0 : 2;
        int index = 0;
        int lastX = right;
        for (Module module : shown) {
            String row = rows.get(module);
            int width = font.getStringWidth(row) + (exhibition ? 4 : 6);
            int x = right - (int) (width * slide.get(module));
            int accent = 0xFF000000 | Theme.color(index++);
            if (background.get()) {
                Gui.drawRect(x, y, x + width, y + LINE, exhibition ? 0xA0101010 : 0x80000000);
            }
            if (sideBar.get() && exhibition) {
                // A line that steps down the left edge of the list.
                Gui.drawRect(x - 1, y, x, y + LINE, accent);
                if (lastX != right) {
                    Gui.drawRect(lastX - 1, y, x, y + 1, accent);
                }
            } else if (sideBar.get()) {
                Gui.drawRect(right, y, right + 2, y + LINE, accent);
            }
            lastX = x;
            font.drawStringWithShadow(row, x + (exhibition ? 2 : 3), y + 2, accent);
            y += LINE;
        }
        if (exhibition && sideBar.get() && lastX != right) {
            Gui.drawRect(lastX - 1, y, right, y + 1, 0xFF000000 | Theme.color(index));
        }
    }

    private static void shadowed(SmoothFont font, String line, float x, float y, int argb) {
        font.draw(line, x + 0.5F, y + 0.5F, 0xA0000000);
        font.draw(line, x, y, argb);
    }

    /** Large smooth watermark, floating rounded rows, and the numbers in the bottom left. */
    private void drawRise() {
        ScaledResolution screen = new ScaledResolution(mc);
        if (watermark.get()) {
            float x = 6;
            String name = "Claude";
            for (int i = 0; i < name.length(); i++) {
                String letter = name.substring(i, i + 1);
                shadowed(title, letter, x, 3, 0xFF000000 | Theme.color(i));
                x += title.width(letter);
            }
            shadowed(text, RewoundClient.VERSION, x + 2, 5, 0xFFB0B0B0);
        }
        float bottom = screen.getScaledHeight() - 13;
        if (position.get()) {
            double speed = Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX,
                    mc.thePlayer.posZ - mc.thePlayer.prevPosZ) * 20.0;
            shadowed(text, String.format("XYZ %.0f %.0f %.0f   BPS %.1f", mc.thePlayer.posX, mc.thePlayer.posY,
                    mc.thePlayer.posZ, speed), 4, bottom, 0xFFFFFFFF);
            bottom -= 11;
        }
        if (stats.get()) {
            shadowed(text, "FPS " + Minecraft.getDebugFPS() + "   Ping " + ping(), 4, bottom, 0xFFFFFFFF);
        }
        if (!moduleList.get()) {
            return;
        }
        final Map<Module, String> tails = new HashMap<Module, String>();
        final Map<Module, Float> widths = new HashMap<Module, Float>();
        List<Module> shown = rows();
        for (Module module : shown) {
            String tail = info.get() ? suffix(module).replace("\u00a77", "") : "";
            tails.put(module, tail);
            widths.put(module, text.width(module.getName()) + text.width(tail));
        }
        Collections.sort(shown, new Comparator<Module>() {
            @Override
            public int compare(Module a, Module b) {
                return Float.compare(widths.get(b), widths.get(a));
            }
        });
        float right = screen.getScaledWidth() - 5;
        float y = 5;
        int index = 0;
        for (Module module : shown) {
            float width = widths.get(module) + 10;
            float x = right - width * slide.get(module);
            int accent = 0xFF000000 | Theme.color(index++);
            if (background.get()) {
                Shapes.rounded(x, y, width, 12, 3, 0x70000000);
            }
            if (sideBar.get()) {
                Shapes.rounded(x + width - 1.5F, y + 2, 1.5F, 8, 0.7F, accent);
            }
            shadowed(text, module.getName(), x + 4, y + 0.5F, accent);
            shadowed(text, tails.get(module), x + 4 + text.width(module.getName()), y + 0.5F, 0xFFAAAAAA);
            y += 13;
        }
    }
}
