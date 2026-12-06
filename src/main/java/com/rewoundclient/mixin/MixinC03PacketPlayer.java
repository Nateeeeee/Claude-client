package com.rewoundclient.mixin;

import net.minecraft.network.play.client.C03PacketPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(C03PacketPlayer.class)
public interface MixinC03PacketPlayer {

    @Accessor("x")
    void rewound$setX(double x);

    @Accessor("z")
    void rewound$setZ(double z);
}
