package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.render.FreeLook;
import com.rewoundclient.module.render.NoHurtCam;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    @Inject(method = "renderWorld", at = @At("HEAD"))
    private void rewound$freeLookStart(float partialTicks, long finishTime, CallbackInfo ci) {
        RewoundClient.INSTANCE.getModules().get(FreeLook.class).swapIn();
    }

    @Inject(method = "renderWorld", at = @At("RETURN"))
    private void rewound$freeLookEnd(float partialTicks, long finishTime, CallbackInfo ci) {
        RewoundClient.INSTANCE.getModules().get(FreeLook.class).swapOut();
    }

    @Inject(method = "hurtCameraEffect", at = @At("HEAD"), cancellable = true, require = 0)
    private void rewound$noHurtCam(float partialTicks, CallbackInfo ci) {
        if (RewoundClient.INSTANCE.getModules().get(NoHurtCam.class).isEnabled()) {
            ci.cancel();
        }
    }
}
