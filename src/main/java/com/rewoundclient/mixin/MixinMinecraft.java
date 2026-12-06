package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MixinMinecraft {

    /** Saves the config when the game closes. */
    @Inject(method = "shutdownMinecraftApplet", at = @At("HEAD"))
    private void rewound$onShutdown(CallbackInfo ci) {
        RewoundClient.INSTANCE.shutdown();
    }
}
