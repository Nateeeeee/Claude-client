package com.rewoundclient.module;

import com.rewoundclient.module.combat.AntiBot;
import com.rewoundclient.module.combat.AutoHeal;
import com.rewoundclient.module.combat.AutoClicker;
import com.rewoundclient.module.movement.Timer;
import com.rewoundclient.module.movement.NoWeb;
import com.rewoundclient.module.movement.Jesus;
import com.rewoundclient.module.player.Freecam;
import com.rewoundclient.module.player.AutoTool;
import com.rewoundclient.module.player.FastPlace;
import com.rewoundclient.module.player.SpeedMine;
import com.rewoundclient.module.render.Radar;
import com.rewoundclient.module.render.Arrows;
import com.rewoundclient.module.render.FreeLook;
import com.rewoundclient.module.render.BedEsp;
import com.rewoundclient.module.render.Cosmetics;
import com.rewoundclient.module.combat.AntiFireball;
import com.rewoundclient.module.combat.Criticals;
import com.rewoundclient.module.combat.KeepSprint;
import com.rewoundclient.module.combat.KillAura;
import com.rewoundclient.module.combat.TargetStrafe;
import com.rewoundclient.module.combat.Velocity;
import com.rewoundclient.module.movement.AntiVoid;
import com.rewoundclient.module.movement.Fly;
import com.rewoundclient.module.movement.GuiMove;
import com.rewoundclient.module.movement.LongJump;
import com.rewoundclient.module.movement.NoSlow;
import com.rewoundclient.module.movement.Phase;
import com.rewoundclient.module.movement.Speed;
import com.rewoundclient.module.movement.Sprint;
import com.rewoundclient.module.movement.Step;
import com.rewoundclient.module.movement.Strafe;
import com.rewoundclient.module.player.BedNuker;
import com.rewoundclient.module.player.Blink;
import com.rewoundclient.module.player.ChestStealer;
import com.rewoundclient.module.player.InvManager;
import com.rewoundclient.module.player.NoFall;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.module.render.Chams;
import com.rewoundclient.module.render.Tracers;
import com.rewoundclient.module.render.StorageEsp;
import com.rewoundclient.module.render.Trajectories;
import com.rewoundclient.module.render.TargetHud;
import com.rewoundclient.module.render.DamageNumbers;
import com.rewoundclient.module.render.ChinaHat;
import com.rewoundclient.module.render.JumpCircles;
import com.rewoundclient.module.render.Trails;
import com.rewoundclient.module.render.BlockOverlay;
import com.rewoundclient.module.render.Crosshair;
import com.rewoundclient.module.render.Keystrokes;
import com.rewoundclient.module.render.ArmorHud;
import com.rewoundclient.module.render.PotionHud;
import com.rewoundclient.module.render.Ambience;
import com.rewoundclient.module.render.NoHurtCam;
import com.rewoundclient.module.render.Animations;
import com.rewoundclient.module.render.Cape;
import com.rewoundclient.module.render.KeySounds;
import com.rewoundclient.module.render.ClickGuiModule;
import com.rewoundclient.module.render.Esp;
import com.rewoundclient.module.render.Fullbright;
import com.rewoundclient.module.render.Hud;
import com.rewoundclient.module.render.ItemEsp;
import com.rewoundclient.module.render.NameTags;
import com.rewoundclient.module.render.Notifications;
import com.rewoundclient.module.render.Reminders;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {

    private final List<Module> modules = new ArrayList<Module>();

    public ModuleManager() {
        // New modules get added here.
        modules.add(new KillAura(this));
        modules.add(new AntiFireball());
        modules.add(new TargetStrafe());
        modules.add(new AntiBot());
        modules.add(new AutoHeal());
        modules.add(new AutoClicker());
        modules.add(new Velocity());
        modules.add(new Criticals());
        modules.add(new Speed());
        modules.add(new Fly());
        modules.add(new NoSlow());
        modules.add(new AntiVoid());
        modules.add(new GuiMove());
        modules.add(new Step());
        modules.add(new Phase());
        modules.add(new Blink());
        modules.add(new Timer());
        modules.add(new NoWeb());
        modules.add(new Jesus());
        modules.add(new Freecam());
        modules.add(new AutoTool());
        modules.add(new FastPlace());
        modules.add(new SpeedMine());
        modules.add(new Strafe());
        modules.add(new Scaffold());
        modules.add(new NoFall());
        modules.add(new KeepSprint());
        modules.add(new BedNuker());
        modules.add(new InvManager());
        modules.add(new ChestStealer());
        modules.add(new LongJump());
        modules.add(new Sprint());
        modules.add(new ClickGuiModule());
        modules.add(new Fullbright());
        modules.add(new Esp());
        modules.add(new NameTags());
        modules.add(new ItemEsp());
        modules.add(new Chams());
        modules.add(new Tracers());
        modules.add(new StorageEsp());
        modules.add(new Trajectories());
        modules.add(new TargetHud());
        modules.add(new DamageNumbers());
        modules.add(new ChinaHat());
        modules.add(new JumpCircles());
        modules.add(new Trails());
        modules.add(new BlockOverlay());
        modules.add(new Crosshair());
        modules.add(new Keystrokes());
        modules.add(new ArmorHud());
        modules.add(new PotionHud());
        modules.add(new Ambience());
        modules.add(new NoHurtCam());
        modules.add(new KeySounds());
        modules.add(new Animations());
        modules.add(new Radar());
        modules.add(new Arrows());
        modules.add(new FreeLook());
        modules.add(new BedEsp());
        modules.add(new Cosmetics());
        Cape cape = new Cape();
        modules.add(cape);
        cape.setEnabled(true);

        Notifications notifications = new Notifications();
        modules.add(notifications);
        notifications.setEnabled(true);
        Reminders reminders = new Reminders(this);
        modules.add(reminders);
        reminders.setEnabled(true);
        get(KillAura.class).setReminder(true);
        get(Scaffold.class).setReminder(true);

        Hud hud = new Hud(this);
        modules.add(hud);
        hud.setEnabled(true);
    }

    public List<Module> all() {
        return Collections.unmodifiableList(modules);
    }

    public <T extends Module> T get(Class<T> type) {
        for (Module module : modules) {
            if (type.isInstance(module)) {
                return type.cast(module);
            }
        }
        throw new IllegalArgumentException("Module not registered: " + type.getName());
    }

    public List<Module> in(Category category) {
        List<Module> result = new ArrayList<Module>();
        for (Module module : modules) {
            if (module.getCategory() == category) {
                result.add(module);
            }
        }
        return result;
    }
}
