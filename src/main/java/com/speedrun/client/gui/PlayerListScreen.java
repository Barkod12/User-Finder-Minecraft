package com.speedrun.client.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.speedrun.client.tracker.PlayerScanner;
import net.minecraft.client.gui.widget.ButtonWidget;

public class PlayerListScreen extends Screen {
    private double scrollAmount = 0;
    private static final int ENTRY_HEIGHT = 12;

    public PlayerListScreen() {
        super(Text.literal("User Finder"));
    }

    @Override
    protected void init() {
        int buttonY = this.height - 30;
        
        this.addDrawableChild(ButtonWidget.builder(Text.literal(PlayerScanner.isInfiniteScanActive() ? "Stop Infinite Scan" : "Start Infinite Scan"), (button) -> {
            PlayerScanner.toggleInfiniteScan();
            button.setMessage(Text.literal(PlayerScanner.isInfiniteScanActive() ? "Stop Infinite Scan" : "Start Infinite Scan"));
        }).dimensions(this.width / 2 - 75, buttonY, 150, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);

        if (this.client == null || this.client.getNetworkHandler() == null) return;

        Collection<PlayerListEntry> playerEntries = this.client.getNetworkHandler().getPlayerList();
        List<PlayerListEntry> sortedPlayers = playerEntries.stream()
                .sorted(Comparator.comparing(p -> p.getProfile().getName()))
                .collect(Collectors.toList());

        int x = this.width / 2 - 150;
        int maxVisible = (this.height - 80) / ENTRY_HEIGHT;
        
        int maxScroll = Math.max(0, sortedPlayers.size() - maxVisible);
        scrollAmount = Math.max(0, Math.min(scrollAmount, maxScroll));

        int startIdx = (int) scrollAmount;
        int endIdx = Math.min(startIdx + maxVisible, sortedPlayers.size());

        context.fill(x - 5, 35, x + 305, 35 + (maxVisible * ENTRY_HEIGHT) + 5, 0x80000000);

        var knownLocations = PlayerScanner.getKnownLocations();
        long now = System.currentTimeMillis();
        int y = 40;

        for (int i = startIdx; i < endIdx; i++) {
            PlayerListEntry entry = sortedPlayers.get(i);
            String name = entry.getProfile().getName();
            UUID id = entry.getProfile().getId();
            boolean isVisible = this.client.world != null && this.client.world.getPlayerByUuid(id) != null;
            boolean isTracked = PlayerScanner.isTracked(id);
            
            String coords = "Unknown";
            String timeStr = "";
            if (knownLocations.containsKey(id)) {
                var loc = knownLocations.get(id);
                coords = String.format("%.0f, %.0f, %.0f", loc.x, loc.y, loc.z);
                long diff = (now - loc.lastUpdated) / 1000;
                timeStr = " (" + diff + "s ago)";
            }

            Text statusText;
            if (isVisible) {
                statusText = Text.literal("[VISIBLE] ").formatted(Formatting.GREEN);
            } else if (knownLocations.containsKey(id)) {
                statusText = Text.literal("[TRACKED] ").formatted(Formatting.YELLOW);
            } else {
                statusText = Text.literal("[UNKNOWN] ").formatted(Formatting.RED);
            }

            Text playerText = Text.literal(name + " - " + coords + timeStr);

            context.drawTextWithShadow(this.textRenderer, statusText, x, y, 0xFFFFFF);
            context.drawTextWithShadow(this.textRenderer, playerText, x + 70, y, 0xFFFFFF);
            
            y += ENTRY_HEIGHT;
        }

        if (maxScroll > 0) {
            context.drawTextWithShadow(this.textRenderer, "Scroll to see more...", x, this.height - 50, 0xAAAAAA);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        scrollAmount -= amount;
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.client == null || this.client.getNetworkHandler() == null) return super.mouseClicked(mouseX, mouseY, button);

        int x = this.width / 2 - 150;
        int maxVisible = (this.height - 80) / ENTRY_HEIGHT;
        
        Collection<PlayerListEntry> playerEntries = this.client.getNetworkHandler().getPlayerList();
        List<PlayerListEntry> sortedPlayers = playerEntries.stream()
                .sorted(Comparator.comparing(p -> p.getProfile().getName()))
                .collect(Collectors.toList());

        int startIdx = (int) scrollAmount;
        int endIdx = Math.min(startIdx + maxVisible, sortedPlayers.size());

        int currentY = 40;
        for (int i = startIdx; i < endIdx; i++) {
            if (mouseX >= x && mouseX <= x + 300 && mouseY >= currentY && mouseY < currentY + ENTRY_HEIGHT) {
                PlayerScanner.toggleTrack(sortedPlayers.get(i).getProfile().getId());
                return true;
            }
            currentY += ENTRY_HEIGHT;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
