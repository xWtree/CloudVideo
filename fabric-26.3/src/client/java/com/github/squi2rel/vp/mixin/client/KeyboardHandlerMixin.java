package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.creation.VideoCreationEditor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void cloudVideoCancelSelection(long window, int action, KeyEvent event, CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        if (window != client.getWindow().handle() || action != InputConstants.PRESS || !event.isEscape()
                || client.gui.screen() != null || !client.isSameThread()) return;
        VideoCreationEditor editor = VideoCreationEditor.instance();
        if (!editor.selecting()) return;
        editor.clearSelection();
        callback.cancel();
    }
}
