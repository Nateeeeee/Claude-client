package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import java.util.LinkedList;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

/** A fading line behind you. */
public class Trails extends Module {

    private final NumberSetting length = add(new NumberSetting("Length", 40, 10, 200, 5));
    private final LinkedList<Vec3> points = new LinkedList<Vec3>();

    public Trails() {
        super("Trails", Category.RENDER);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) {
            return;
        }
        Vec3 now = new Vec3(mc.thePlayer.posX, mc.thePlayer.posY + 0.1, mc.thePlayer.posZ);
        // A teleport or new world starts a new line.
        if (!points.isEmpty() && points.getLast().distanceTo(now) > 8.0) {
            points.clear();
        }
        points.add(now);
        while (points.size() > length.get()) {
            points.removeFirst();
        }
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw.begin(2.5F);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        int i = 0;
        // The newest point is skipped: it runs ahead of where you are drawn.
        for (Vec3 point : points) {
            if (i < points.size() - 1) {
                Esp.paint(Theme.color(i / 3), (float) i / points.size());
                Draw.vertex(point.xCoord, point.yCoord, point.zCoord);
            }
            i++;
        }
        if (!points.isEmpty()) {
            Vec3 feet = Draw.at(mc.thePlayer, event.partialTicks);
            Draw.vertex(feet.xCoord, feet.yCoord + 0.1, feet.zCoord);
        }
        GL11.glEnd();
        GL11.glShadeModel(GL11.GL_FLAT);
        Draw.end();
    }

    @Override
    protected void onDisable() {
        points.clear();
    }
}
