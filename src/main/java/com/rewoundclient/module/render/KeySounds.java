package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.ClickSounds;
import com.rewoundclient.util.KeyNames;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** A sound for every key you press, using Mechvibes keyboard recordings or simple tones. */
public class KeySounds extends Module {

    private static final String[] NAMES = {"Cherry Blue", "Cherry Brown", "Cherry Red", "Cherry Black", "Topre",
            "Oreo", "Crystal", "Thock", "Click", "Pop", "Soft"};
    /** Pack folders for the first of the names; the rest are tones. */
    private static final String[] PACKS = {"cherrymx-blue-pbt", "cherrymx-brown-pbt", "cherrymx-red-abs",
            "cherrymx-black-pbt", "topre-purple-hybrid-pbt", "eg-oreo", "eg-crystal-purple"};

    private final ModeSetting pack = add(new ModeSetting("Sound pack", NAMES));
    private final NumberSetting volume = add(new NumberSetting("Volume", 50, 5, 100, 5));
    private final BooleanSetting release = add(new BooleanSetting("Release sound", true));
    private final BooleanSetting mouse = add(new BooleanSetting("Mouse clicks", true));
    private final BooleanSetting menus = add(new BooleanSetting("In menus", true));

    private final ClickSounds sounds = new ClickSounds();

    public KeySounds() {
        super("KeySounds", Category.RENDER);
        pack.setListed(true);
    }

    @Override
    protected void onEnable() {
        // Decoding a pack takes a moment, so do it before the first key.
        sounds.play(chosen(), null, true, 0.0F);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        key();
    }

    @SubscribeEvent
    public void onMenuKey(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (menus.get()) {
            key();
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        if (mouse.get() && event.buttonstate && event.button >= 0) {
            click();
        }
    }

    @SubscribeEvent
    public void onMenuMouse(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (menus.get() && mouse.get() && Mouse.getEventButton() >= 0 && Mouse.getEventButtonState()) {
            click();
        }
    }

    private void key() {
        boolean down = Keyboard.getEventKeyState();
        if (Keyboard.isRepeatEvent() || !down && !release.get()) {
            return;
        }
        sounds.play(chosen(), KeyNames.web(Keyboard.getEventKey()), down, gain());
    }

    /** Keyboard packs have no mouse in them. */
    private void click() {
        sounds.play("Click", "mouse", true, gain() * 0.6F);
    }

    private float gain() {
        return (float) volume.get() / 50.0F;
    }

    private String chosen() {
        for (int i = 0; i < PACKS.length; i++) {
            if (NAMES[i].equals(pack.get())) {
                return PACKS[i];
            }
        }
        return pack.get();
    }
}
