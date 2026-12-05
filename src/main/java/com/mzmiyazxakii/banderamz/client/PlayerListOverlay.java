package com.mzmiyazxakii.banderamz.client;

import com.mzmiyazxakii.banderamz.BanderaMZ;
import com.mzmiyazxakii.banderamz.PlayerNameColors;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;

/**
 * Replaces the vanilla player list with the BanderaMZ card layout.
 * Banner textures will be connected here when the artwork is supplied.
 */
@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerListOverlay {
    private static final int CARD_WIDTH = 310;
    private static final int CARD_HEIGHT = 42;
    private static final int CARD_GAP = 4;
    private static final int MAX_VISIBLE = 8;

    private PlayerListOverlay() {}

    @SubscribeEvent
    public static void onRenderPlayerList(RenderGuiOverlayEvent.Pre event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_LIST.id())) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) {
            return;
        }

        // Forge fires the overlay event even while the vanilla player list is hidden.
        // Keep the custom panel strictly tied to the physical Tab key.
        if (!minecraft.options.keyPlayerList.isDown()) {
            return;
        }

        event.setCanceled(true);
        GuiGraphics gui = event.getGuiGraphics();
        Collection<PlayerInfo> players = minecraft.getConnection().getOnlinePlayers();
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();

        int count = Math.min(players.size(), MAX_VISIBLE);
        int panelHeight = count == 0 ? 34 : count * CARD_HEIGHT + (count - 1) * CARD_GAP;
        int left = (screenWidth - CARD_WIDTH) / 2;
        int top = Math.max(8, (screenHeight - panelHeight) / 2);

        if (players.isEmpty()) {
            drawEmptyState(gui, left, top);
            return;
        }

        for (int i = 0; i < count; i++) {
            drawPlayerCard(gui, minecraft, players.stream().skip(i).findFirst().orElseThrow(), left, top + i * (CARD_HEIGHT + CARD_GAP));
        }

        if (players.size() > MAX_VISIBLE) {
            String more = "+" + (players.size() - MAX_VISIBLE);
            gui.drawString(minecraft.font, more,
                    left + CARD_WIDTH - minecraft.font.width(more) - 7,
                    Math.max(2, top - 12), 0xFFB8B8C8, false);
        }
    }

    private static void drawPlayerCard(GuiGraphics gui, Minecraft minecraft, PlayerInfo player, int x, int y) {
        // Dark panel and subtle frame, matching the reference screenshot.
        gui.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, 0xE8101014);
        gui.fill(x, y, x + CARD_WIDTH, y + 1, 0xFF686477);
        gui.fill(x, y + CARD_HEIGHT - 1, x + CARD_WIDTH, y + CARD_HEIGHT, 0xFF34323D);
        gui.fill(x, y, x + 2, y + CARD_HEIGHT, 0xFF777184);

        // Player skin face (base layer + hat layer).
        ResourceLocation skin = player.getSkinLocation();
        RenderSystem.enableBlend();
        gui.blit(skin, x + 7, y + 5, 8, 8, 8, 8, 64, 64);
        gui.blit(skin, x + 7, y + 5, 40, 8, 8, 8, 64, 64);
        RenderSystem.disableBlend();

        String name = player.getProfile().getName();
        int nameColor = player.getGameMode() != null && player.getGameMode().isCreative()
                ? 0xFFFFD37A : 0xFFF2F0F5;
        gui.drawString(minecraft.font, Component.literal(name),
                x + 40, y + 8, nameColor, false);

        String latency = player.getLatency() + " ms";
        int latencyColor = player.getLatency() < 100 ? 0xFF8FD69A
                : player.getLatency() < 250 ? 0xFFE7CB79 : 0xFFE58B8B;
        gui.drawString(minecraft.font, latency,
                x + CARD_WIDTH - minecraft.font.width(latency) - 8,
                y + 8, latencyColor, false);

        // Banner artwork slot: supplied player banners will be rendered in this area.
        gui.fill(x + 40, y + 25, x + CARD_WIDTH - 8, y + 26, 0xFF393640);
        gui.drawString(minecraft.font, Component.literal("PLAYER"),
                x + 40, y + 28, 0xFF96919F, false);
    }

    private static void drawEmptyState(GuiGraphics gui, int x, int y) {
        gui.fill(x, y, x + CARD_WIDTH, y + 34, 0xE8101014);
        gui.drawString(Minecraft.getInstance().font, "No players online",
                x + 10, y + 12, 0xFFB8B3C0, false);
    }
}
