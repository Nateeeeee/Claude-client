package com.rewoundclient.module.combat;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.module.movement.LongJump;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.entity.Entity;

/** Scales the knockback the server sends. 0% ignores it, 100% is vanilla. */
public class Velocity extends Module {

    private final NumberSetting horizontal = add(new NumberSetting("Horizontal", 0, 0, 100, 5).shortAs("h"));
    private final NumberSetting vertical = add(new NumberSetting("Vertical", 100, 0, 100, 5).shortAs("v"));

    public Velocity() {
        super("Velocity", Category.COMBAT);
    }

    /** Called in place of Entity.setVelocity for every velocity packet. */
    public void apply(Entity entity, double x, double y, double z) {
        if (!isEnabled() || entity != mc.thePlayer
                || RewoundClient.INSTANCE.getModules().get(LongJump.class).wantsKnockback()) {
            entity.setVelocity(x, y, z);
            return;
        }
        double h = horizontal.get() / 100.0;
        double v = vertical.get() / 100.0;
        // Blend from the current motion, so 0% leaves your movement alone instead of stopping you.
        entity.setVelocity(
                entity.motionX + (x - entity.motionX) * h,
                entity.motionY + (y - entity.motionY) * v,
                entity.motionZ + (z - entity.motionZ) * h);
    }
}
