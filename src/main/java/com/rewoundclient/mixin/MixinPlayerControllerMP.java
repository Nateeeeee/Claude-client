package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.combat.Criticals;
import com.rewoundclient.module.combat.KeepSprint;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerControllerMP.class)
public class MixinPlayerControllerMP {

    /** Runs before the attack packet is sent, for manual clicks and KillAura alike. */
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void rewound$beforeAttack(EntityPlayer player, Entity target, CallbackInfo ci) {
        RewoundClient.INSTANCE.getModules().get(Criticals.class).beforeAttack(target);
        RewoundClient.INSTANCE.getModules().get(KeepSprint.class).beforeAttack();
    }

    @Inject(method = "attackEntity", at = @At("RETURN"))
    private void rewound$afterAttack(EntityPlayer player, Entity target, CallbackInfo ci) {
        RewoundClient.INSTANCE.getModules().get(KeepSprint.class).afterAttack();
    }
}
