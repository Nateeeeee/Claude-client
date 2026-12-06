package com.rewoundclient.gui;

import java.util.HashMap;
import java.util.Map;

/** The line under each module's name in the click GUI. */
final class Descriptions {

    private static final Map<String, String> TEXT = new HashMap<String, String>();

    private Descriptions() {
    }

    static String of(String module) {
        String text = TEXT.get(module);
        return text == null ? "" : text;
    }

    private static void put(String module, String text) {
        TEXT.put(module, text);
    }

    static {
        put("AntiFireball", "Knocks incoming fireballs back");
        put("AntiBot", "Stops other modules targeting server bots");
        put("Criticals", "Makes your attacks land as critical hits");
        put("KeepSprint", "Keeps you sprinting when you attack");
        put("KillAura", "Attacks players around you");
        put("TargetStrafe", "Circles around the KillAura target");
        put("Velocity", "Scales the knockback you take");
        put("AntiVoid", "Saves you from falling into the void");
        put("Fly", "Lets you fly");
        put("GuiMove", "Walk and jump while a menu is open");
        put("LongJump", "Uses a fireball to launch you far");
        put("NoSlow", "No slowdown while using items");
        put("Speed", "Move faster, hopping or on the ground");
        put("Sprint", "Always sprints");
        put("Step", "Walks up blocks without jumping");
        put("Strafe", "Changes direction instantly");
        put("BedNuker", "Breaks nearby beds");
        put("ChestStealer", "Takes everything out of chests");
        put("InvManager", "Sorts your inventory and wears the best gear");
        put("NoFall", "Prevents fall damage");
        put("Scaffold", "Places blocks under you");
        put("Ambience", "Changes the time of day on your screen");
        put("ArmorHUD", "Shows your armour and its durability");
        put("BlockOverlay", "Highlights the block you look at");
        put("Cape", "An animated cape, seen in third person");
        put("Chams", "Shows player models through walls");
        put("ChinaHat", "Puts a cone hat on your head");
        put("ClickGUI", "Opens this menu");
        put("Crosshair", "A custom crosshair");
        put("DamageNumbers", "Floating numbers when health changes");
        put("ESP", "Marks players through walls");
        put("Fullbright", "Lights up the dark");
        put("HUD", "Watermark, module list and theme");
        put("ItemESP", "Marks dropped resources and counts them");
        put("JumpCircles", "Rings spread where you jump");
        put("KeySounds", "A clean sound for every key you press");
        put("Keystrokes", "Shows your keys and clicks per second");
        put("NameTags", "Bigger name tags with health and items");
        put("NoHurtCam", "No screen tilt when you are hit");
        put("Notifications", "Pop-ups when modules are toggled");
        put("Phase", "Gets you through walls, floors and ceilings");
        put("Blink", "Holds packets back, then releases them at once");
        put("Animations", "Changes your swing and block animations");
        put("AutoHeal", "Uses heads, apples or soup at low health");
        put("Cosmetics", "Wings, halo, ears, bandana and a pet");
        put("BedESP", "Beds through walls and their defences");
        put("FreeLook", "Look around without turning");
        put("AutoClicker", "Clicks while you hold attack");
        put("Timer", "Changes the speed of your game");
        put("NoWeb", "Cobwebs don't slow you");
        put("Jesus", "Walk on water and lava");
        put("Freecam", "Fly the camera while your body stays");
        put("AutoTool", "Picks the best tool while mining");
        put("FastPlace", "Places blocks faster");
        put("SpeedMine", "Breaks blocks faster");
        put("Radar", "A map of nearby players");
        put("Arrows", "Points at players off to the sides");
        put("PotionHUD", "Lists your potion effects");
        put("Reminders", "Shows chosen modules as on or off");
        put("StorageESP", "Marks chests and beds");
        put("TargetHUD", "Details about who you are fighting");
        put("Tracers", "Lines pointing to players");
        put("Trails", "Leaves a line behind you");
        put("Trajectories", "Shows where projectiles will land");
    }
}
