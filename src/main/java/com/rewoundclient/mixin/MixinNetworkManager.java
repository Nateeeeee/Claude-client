package com.rewoundclient.mixin;

import com.rewoundclient.RewoundClient;
import com.rewoundclient.module.player.Blink;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetworkManager.class)
public class MixinNetworkManager {

    /** The method's name comes from Netty, so it is the same in the real game. */
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void rewound$onReceive(ChannelHandlerContext context, Packet packet, CallbackInfo ci) {
        if (RewoundClient.INSTANCE != null && RewoundClient.INSTANCE.getModules().get(Blink.class).holdReceived(packet)) {
            ci.cancel();
        }
    }
}
