package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.combat.KillAura;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RenderPlayer.class)
public class MixinRenderPlayer {

    /** Draws your sword blocking while KillAura autoblocks. Optional, as OptiFine edits this class. */
    @Redirect(method = "setModelVisibilities", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getItemInUseCount()I"))
    private int rewound$showBlock(AbstractClientPlayer player) {
        if (player == Minecraft.getMinecraft().thePlayer
                && RewoundClient.INSTANCE.getModules().get(KillAura.class).showsBlock()) {
            return Math.max(1, player.getItemInUseCount());
        }
        return player.getItemInUseCount();
    }
}
