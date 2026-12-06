package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.render.Cape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class MixinAbstractClientPlayer {

    @Inject(method = "getLocationCape", at = @At("HEAD"), cancellable = true, require = 0)
    private void rewound$cape(CallbackInfoReturnable<ResourceLocation> ci) {
        if ((Object) this == Minecraft.getMinecraft().thePlayer) {
            ResourceLocation cape = RewoundClient.INSTANCE.getModules().get(Cape.class).current();
            if (cape != null) {
                ci.setReturnValue(cape);
            }
        }
    }
}
