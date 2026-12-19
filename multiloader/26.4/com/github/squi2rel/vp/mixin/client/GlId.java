package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlTexture")
public interface GlId {
    @org.spongepowered.asm.mixin.gen.Accessor("id") int cloudvideo$id();
}
