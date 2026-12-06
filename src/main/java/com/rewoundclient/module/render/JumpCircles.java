package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.util.Theme;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** A ring spreads from the spot you jump from. */
public class JumpCircles extends Module {

    private static final long LIFE = 900L;

    private final List<double[]> rings = new ArrayList<double[]>();
    private boolean grounded;
    private double x;
    private double y;
    private double z;

    public JumpCircles() {
        super("JumpCircles", Category.RENDER);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) {
            return;
        }
        if (grounded && !mc.thePlayer.onGround && mc.thePlayer.posY > y) {
            rings.add(new double[]{x, y + 0.02, z, System.currentTimeMillis()});
        }
        grounded = mc.thePlayer.onGround;
        x = mc.thePlayer.posX;
        y = mc.thePlayer.posY;
        z = mc.thePlayer.posZ;
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw.begin(3.0F);
        for (Iterator<double[]> it = rings.iterator(); it.hasNext(); ) {
            double[] ring = it.next();
            float age = (float) ((System.currentTimeMillis() - ring[3]) / LIFE);
            if (age >= 1.0F) {
                it.remove();
                continue;
            }
            Draw.ring(ring[0], ring[1], ring[2], 0.3 + 1.2 * Math.sqrt(age), Theme.color(0), 1.0F - age);
            Draw.ring(ring[0], ring[1], ring[2], 0.15 + 0.9 * Math.sqrt(age), Theme.color(6), (1.0F - age) / 2.0F);
        }
        Draw.end();
    }

    @Override
    protected void onDisable() {
        rings.clear();
    }
}
