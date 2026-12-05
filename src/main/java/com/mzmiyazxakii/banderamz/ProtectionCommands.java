package com.mzmiyazxakii.banderamz;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Owner-controlled protection settings for the personal server mod. */
@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ProtectionCommands {
    private static final String OWNER = "MiYaZakii__";

    private static boolean pvpDisabled = true;
    private static boolean commandLockdown = true;

    private ProtectionCommands() {}

    public static boolean isPvpDisabled() {
        return pvpDisabled;
    }

    public static boolean isCommandLockdownEnabled() {
        return commandLockdown;
    }

    public static boolean isOwner(ServerPlayer player) {
        return player.getGameProfile().getName().equalsIgnoreCase(OWNER);
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("bmz")
            .then(Commands.literal("pvp")
                .then(Commands.literal("on").executes(ctx -> setPvp(ctx.getSource(), true)))
                .then(Commands.literal("off").executes(ctx -> setPvp(ctx.getSource(), false)))
            )
            .then(Commands.literal("lockdown")
                .then(Commands.literal("on").executes(ctx -> setLockdown(ctx.getSource(), true)))
                .then(Commands.literal("off").executes(ctx -> setLockdown(ctx.getSource(), false)))
            )
            .then(Commands.literal("status").executes(ctx -> showStatus(ctx.getSource())))
        );
    }

    private static int setPvp(CommandSourceStack source, boolean disabled) {
        ServerPlayer player = source.getEntity() instanceof ServerPlayer p ? p : null;
        if (player == null || !isOwner(player)) {
            source.sendFailure(Component.literal("Эта команда доступна только владельцу мода."));
            return 0;
        }
        pvpDisabled = disabled;
        source.sendSuccess(() -> Component.literal("PvP " + (disabled ? "отключён." : "включён.")), true);
        return 1;
    }

    private static int setLockdown(CommandSourceStack source, boolean enabled) {
        ServerPlayer player = source.getEntity() instanceof ServerPlayer p ? p : null;
        if (player == null || !isOwner(player)) {
            source.sendFailure(Component.literal("Эта команда доступна только владельцу мода."));
            return 0;
        }
        commandLockdown = enabled;
        source.sendSuccess(() -> Component.literal("Блокировка чит-команд " + (enabled ? "включена." : "отключена.")), true);
        return 1;
    }

    private static int showStatus(CommandSourceStack source) {
        ServerPlayer player = source.getEntity() instanceof ServerPlayer p ? p : null;
        if (player == null || !isOwner(player)) {
            source.sendFailure(Component.literal("Эта команда доступна только владельцу мода."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
            "PvP: " + (pvpDisabled ? "OFF" : "ON")
                + " | Блокировка чит-команд: " + (commandLockdown ? "ON" : "OFF")
        ), false);
        return 1;
    }
}
