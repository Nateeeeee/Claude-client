package com.rewoundclient.mixin;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PlayerControllerMP.class)
public interface AccessorPlayerController {

    /** Tells the server which hotbar slot is held, if it has changed. */
    @Invoker("syncCurrentPlayItem")
    void rewound$syncCurrentPlayItem();

    @Accessor("blockHitDelay")
    void rewound$setBlockHitDelay(int value);

    @Accessor("curBlockDamageMP")
    float rewound$getCurBlockDamageMP();

    @Accessor("curBlockDamageMP")
    void rewound$setCurBlockDamageMP(float value);
}
