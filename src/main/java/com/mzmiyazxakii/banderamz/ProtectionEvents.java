package com.mzmiyazxakii.banderamz;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/** Server-side enforcement for PvP and restricted player commands. */
@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ProtectionEvents {
    private static final Set<String> RESTRICTED_COMMANDS = Set.of(
        "gamemode", "gm", "tp", "teleport", "give", "item", "clear",
        "summon", "kill", "effect", "enchant", "xp", "experience",
        "time", "weather", "gamerule", "difficulty", "defaultgamemode",
        "spawnpoint", "setworldspawn", "fill", "setblock", "clone",
        "forceload", "locate", "place", "damage", "attribute", "ride",
        "spectate", "execute", "function", "schedule", "data", "advancement", "recipe",\n        "worldborder", "bossbar", "team", "op", "deop", "ban", "ban-ip", "pardon", "pardon-ip",
        "kick", "whitelist", "publish", "stop", "reload", "save-all"
    );

    private ProtectionEvents() {}

    @SubscribeEvent
    public static void onPlayerAttack(LivingAttackEvent event) {
        if (!ProtectionCommands.isPvpDisabled() || !(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof Projectile projectile) {
            attacker = projectile.getOwner();
        }

        if (attacker instanceof ServerPlayer) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        if (!ProtectionCommands.isCommandLockdownEnabled()) {
            return;
        }

        if (!(event.getParseResults().getContext().getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (ProtectionCommands.isOwner(player)) {
            return;
        }

        var nodes = event.getParseResults().getContext().getNodes();
        if (nodes.isEmpty()) {
            return;
        }

        String rootCommand = nodes.get(0).getNode().getName().toLowerCase(java.util.Locale.ROOT);
        if (RESTRICTED_COMMANDS.contains(rootCommand)) {
            event.setCanceled(true);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Эта команда заблокирована владельцем сервера."
            ));
        }
    }
}
