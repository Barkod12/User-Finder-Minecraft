package com.speedrun.client.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(at = @At("TAIL"), method = "render")
    private void onRender(DrawContext context, float tickDelta, CallbackInfo ci) {
        boolean scanning = com.speedrun.client.tracker.PlayerScanner.isInfiniteScanActive();
        String text = (scanning ? "Scanning for users" : "Static for users") + " - by barkodworks";
        
        context.drawTextWithShadow(
            net.minecraft.client.MinecraftClient.getInstance().textRenderer,
            text,
            10, 10,
            scanning ? 0xA9FFDC : 0xFFFFFF
        );
    }
}
