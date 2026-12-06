package com.rewoundclient.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface AccessorMinecraft {

    @Accessor("rightClickDelayTimer")
    int rewound$getRightClickDelayTimer();

    @Accessor("rightClickDelayTimer")
    void rewound$setRightClickDelayTimer(int value);

    @Accessor("leftClickCounter")
    void rewound$setLeftClickCounter(int value);

    @Accessor("timer")
    Timer rewound$getTimer();
}
