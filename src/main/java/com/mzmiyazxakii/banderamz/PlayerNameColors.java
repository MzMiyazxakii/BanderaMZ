package com.mzmiyazxakii.banderamz;

import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Assigns fixed scoreboard-team colors to the four named players.
 * Vanilla uses team formatting for both overhead nameplates and chat sender names.
 */
@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerNameColors {
    private static final String PURPLE_TEAM = "bmz_purple";
    private static final String BLUE_TEAM = "bmz_blue";
    private static final String RED_TEAM = "bmz_red";
    private static final String GREEN_TEAM = "bmz_green";

    private PlayerNameColors() {}

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        String name = player.getGameProfile().getName();
        ChatFormatting color = colorFor(name);
        if (color == null) {
            return;
        }

        ServerScoreboard scoreboard = server.getScoreboard();
        String teamName = teamFor(name);
        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
            team.setColor(color);
        }

        String scoreboardName = player.getScoreboardName();
        PlayerTeam currentTeam = scoreboard.getPlayersTeam(scoreboardName);
        if (currentTeam != team) {
            if (currentTeam != null) {
                scoreboard.removePlayerFromTeam(scoreboardName, currentTeam);
            }
            scoreboard.addPlayerToTeam(scoreboardName, team);
        }
    }

    public static int colorForName(String name) {\n        if (name.equalsIgnoreCase("zxcg0t1a")) return 0xFFAA00FF;\n        if (name.equalsIgnoreCase("PuffyKitten9314")) return 0xFF5555FF;\n        if (name.equalsIgnoreCase("Scredstorm")) return 0xFFFF5555;\n        if (name.equalsIgnoreCase("MiYaZakii__")) return 0xFF55FF55;\n        return -1;\n    }\n\n    private static ChatFormatting colorFor(String name) {
        if (name.equalsIgnoreCase("zxcg0t1a")) return ChatFormatting.DARK_PURPLE;
        if (name.equalsIgnoreCase("PuffyKitten9314")) return ChatFormatting.BLUE;
        if (name.equalsIgnoreCase("Scredstorm")) return ChatFormatting.RED;
        if (name.equalsIgnoreCase("MiYaZakii__")) return ChatFormatting.GREEN;
        return null;
    }

    private static String teamFor(String name) {
        if (name.equalsIgnoreCase("zxcg0t1a")) return PURPLE_TEAM;
        if (name.equalsIgnoreCase("PuffyKitten9314")) return BLUE_TEAM;
        if (name.equalsIgnoreCase("Scredstorm")) return RED_TEAM;
        return GREEN_TEAM;
    }
}
