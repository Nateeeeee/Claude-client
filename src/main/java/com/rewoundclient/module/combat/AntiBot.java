package com.rewoundclient.module.combat;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.player.Blink;
import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashSet;
import java.util.Set;

/** Filters out the fake players an anticheat spawns, so combat modules ignore them. */
public class AntiBot extends Module {

    private final BooleanSetting tabList = add(new BooleanSetting("Tab check", true));
    private final BooleanSetting ground = add(new BooleanSetting("Ground check", true));
    private final NumberSetting minAge = add(new NumberSetting("Min ticks", 20, 0, 100, 5));

    /** Ids of players that have stood on the ground at least once. */
    private final Set<Integer> grounded = new HashSet<Integer>();

    public AntiBot() {
        super("AntiBot", Category.COMBAT);
    }

    public boolean isBot(Entity entity) {
        // Blink's copy of you is never a target.
        if (RewoundClient.INSTANCE.getModules().get(Blink.class).isFake(entity)
                || RewoundClient.INSTANCE.getModules().get(com.rewoundclient.module.player.Freecam.class).isBody(entity)) {
            return true;
        }
        if (!isEnabled() || !(entity instanceof EntityPlayer)) {
            return false;
        }
        if (entity.ticksExisted < minAge.get()) {
            return true;
        }
        if (tabList.get() && mc.getNetHandler().getPlayerInfo(entity.getUniqueID()) == null) {
            return true;
        }
        return ground.get() && !grounded.contains(entity.getEntityId());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null) {
            return;
        }
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player.onGround) {
                grounded.add(player.getEntityId());
            }
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        grounded.clear();
    }

    @Override
    protected void onDisable() {
        grounded.clear();
    }
}
