package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Pop-ups in the bottom right when a module is switched on or off. */
public class Notifications extends Module {

    private static final int HEIGHT = 20;
    private static final long SLIDE = 200L;

    private final NumberSetting seconds = add(new NumberSetting("Seconds", 2.0, 0.5, 5.0, 0.5));
    private final List<Note> notes = new ArrayList<Note>();

    private static final class Note {
        private final String text;
        private final boolean on;
        private final long start = System.currentTimeMillis();

        private Note(String text, boolean on) {
            this.text = text;
            this.on = on;
        }
    }

    public Notifications() {
        super("Notifications", Category.RENDER);
    }

    public void push(String module, boolean on) {
        if (!isEnabled()) {
            return;
        }
        notes.add(new Note(module + (on ? " enabled" : " disabled"), on));
        if (notes.size() > 6) {
            notes.remove(0);
        }
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) {
            return;
        }
        FontRenderer font = mc.fontRendererObj;
        ScaledResolution screen = new ScaledResolution(mc);
        long now = System.currentTimeMillis();
        long life = (long) (seconds.get() * 1000);
        for (Iterator<Note> it = notes.iterator(); it.hasNext(); ) {
            if (now - it.next().start > life) {
                it.remove();
            }
        }
        int y = screen.getScaledHeight() - 30;
        for (int i = notes.size() - 1; i >= 0; i--) {
            Note note = notes.get(i);
            long age = now - note.start;
            // Slides in from the right, and back out at the end.
            float shown = Math.max(0.0F, Math.min(1.0F, Math.min(age, life - age) / (float) SLIDE));
            int width = font.getStringWidth(note.text) + 14;
            int x = screen.getScaledWidth() - (int) (width * shown);
            y -= HEIGHT + 2;
            Gui.drawRect(x, y, x + width, y + HEIGHT, 0xD0151515);
            Gui.drawRect(x, y, x + 3, y + HEIGHT, note.on ? 0xFF4CAF50 : 0xFFE53935);
            int bar = (int) ((width - 3) * (1.0F - age / (float) life));
            Gui.drawRect(x + 3, y + HEIGHT - 1, x + 3 + bar, y + HEIGHT, note.on ? 0xFF4CAF50 : 0xFFE53935);
            font.drawStringWithShadow(note.text, x + 8, y + 6, 0xFFFFFFFF);
        }
    }

    @Override
    protected void onDisable() {
        notes.clear();
    }
}
