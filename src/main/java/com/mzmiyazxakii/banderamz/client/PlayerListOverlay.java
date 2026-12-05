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

import java.util.ArrayList;
import java.util.List;

/**
 * Custom BanderaMZ player list with an individual banner for each main player.
 */
@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerListOverlay {
    private static final int MAX_CARD_WIDTH = 380;
    private static final int CARD_GAP = 5;
    private static final int MAX_VISIBLE = 8;
    private static final int BANNER_TEXTURE_WIDTH = 164;
    private static final int BANNER_TEXTURE_HEIGHT = 29;

    private static final ResourceLocation BANNER_EMO =
            new ResourceLocation(BanderaMZ.MOD_ID, "textures/banner_emo.png");
    private static final ResourceLocation BANNER_HWS =
            new ResourceLocation(BanderaMZ.MOD_ID, "textures/banner_hws.png");
    private static final ResourceLocation BANNER_MONEY =
            new ResourceLocation(BanderaMZ.MOD_ID, "textures/banner_money.png");
    private static final ResourceLocation BANNER_VK =
            new ResourceLocation(BanderaMZ.MOD_ID, "textures/banner_vk.png");

    private PlayerListOverlay() {}

    @SubscribeEvent
    public static void onRenderPlayerList(RenderGuiOverlayEvent.Pre event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_LIST.id())) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null
                || !minecraft.options.keyPlayerList.isDown()) {
            return;
        }

        event.setCanceled(true);
        GuiGraphics gui = event.getGuiGraphics();
        List<PlayerInfo> players = new ArrayList<>(minecraft.getConnection().getOnlinePlayers());
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();

        int cardWidth = Math.min(MAX_CARD_WIDTH, Math.max(220, screenWidth - 16));
        int bannerWidth = Math.max(100, cardWidth - 140);
        int bannerHeight = Math.round((float) bannerWidth * BANNER_TEXTURE_HEIGHT / BANNER_TEXTURE_WIDTH);
        int cardHeight = Math.max(48, bannerHeight + 14);
        int maxVisibleByHeight = Math.max(1, (screenHeight - 24 + CARD_GAP) / (cardHeight + CARD_GAP));
        int visibleLimit = Math.min(MAX_VISIBLE, maxVisibleByHeight);
        int count = Math.min(players.size(), visibleLimit);
        int panelHeight = count == 0 ? 34 : count * cardHeight + (count - 1) * CARD_GAP;
        int left = (screenWidth - cardWidth) / 2;
        int top = Math.max(8, (screenHeight - panelHeight) / 2);

        if (players.isEmpty()) {
            drawEmptyState(gui, left, top, cardWidth);
            return;
        }

        for (int i = 0; i < count; i++) {
            drawPlayerCard(gui, minecraft, players.get(i), left, top + i * (cardHeight + CARD_GAP),
                    cardWidth, cardHeight, bannerWidth, bannerHeight);
        }

        if (players.size() > count) {
            String more = "+" + (players.size() - count);
            gui.drawString(minecraft.font, more,
                    left + cardWidth - minecraft.font.width(more) - 7,
                    Math.max(2, top - 12), 0xFFB8B8C8, false);
        }
    }

    private static void drawPlayerCard(GuiGraphics gui, Minecraft minecraft, PlayerInfo player,
                                       int x, int y, int cardWidth, int cardHeight,
                                       int bannerWidth, int bannerHeight) {
        gui.fill(x, y, x + cardWidth, y + cardHeight, 0xE8101014);
        gui.fill(x, y, x + cardWidth, y + 1, 0xFF686477);
        gui.fill(x, y + cardHeight - 1, x + cardWidth, y + cardHeight, 0xFF34323D);
        gui.fill(x, y, x + 2, y + cardHeight, 0xFF777184);

        String name = player.getProfile().getName();
        ResourceLocation banner = bannerFor(name);
        if (banner != null) {
            int bannerX = x + cardWidth - bannerWidth - 8;
            int bannerY = y + (cardHeight - bannerHeight) / 2;
            RenderSystem.enableBlend();
            gui.blit(banner, bannerX, bannerY, 0.0F, 0.0F,
                    bannerWidth, bannerHeight, BANNER_TEXTURE_WIDTH, BANNER_TEXTURE_HEIGHT);
            RenderSystem.disableBlend();
        } else {
            gui.fill(x + 40, y + cardHeight - 8, x + cardWidth - 8, y + cardHeight - 7, 0xFF393640);
        }

        // Player skin face (base layer + hat layer).
        ResourceLocation skin = player.getSkinLocation();
        RenderSystem.enableBlend();
        gui.blit(skin, x + 7, y + (cardHeight - 24) / 2, 8, 8, 8, 8, 64, 64);
        gui.blit(skin, x + 7, y + (cardHeight - 24) / 2, 40, 8, 8, 8, 64, 64);
        RenderSystem.disableBlend();

        int nameColor = PlayerNameColors.colorForName(name);
        if (nameColor == -1) {
            nameColor = 0xFFF2F0F5;
        }
        gui.drawString(minecraft.font, Component.literal(name),
                x + 40, y + 8, nameColor, false);

        String latency = player.getLatency() + " ms";
        int latencyColor = player.getLatency() < 100 ? 0xFF8FD69A
                : player.getLatency() < 250 ? 0xFFE7CB79 : 0xFFE58B8B;
        gui.drawString(minecraft.font, latency,
                x + cardWidth - minecraft.font.width(latency) - 8,
                y + 8, latencyColor, false);
    }

    private static ResourceLocation bannerFor(String playerName) {
        if (playerName.equalsIgnoreCase("zxcg0t1a")) return BANNER_EMO;
        if (playerName.equalsIgnoreCase("MiYaZakii__")) return BANNER_HWS;
        if (playerName.equalsIgnoreCase("Scredstorm")) return BANNER_MONEY;
        if (playerName.equalsIgnoreCase("PuffyKitten9314")) return BANNER_VK;
        return null;
    }

    private static void drawEmptyState(GuiGraphics gui, int x, int y, int width) {
        gui.fill(x, y, x + width, y + 34, 0xE8101014);
        gui.fill(x, y, x + width, y + 1, 0xFF686477);
        gui.drawString(Minecraft.getInstance().font, "No players online",
                x + 10, y + 12, 0xFFB8B3C0, false);
    }
}
