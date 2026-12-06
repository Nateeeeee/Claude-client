package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.combat.Velocity;
import com.rewoundclient.module.movement.AntiVoid;
import com.rewoundclient.module.movement.Fly;
import com.rewoundclient.module.movement.Phase;
import com.rewoundclient.module.player.Blink;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.network.play.server.S27PacketExplosion;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NetHandlerPlayClient.class)
public class MixinNetHandlerPlayClient {

    @Inject(method = "addToSendQueue", at = @At("HEAD"), cancellable = true)
    private void rewound$onSend(Packet packet, CallbackInfo ci) {
        if (packet instanceof C03PacketPlayer && ((C03PacketPlayer) packet).isMoving()) {
            Phase phase = RewoundClient.INSTANCE.getModules().get(Phase.class);
            C03PacketPlayer move = (C03PacketPlayer) packet;
            double x = phase.nudge(true);
            double z = phase.nudge(false);
            if (x != 0.0 || z != 0.0) {
                ((MixinC03PacketPlayer) move).rewound$setX(move.getPositionX() + x);
                ((MixinC03PacketPlayer) move).rewound$setZ(move.getPositionZ() + z);
            }
        }
        if (RewoundClient.INSTANCE.getModules().get(Fly.class).holds(packet)
                || RewoundClient.INSTANCE.getModules().get(com.rewoundclient.module.player.Freecam.class).hold(packet)
                || RewoundClient.INSTANCE.getModules().get(AntiVoid.class).hold(packet)
                || RewoundClient.INSTANCE.getModules().get(Phase.class).hold(packet)
                || RewoundClient.INSTANCE.getModules().get(Blink.class).holdSent(packet)) {
            ci.cancel();
        }
    }

    @Inject(method = "handlePlayerPosLook", at = @At("HEAD"))
    private void rewound$onTeleport(S08PacketPlayerPosLook packet, CallbackInfo ci) {
        // This is first called on the network thread; only act once it's on the game thread.
        if (Minecraft.getMinecraft().isCallingFromMinecraftThread()) {
            RewoundClient.INSTANCE.getModules().get(AntiVoid.class).onServerTeleport();
            RewoundClient.INSTANCE.getModules().get(Blink.class).onServerTeleport();
            RewoundClient.INSTANCE.getModules().get(Phase.class).onServerTeleport();
            RewoundClient.INSTANCE.getModules().get(com.rewoundclient.module.player.Freecam.class).onServerTeleport();
            RewoundClient.INSTANCE.getModules().get(Fly.class).onSetback();
        }
    }

    @Inject(method = "handleEntityStatus", at = @At("HEAD"))
    private void rewound$onStatus(S19PacketEntityStatus packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.isCallingFromMinecraftThread() && packet.getOpCode() == 2 && mc.theWorld != null
                && packet.getEntity(mc.theWorld) == mc.thePlayer) {
            RewoundClient.INSTANCE.getModules().get(Fly.class).onHurt();
        }
    }

    @Inject(method = "handleExplosion", at = @At("HEAD"))
    private void rewound$onExplosion(S27PacketExplosion packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.isCallingFromMinecraftThread() && mc.thePlayer != null
                && mc.thePlayer.getDistanceSq(packet.getX(), packet.getY(), packet.getZ()) < 36.0) {
            RewoundClient.INSTANCE.getModules().get(Fly.class).onKnockback();
        }
    }

    @Redirect(method = "handleEntityVelocity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setVelocity(DDD)V"))
    private void rewound$onVelocity(Entity entity, double x, double y, double z) {
        if (entity == Minecraft.getMinecraft().thePlayer) {
            RewoundClient.INSTANCE.getModules().get(Fly.class).onKnockback();
        }
        RewoundClient.INSTANCE.getModules().get(Velocity.class).apply(entity, x, y, z);
    }
}
