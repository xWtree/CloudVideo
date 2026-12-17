package com.github.squi2rel.vp.mixin.client;

import com.mojang.renderpearl.backend.opengl.FrameBufferCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public interface GlDeviceAccessor {
    @Invoker("frameBufferCache")
    FrameBufferCache videoplayer$getFrameBufferCache();
}
