package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.movement.Fly;
import com.rewoundclient.module.movement.Phase;
import com.rewoundclient.module.movement.Step;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.module.render.FreeLook;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class MixinEntity {

    @Unique
    private boolean rewound$stopZ;

    @Unique
    private double[] rewound$flyMove;

    @Inject(method = "setAngles", at = @At("HEAD"), cancellable = true)
    private void rewound$freeLook(float yaw, float pitch, CallbackInfo ci) {
        if (RewoundClient.INSTANCE.getModules().get(FreeLook.class).turn((Entity) (Object) this, yaw, pitch)) {
            ci.cancel();
        }
    }

    @Inject(method = "moveEntity", at = @At("HEAD"))
    private void rewound$beforeStep(double x, double y, double z, CallbackInfo ci) {
        if ((Object) this == Minecraft.getMinecraft().thePlayer) {
            RewoundClient.INSTANCE.getModules().get(Step.class).beforeMove();
        }
    }

    @Inject(method = "moveEntity", at = @At("RETURN"))
    private void rewound$afterStep(double x, double y, double z, CallbackInfo ci) {
        if ((Object) this == Minecraft.getMinecraft().thePlayer) {
            RewoundClient.INSTANCE.getModules().get(Step.class).afterMove();
        }
    }

    @ModifyVariable(method = "moveEntity", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private double rewound$phaseX(double x) {
        if ((Object) this != Minecraft.getMinecraft().thePlayer) {
            return x;
        }
        rewound$flyMove = RewoundClient.INSTANCE.getModules().get(Fly.class).move();
        if (rewound$flyMove != null) {
            x = rewound$flyMove[0];
        }
        // The z half of the answer is picked up by the next handler.
        double[] moved = RewoundClient.INSTANCE.getModules().get(Phase.class)
                .onMove(x, Double.NaN);
        rewound$stopZ = !Double.isNaN(moved[1]);
        return moved[0];
    }

    @ModifyVariable(method = "moveEntity", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private double rewound$phaseZ(double z) {
        if ((Object) this != Minecraft.getMinecraft().thePlayer) {
            return z;
        }
        if (rewound$flyMove != null) {
            z = rewound$flyMove[1];
            rewound$flyMove = null;
        }
        if (!rewound$stopZ) {
            return z;
        }
        rewound$stopZ = false;
        return 0.0;
    }

    /** SafeWalk: stops the player at block edges the way sneaking does, without the slowdown. */
    @Redirect(method = "moveEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isSneaking()Z"))
    private boolean rewound$safeWalk(Entity entity) {
        return entity.isSneaking() || entity == Minecraft.getMinecraft().thePlayer
                && RewoundClient.INSTANCE.getModules().get(Scaffold.class).wantsSafeWalk();
    }
}
