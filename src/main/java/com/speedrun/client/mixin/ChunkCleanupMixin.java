package com.speedrun.client.mixin;

import com.speedrun.client.tracker.PlayerScanner;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientChunkManager;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientChunkManager.class)
public abstract class ChunkCleanupMixin {
    
    @Shadow
    public abstract void unload(int x, int z);

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        if (!PlayerScanner.isInfiniteScanActive()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || client.world.getTime() % 100 != 0) return;

        double playerX = client.player.getX();
        double playerZ = client.player.getZ();
    }
}
