package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.combat.KillAura;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.module.render.Animations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemRenderer.class)
public class MixinItemRenderer {

    /** The held item picked up here is what first person draws. */
    @Inject(method = "updateEquippedItem", at = @At("HEAD"), require = 0)
    private void rewound$showSword(CallbackInfo ci) {
        RewoundClient.INSTANCE.getModules().get(Scaffold.class).startShow();
    }

    @Inject(method = "updateEquippedItem", at = @At("RETURN"), require = 0)
    private void rewound$showDone(CallbackInfo ci) {
        RewoundClient.INSTANCE.getModules().get(Scaffold.class).endShow();
    }

    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), require = 0)
    private void rewound$frame(float partialTicks, CallbackInfo ci) {
        RewoundClient.INSTANCE.getModules().get(Animations.class).frame(partialTicks);
    }

    @Inject(method = "transformFirstPersonItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void rewound$animate(float equip, float swing, CallbackInfo ci) {
        if (RewoundClient.INSTANCE.getModules().get(Animations.class).transform(equip, swing)) {
            ci.cancel();
        }
    }

    @Inject(method = "doItemUsedTransformations", at = @At("HEAD"), cancellable = true, require = 0)
    private void rewound$noLunge(float swing, CallbackInfo ci) {
        if (RewoundClient.INSTANCE.getModules().get(Animations.class).replacesLunge()) {
            ci.cancel();
        }
    }

    /** Draws your sword blocking while KillAura autoblocks. Optional, as OptiFine edits this class. */
    @Redirect(method = "renderItemInFirstPerson", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getItemInUseCount()I"))
    private int rewound$showBlock(AbstractClientPlayer player) {
        if (player == Minecraft.getMinecraft().thePlayer
                && RewoundClient.INSTANCE.getModules().get(KillAura.class).showsBlock()) {
            return Math.max(1, player.getItemInUseCount());
        }
        return player.getItemInUseCount();
    }
}
