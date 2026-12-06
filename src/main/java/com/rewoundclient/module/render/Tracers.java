package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.ModeSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Lines from the crosshair to each target. */
public class Tracers extends Module {

    private final ModeSetting color = add(new ModeSetting("Color", "Distance", "Team", "Theme"));
    private final NumberSetting width = add(new NumberSetting("Line width", 1.0, 0.5, 4.0, 0.5));
    private final BooleanSetting players = add(new BooleanSetting("Players", true));
    private final BooleanSetting mobs = add(new BooleanSetting("Mobs", false));

    public Tracers() {
        super("Tracers", Category.RENDER);
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            return;
        }
        float pt = event.partialTicks;
        Vec3 eye = Draw.at(view, pt).addVector(0, view.getEyeHeight(), 0);
        Vec3 look = view.getLook(pt);
        Draw.begin((float) width.get());
        GL11.glBegin(GL11.GL_LINES);
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase)
                    || !Targets.visible((EntityLivingBase) entity, players.get(), mobs.get(), true)) {
                continue;
            }
            EntityLivingBase living = (EntityLivingBase) entity;
            int rgb = "Team".equals(color.get()) ? Targets.teamColor(living)
                    : "Theme".equals(color.get()) ? Theme.color(0)
                    : Theme.blend(0xFF3030, 0x40FF60, Math.min(1.0F, view.getDistanceToEntity(living) / 40.0F));
            Esp.paint(rgb, 0.85F);
            Vec3 pos = Draw.at(living, pt);
            Draw.vertex(eye.xCoord + look.xCoord, eye.yCoord + look.yCoord, eye.zCoord + look.zCoord);
            Draw.vertex(pos.xCoord, pos.yCoord + living.height / 2.0, pos.zCoord);
        }
        GL11.glEnd();
        Draw.end();
    }
}
