package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import java.util.Iterator;
import java.util.LinkedList;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Shows the keys and mouse buttons you hold, with clicks per second. */
public class Keystrokes extends Module {

    private final NumberSetting x = add(new NumberSetting("X", 4, 0, 600, 2));
    private final NumberSetting y = add(new NumberSetting("Y offset", 0, -200, 200, 2));

    private final LinkedList<Long> left = new LinkedList<Long>();
    private final LinkedList<Long> right = new LinkedList<Long>();

    public Keystrokes() {
        super("Keystrokes", Category.RENDER);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        if (event.buttonstate && (event.button == 0 || event.button == 1)) {
            (event.button == 0 ? left : right).add(System.currentTimeMillis());
        }
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) {
            return;
        }
        int px = (int) x.get();
        int py = new ScaledResolution(mc).getScaledHeight() / 2 - 40 + (int) y.get();
        key(px + 22, py, 20, "W", down(mc.gameSettings.keyBindForward), 0);
        key(px, py + 22, 20, "A", down(mc.gameSettings.keyBindLeft), 1);
        key(px + 22, py + 22, 20, "S", down(mc.gameSettings.keyBindBack), 2);
        key(px + 44, py + 22, 20, "D", down(mc.gameSettings.keyBindRight), 3);
        key(px, py + 44, 31, cps(left) + " L", Mouse.isButtonDown(0), 4);
        key(px + 33, py + 44, 31, cps(right) + " R", Mouse.isButtonDown(1), 5);
        key(px, py + 66, 64, "SPACE", down(mc.gameSettings.keyBindJump), 6);
    }

    private static boolean down(KeyBinding binding) {
        int code = binding.getKeyCode();
        return code > 0 && Keyboard.isKeyDown(code);
    }

    private static int cps(LinkedList<Long> clicks) {
        long old = System.currentTimeMillis() - 1000L;
        for (Iterator<Long> it = clicks.iterator(); it.hasNext(); ) {
            if (it.next() < old) {
                it.remove();
            }
        }
        return clicks.size();
    }

    private void key(int px, int py, int width, String text, boolean pressed, int index) {
        int accent = Theme.color(index);
        Gui.drawRect(px, py, px + width, py + 20, pressed ? 0xD0000000 | accent : 0x90101010);
        mc.fontRendererObj.drawStringWithShadow(text, px + (width - mc.fontRendererObj.getStringWidth(text)) / 2, py + 6,
                pressed ? 0xFFFFFFFF : 0xFF000000 | accent);
    }
}
