package com.speedrun.client.tracker;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.chunk.WorldChunk;

public class PlayerScanner {
    private static final Map<UUID, PlayerLocation> KNOWN_LOCATIONS = new ConcurrentHashMap<>();
    private static final Set<UUID> TRACKED_PLAYERS = new HashSet<>();
    private static final AtomicBoolean INFINITE_SCAN_ACTIVE = new AtomicBoolean(false);
    private static int spiralStep = 0;

    public static class PlayerLocation {
        public double x, y, z;
        public long lastUpdated;
        public long lastAttempted;

        public PlayerLocation(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.lastUpdated = System.currentTimeMillis();
            this.lastAttempted = 0;
        }
    }

    public static Map<UUID, PlayerLocation> getKnownLocations() {
        return KNOWN_LOCATIONS;
    }

    public static boolean isTracked(UUID uuid) {
        return TRACKED_PLAYERS.contains(uuid);
    }

    public static void toggleTrack(UUID uuid) {
        if (TRACKED_PLAYERS.contains(uuid)) {
            TRACKED_PLAYERS.remove(uuid);
        } else {
            TRACKED_PLAYERS.add(uuid);
        }
    }

    public static void updateLoadedPlayers() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;

        client.world.getPlayers().forEach(player -> {
            UUID id = player.getGameProfile().getId();
            String name = player.getGameProfile().getName();
            
            if (!KNOWN_LOCATIONS.containsKey(id)) {
                if (client.player != null) {
                    client.player.sendMessage(net.minecraft.text.Text.literal("Detected player: " + name).formatted(net.minecraft.util.Formatting.GREEN), false);
                }
            }
            
            // Auto-track everyone seen
            TRACKED_PLAYERS.add(id);
            KNOWN_LOCATIONS.put(id, new PlayerLocation(player.getX(), player.getY(), player.getZ()));
        });
    }

    public static void updateLocation(UUID id, double x, double y, double z) {
        KNOWN_LOCATIONS.put(id, new PlayerLocation(x, y, z));
    }

    public static void toggleInfiniteScan() {
        boolean active = !INFINITE_SCAN_ACTIVE.get();
        INFINITE_SCAN_ACTIVE.set(active);
        
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("Infinite Scan: " + (active ? "ON" : "OFF"))
                .formatted(active ? Formatting.GREEN : Formatting.RED), false);
        }

        if (active) {
            startInfiniteScanLoop();
        }
    }

    public static boolean isInfiniteScanActive() {
        return INFINITE_SCAN_ACTIVE.get();
    }

    private static void startInfiniteScanLoop() {
        CompletableFuture.runAsync(() -> {
            MinecraftClient client = MinecraftClient.getInstance();
            int x = 0, z = 0;
            int dx = 0, dz = -1;
            
            while (INFINITE_SCAN_ACTIVE.get()) {
                if (client.world == null || client.player == null || client.getNetworkHandler() == null) {
                    INFINITE_SCAN_ACTIVE.set(false);
                    break;
                }

                double originalX = client.player.getX();
                double originalY = client.player.getY();
                double originalZ = client.player.getZ();

                UUID stalePlayer = findStaleTrackedPlayer();
                if (stalePlayer != null) {
                    PlayerLocation loc = KNOWN_LOCATIONS.get(stalePlayer);
                    performProbe(client, loc.x, originalY, loc.z, originalX, originalZ);
                }

                if (x == z || (x < 0 && x == -z) || (x > 0 && x == 1 - z)) {
                    int temp = dx; dx = -dz; dz = temp;
                }
                x += dx; z += dz;

                double targetX = originalX + (x * 48);
                double targetZ = originalZ + (z * 48);
                
                performProbe(client, targetX, originalY, targetZ, originalX, originalZ);

                if (Math.abs(x) > 200 || Math.abs(z) > 200) {
                    x = 0; z = 0; dx = 0; dz = -1;
                }
            }
        });
    }

    private static UUID findStaleTrackedPlayer() {
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, PlayerLocation> entry : KNOWN_LOCATIONS.entrySet()) {
            PlayerLocation loc = entry.getValue();
            if (now - loc.lastUpdated > 10000 && now - loc.lastAttempted > 15000) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static void performProbe(MinecraftClient client, double tx, double ty, double tz, double ox, double oz) {
        try {
            for (PlayerLocation loc : KNOWN_LOCATIONS.values()) {
                if (Math.abs(loc.x - tx) < 5 && Math.abs(loc.z - tz) < 5) {
                    loc.lastAttempted = System.currentTimeMillis();
                }
            }

            int radius = (int) Math.sqrt(Math.pow(tx - ox, 2) + Math.pow(tz - oz, 2));
            if (spiralStep % 10 == 0) {
                client.execute(() -> {
                    if (client.player != null) client.player.sendMessage(Text.literal("Searching radius: " + radius + "m").formatted(Formatting.GRAY), true);
                });
            }
            spiralStep++;

            client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(tx, ty, tz, true));
            Thread.sleep(200);
            
            client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(tx, ty + 0.1, tz, true));
            Thread.sleep(400);

            client.execute(PlayerScanner::updateLoadedPlayers);
            
            client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(ox, ty, oz, true));
            Thread.sleep(200);
        } catch (InterruptedException e) {}
    }
}
