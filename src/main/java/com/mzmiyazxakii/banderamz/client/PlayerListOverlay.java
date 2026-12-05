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
 * Compact player list. Each online player occupies one banner-sized row.
 */
@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerListOverlay {
    // The panel follows the banner's native dimensions instead of stretching it
    // across a large, mostly empty rectangle.
    private static final int ROW_WIDTH = 164;
    private static final int ROW_HEIGHT = 29;
    private static final int ROW_GAP = 2;
    private static final int MAX_VISIBLE = 8;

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

        int rowWidth = Math.min(ROW_WIDTH, screenWidth - 8);
        int rowHeight = ROW_HEIGHT;
        int maxVisibleByHeight = Math.max(1,
                (screenHeight - 16 + ROW_GAP) / (rowHeight + ROW_GAP));
        int count = Math.min(players.size(), Math.min(MAX_VISIBLE, maxVisibleByHeight));
        int panelHeight = count == 0 ? ROW_HEIGHT : count * rowHeight + (count - 1) * ROW_GAP;
        int left = (screenWidth - rowWidth) / 2;
        int top = Math.max(8, (screenHeight - panelHeight) / 2);

        if (players.isEmpty()) {
            gui.fill(left, top, left + rowWidth, top + rowHeight, 0xE8101014);
            gui.drawString(minecraft.font, "No players online", left + 6, top + 10, 0xFFB8B3C0, false);
            return;
        }

        // One row per online player: the four personal banners are never tiled
        // or repeated to fill a larger panel.
        for (int i = 0; i < count; i++) {
            drawPlayerRow(gui, minecraft, players.get(i), left,
                    top + i * (rowHeight + ROW_GAP), rowWidth, rowHeight);
        }

        if (players.size() > count) {
            String more = "+" + (players.size() - count);
            gui.drawString(minecraft.font, more,
                    left + rowWidth - minecraft.font.width(more),
                    Math.max(2, top - 10), 0xFFB8B8C8, false);
        }
    }

    private static void drawPlayerRow(GuiGraphics gui, Minecraft minecraft, PlayerInfo player,
                                      int x, int y, int width, int height) {
        String name = player.getProfile().getName();
        ResourceLocation banner = bannerFor(name);

        if (banner != null) {
            RenderSystem.enableBlend();
            gui.blit(banner, x, y, 0.0F, 0.0F, width, height, ROW_WIDTH, ROW_HEIGHT);
            RenderSystem.disableBlend();
        } else {
            gui.fill(x, y, x + width, y + height, 0xE8101018);
            gui.fill(x, y, x + width, y + 1, 0xFF514D5D);
            gui.fill(x, y + height - 1, x + width, y + height, 0xFF302D38);
        }

        // Small skin face at the left edge.
        ResourceLocation skin = player.getSkinLocation();
        RenderSystem.enableBlend();
        gui.blit(skin, x + 3, y + 2, 8, 8, 8, 8, 64, 64);
        gui.blit(skin, x + 3, y + (height - 16) / 2, 40, 8, 8, 8, 64, 64);
        RenderSystem.disableBlend();

        int nameColor = PlayerNameColors.colorForName(name);
        if (nameColor == -1) {
            nameColor = 0xFFF2F0F5;
        }

        String latency = player.getLatency() + "ms";
        int latencyColor = player.getLatency() < 100 ? 0xFF8FD69A
                : player.getLatency() < 250 ? 0xFFE7CB79 : 0xFFE58B8B;
        int textY = y + height - 10;
        int latencyX = x + width - minecraft.font.width(latency) - 3;
        int nameX = x + 3;
        int availableNameWidth = Math.max(0, latencyX - nameX - 5);
        Component displayName = Component.literal(name);
        while (minecraft.font.width(displayName) > availableNameWidth && name.length() > 1) {
            name = name.substring(0, name.length() - 1);
            displayName = Component.literal(name + "…");
        }

        // Draw an actual one-pixel black outline around both text labels.
        drawOutlinedString(gui, minecraft, displayName, nameX, textY, nameColor);
        drawOutlinedString(gui, minecraft, Component.literal(latency), latencyX, textY, latencyColor);
    }

    private static void drawOutlinedString(GuiGraphics gui, Minecraft minecraft,
                                           Component text, int x, int y, int color) {
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetY = -1; offsetY <= 1; offsetY++) {
                if (offsetX == 0 && offsetY == 0) continue;
                gui.drawString(minecraft.font, text, x + offsetX, y + offsetY, 0xFF000000, false);
            }
        }
        gui.drawString(minecraft.font, text, x, y, color, false);
    }

    }

    private static ResourceLocation bannerFor(String playerName) {
        if (playerName.equalsIgnoreCase("zxcg0t1a")) return BANNER_EMO;
        if (playerName.equalsIgnoreCase("MiYaZakii__")) return BANNER_HWS;
        if (playerName.equalsIgnoreCase("Scredstorm")) return BANNER_MONEY;
        if (playerName.equalsIgnoreCase("PuffyKitten9314")) return BANNER_VK;
        return null;
    }
}
