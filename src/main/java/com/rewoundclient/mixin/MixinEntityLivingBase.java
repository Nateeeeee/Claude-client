package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.combat.TargetStrafe;
import com.rewoundclient.module.movement.Fly;
import com.rewoundclient.module.movement.Speed;
import com.rewoundclient.module.movement.Strafe;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.module.render.Animations;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityLivingBase.class)
public class MixinEntityLivingBase {

    @Inject(method = "getArmSwingAnimationEnd", at = @At("RETURN"), cancellable = true, require = 0)
    private void rewound$swingLength(CallbackInfoReturnable<Integer> ci) {
        if ((Object) this == Minecraft.getMinecraft().thePlayer) {
            ci.setReturnValue(RewoundClient.INSTANCE.getModules().get(Animations.class)
                    .swingLength(ci.getReturnValue()));
        }
    }

    /** Runs after the jump key has been handled and just before the player moves. */
    @Inject(method = "moveEntityWithHeading", at = @At("HEAD"))
    private void rewound$beforeMove(float strafe, float forward, CallbackInfo ci) {
        if ((Object) this == Minecraft.getMinecraft().thePlayer) {
            // Later ones win: scaffold and target strafe override plain strafing.
            RewoundClient.INSTANCE.getModules().get(Fly.class).beforeMove();
            RewoundClient.INSTANCE.getModules().get(Speed.class).beforeMove();
            RewoundClient.INSTANCE.getModules().get(Strafe.class).beforeMove();
            RewoundClient.INSTANCE.getModules().get(Scaffold.class).beforeMove();
            RewoundClient.INSTANCE.getModules().get(TargetStrafe.class).beforeMove();
        }
    }

    @Inject(method = "moveEntityWithHeading", at = @At("RETURN"))
    private void rewound$afterMove(float strafe, float forward, CallbackInfo ci) {
        if ((Object) this == Minecraft.getMinecraft().thePlayer) {
            RewoundClient.INSTANCE.getModules().get(TargetStrafe.class).afterMove();
        }
    }
}
