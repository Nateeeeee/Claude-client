package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.event.MotionEvent;
import com.rewoundclient.module.ModuleManager;
import com.rewoundclient.module.movement.NoSlow;
import com.rewoundclient.module.movement.Phase;
import com.rewoundclient.module.movement.Sprint;
import com.rewoundclient.module.player.Scaffold;
import com.rewoundclient.util.MoveUtil;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityPlayerSP.class)
public class MixinEntityPlayerSP {

    @Unique
    private AxisAlignedBB rewound$box;
    @Unique
    private float rewound$yaw;
    @Unique
    private float rewound$pitch;
    @Unique
    private boolean rewound$onGround;

    @Inject(method = "pushOutOfBlocks", at = @At("HEAD"), cancellable = true, require = 0)
    private void rewound$stayInside(double x, double y, double z, CallbackInfoReturnable<Boolean> ci) {
        if (RewoundClient.INSTANCE.getModules().get(Phase.class).blocksPushOut()) {
            ci.setReturnValue(false);
        }
    }

    @Inject(method = "onUpdateWalkingPlayer", at = @At("HEAD"))
    private void rewound$beforeMotion(CallbackInfo ci) {
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        rewound$yaw = player.rotationYaw;
        rewound$pitch = player.rotationPitch;
        rewound$onGround = player.onGround;
        rewound$box = player.getEntityBoundingBox();
        double y = rewound$box.minY;
        MotionEvent.Pre event = new MotionEvent.Pre(y, rewound$yaw, rewound$pitch, rewound$onGround);
        MinecraftForge.EVENT_BUS.post(event);
        // The movement packet takes its height from the bounding box.
        if (event.y != y) {
            player.setEntityBoundingBox(rewound$box.offset(0.0, event.y - y, 0.0));
        }
        player.rotationYaw = event.yaw;
        player.rotationPitch = event.pitch;
        player.onGround = event.onGround;
    }

    @Inject(method = "onUpdateWalkingPlayer", at = @At("RETURN"))
    private void rewound$afterMotion(CallbackInfo ci) {
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        player.rotationYaw = rewound$yaw;
        player.rotationPitch = rewound$pitch;
        player.onGround = rewound$onGround;
        player.setEntityBoundingBox(rewound$box);
        MinecraftForge.EVENT_BUS.post(new MotionEvent.Post());
    }

    /** Omnisprint: applied after vanilla has had its chance to cancel sprinting. */
    @Inject(method = "onLivingUpdate",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;onLivingUpdate()V"))
    private void rewound$omniSprint(CallbackInfo ci) {
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        ModuleManager modules = RewoundClient.INSTANCE.getModules();
        boolean wanted = modules.get(Sprint.class).isOmni() || modules.get(Scaffold.class).wantsOmniSprint();
        if (wanted && MoveUtil.isMoving(player) && !player.isSneaking() && !player.isCollidedHorizontally
                && player.getFoodStats().getFoodLevel() > 6) {
            player.setSprinting(true);
        }
    }

    /** NoSlow: the movement code is told no item is in use, which skips the slowdown. */
    @Redirect(method = "onLivingUpdate",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isUsingItem()Z"))
    private boolean rewound$noSlow(EntityPlayerSP player) {
        return player.isUsingItem() && !RewoundClient.INSTANCE.getModules().get(NoSlow.class).isEnabled();
    }
}
