package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.spongepowered.asm.mixin.Unique;
import java.util.ArrayDeque;

@Mixin(GuiGraphics.class)
public abstract class ClipAccess {
    @Unique private final ArrayDeque<ScreenRectangle> cloudvideo$clips = new ArrayDeque<>();

    @Inject(method = "enableScissor", at = @At("TAIL"))
    private void cloudvideo$push(int x, int y, int right, int bottom, CallbackInfo ci) {
        ScreenRectangle clip = new ScreenRectangle(x, y, right-x, bottom-y)
                .transformAxisAligned(((GuiGraphics)(Object)this).pose());
        if (!cloudvideo$clips.isEmpty()) clip = cloudvideo$clips.peek().intersection(clip);
        cloudvideo$clips.push(clip == null ? ScreenRectangle.empty() : clip);
    }

    @Inject(method = "disableScissor", at = @At("TAIL"))
    private void cloudvideo$pop(CallbackInfo ci) { cloudvideo$clips.pop(); }
    public ScreenRectangle cloudvideo$clip() { return cloudvideo$clips.peek(); }
}
