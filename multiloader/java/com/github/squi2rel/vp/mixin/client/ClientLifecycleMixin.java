package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.github.squi2rel.vp.video.*;

@Mixin(Minecraft.class)
abstract class ClientLifecycleMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void cloudvideo$start(CallbackInfo ci) {
        System.setProperty("videoplayer.version", VideoPlayerMain.version);
        new VideoPlayerClient().onInitializeClient();
    }
    @Inject(method = "tick", at = @At("TAIL"))
    private void cloudvideo$tick(CallbackInfo ci) {
        Minecraft client = (Minecraft)(Object)this;
        ClientHooks.ticks.forEach(callback -> callback.accept(client));
    }
    @Inject(method = "close", at = @At("HEAD"))
    private void cloudvideo$close(CallbackInfo ci) {
        ClientHooks.stop.forEach(callback -> callback.accept((Minecraft)(Object)this));
        VideoPlayerMain.scheduler.shutdownNow();
    }
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void cloudvideo$attack(CallbackInfoReturnable<Boolean> cir) {
        Minecraft client = (Minecraft)(Object)this;
        for (var listener : ClientHooks.attack) {
            if (listener.click(client, client.player, 1)) { cir.setReturnValue(false); return; }
        }
    }
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void cloudvideo$use(CallbackInfo ci) {
        Minecraft client = (Minecraft)(Object)this;
        if (client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) {
            for (var listener : ClientHooks.use) {
                if (listener.click(client.player, client.level, net.minecraft.world.InteractionHand.MAIN_HAND, hit)
                        == net.minecraft.world.InteractionResult.FAIL) { ci.cancel(); return; }
            }
        }
    }
}
