package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Numbers float off entities as they lose or gain health. */
public class DamageNumbers extends Module {

    private static final long LIFE = 1000L;

    private final Map<Entity, Float> health = new WeakHashMap<Entity, Float>();
    private final List<Number> numbers = new ArrayList<Number>();

    private static final class Number {
        private double x;
        private double y;
        private double z;
        private String text;
        private final long start = System.currentTimeMillis();
        private float[] screen;
    }

    public DamageNumbers() {
        super("DamageNumbers", Category.RENDER);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null) {
            return;
        }
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase) || entity == mc.thePlayer) {
                continue;
            }
            float now = ((EntityLivingBase) entity).getHealth();
            Float before = health.put(entity, now);
            if (before != null && Math.abs(now - before) >= 0.1F) {
                Number number = new Number();
                number.x = entity.posX + Math.random() - 0.5;
                number.y = entity.posY + entity.height * (0.6 + Math.random() * 0.4);
                number.z = entity.posZ + Math.random() - 0.5;
                number.text = String.format(now < before ? "\u00a7c-%.1f" : "\u00a7a+%.1f", Math.abs(now - before));
                numbers.add(number);
            }
        }
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent event) {
        Draw.capture();
        for (Iterator<Number> it = numbers.iterator(); it.hasNext(); ) {
            Number number = it.next();
            long age = System.currentTimeMillis() - number.start;
            if (age > LIFE) {
                it.remove();
                continue;
            }
            number.screen = Draw.screen(number.x, number.y + age / (double) LIFE, number.z);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) {
            return;
        }
        for (Number number : numbers) {
            if (number.screen != null) {
                mc.fontRendererObj.drawStringWithShadow(number.text,
                        number.screen[0] - mc.fontRendererObj.getStringWidth(number.text) / 2, number.screen[1], 0xFFFFFFFF);
            }
        }
    }

    @Override
    protected void onDisable() {
        numbers.clear();
        health.clear();
    }
}
