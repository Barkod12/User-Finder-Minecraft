package com.speedrun.client.mixin;

import com.speedrun.client.tracker.PlayerScanner;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlayerSpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class EntitySpawnMixin {
    @Inject(method = "onPlayerSpawn", at = @At("TAIL"))
    private void onPlayerSpawn(PlayerSpawnS2CPacket packet, CallbackInfo ci) {
        PlayerScanner.updateLocation(packet.getPlayerUuid(), packet.getX(), packet.getY(), packet.getZ());
        
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        if (client.player != null) {
            String name = packet.getPlayerUuid().toString().substring(0, 8);
            var entry = client.getNetworkHandler().getPlayerListEntry(packet.getPlayerUuid());
            if (entry != null) name = entry.getProfile().getName();
            
            client.player.sendMessage(net.minecraft.text.Text.literal("Caught player on scanner: " + name).formatted(net.minecraft.util.Formatting.LIGHT_PURPLE), false);
        }
    }

    @Inject(method = "onEntityPosition", at = @At("TAIL"))
    private void onEntityPosition(EntityPositionS2CPacket packet, CallbackInfo ci) {
        updateFromEntityId(packet.getId());
    }

    @Inject(method = "onEntityTrackerUpdate", at = @At("TAIL"))
    private void onEntityTrackerUpdate(EntityTrackerUpdateS2CPacket packet, CallbackInfo ci) {
        updateFromEntityId(packet.id());
    }

    private void updateFromEntityId(int entityId) {
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        if (client.world != null) {
            Entity entity = client.world.getEntityById(entityId);
            if (entity instanceof PlayerEntity player) {
                PlayerScanner.updateLocation(player.getUuid(), player.getX(), player.getY(), player.getZ());
                
                if (PlayerScanner.isInfiniteScanActive()) {
                    client.player.sendMessage(net.minecraft.text.Text.literal("Updated user: " + player.getEntityName())
                        .formatted(net.minecraft.util.Formatting.DARK_PURPLE), true);
                }
            }
        }
    }
}
