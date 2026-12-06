package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Draws entity models themselves in front of walls. */
public class Chams extends Module {

    private final BooleanSetting players = add(new BooleanSetting("Players", true));
    private final BooleanSetting mobs = add(new BooleanSetting("Mobs", false));

    public Chams() {
        super("Chams", Category.RENDER);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void before(RenderLivingEvent.Pre event) {
        if (Targets.visible(event.entity, players.get(), mobs.get(), true)) {
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(1.0F, -1100000.0F);
        }
    }

    @SubscribeEvent
    public void after(RenderLivingEvent.Post event) {
        if (GL11.glIsEnabled(GL11.GL_POLYGON_OFFSET_FILL)) {
            GL11.glPolygonOffset(1.0F, 1100000.0F);
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        }
    }
}
