package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(net.minecraft.client.gui.screens.Screen.class)
public interface ScreenAccess {
    @org.spongepowered.asm.mixin.gen.Accessor("renderables")
    java.util.List<net.minecraft.client.gui.components.Renderable> cloudvideo$renderables();
}
