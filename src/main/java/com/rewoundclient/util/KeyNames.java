package com.rewoundclient.util;

import org.lwjgl.input.Keyboard;

import java.util.HashMap;
import java.util.Map;

/** Translates the game's key codes into the names Mechvibes packs use. */
public final class KeyNames {

    private static final Map<String, String> SPECIAL = new HashMap<String, String>();

    private KeyNames() {
    }

    static {
        String[][] pairs = {
                {"SPACE", "Space"}, {"RETURN", "Enter"}, {"BACK", "Backspace"}, {"TAB", "Tab"},
                {"ESCAPE", "Escape"}, {"CAPITAL", "CapsLock"}, {"LSHIFT", "ShiftLeft"}, {"RSHIFT", "ShiftRight"},
                {"LCONTROL", "ControlLeft"}, {"RCONTROL", "ControlRight"}, {"LMENU", "AltLeft"},
                {"RMENU", "AltRight"}, {"UP", "ArrowUp"}, {"DOWN", "ArrowDown"}, {"LEFT", "ArrowLeft"},
                {"RIGHT", "ArrowRight"}, {"MINUS", "Minus"}, {"EQUALS", "Equal"}, {"LBRACKET", "BracketLeft"},
                {"RBRACKET", "BracketRight"}, {"SEMICOLON", "Semicolon"}, {"APOSTROPHE", "Quote"},
                {"GRAVE", "Backquote"}, {"BACKSLASH", "Backslash"}, {"COMMA", "Comma"}, {"PERIOD", "Period"},
                {"SLASH", "Slash"}, {"DELETE", "Delete"}, {"INSERT", "Insert"}, {"HOME", "Home"}, {"END", "End"},
                {"PRIOR", "PageUp"}, {"NEXT", "PageDown"}, {"LMETA", "MetaLeft"}};
        for (String[] pair : pairs) {
            SPECIAL.put(pair[0], pair[1]);
        }
    }

    public static String web(int code) {
        String name = Keyboard.getKeyName(code);
        if (name == null) {
            return "KeyA";
        }
        if (name.length() == 1) {
            char c = name.charAt(0);
            if (c >= 'A' && c <= 'Z') {
                return "Key" + name;
            }
            if (c >= '0' && c <= '9') {
                return "Digit" + name;
            }
        }
        if (name.matches("F[0-9]{1,2}")) {
            return name;
        }
        String special = SPECIAL.get(name);
        return special == null ? "KeyA" : special;
    }
}
