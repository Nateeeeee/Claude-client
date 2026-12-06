package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.movement.AntiVoid;
import com.rewoundclient.module.movement.Phase;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(World.class)
public class MixinWorld {

    @Inject(method = "getCollidingBoundingBoxes", at = @At("RETURN"), require = 0)
    private void rewound$phase(Entity entity, AxisAlignedBB area, CallbackInfoReturnable<List<AxisAlignedBB>> ci) {
        // Only the client's world: the player is never in a singleplayer server's.
        if (RewoundClient.INSTANCE != null && ((World) (Object) this).isRemote) {
            RewoundClient.INSTANCE.getModules().get(Phase.class).filter(entity, ci.getReturnValue());
            RewoundClient.INSTANCE.getModules().get(AntiVoid.class).ghostFloor(entity, area, ci.getReturnValue());
            RewoundClient.INSTANCE.getModules().get(com.rewoundclient.module.movement.Jesus.class).surface(entity, area, ci.getReturnValue());
            // Last, so Freecam passes through whatever the others added.
            RewoundClient.INSTANCE.getModules().get(com.rewoundclient.module.player.Freecam.class).ghost(entity, ci.getReturnValue());
        }
    }
}
