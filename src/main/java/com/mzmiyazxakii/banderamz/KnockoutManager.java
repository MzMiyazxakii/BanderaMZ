package com.mzmiyazxakii.banderamz;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;

@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KnockoutManager {
    private static final int KNOCKOUT_TICKS = 60 * 20;
    private static final int REVIVE_TICKS = 5 * 20;
    private static final int SUICIDE_TICKS = 3 * 20;
    private static final int SUICIDE_HEARTBEAT_TIMEOUT = 5;
    private static final float KNOCKOUT_HEALTH = 1.0F;

    private static final Map<UUID, Knockout> KNOCKED = new HashMap<>();
    private static final Map<UUID, Integer> SUICIDE_HOLD = new HashMap<>();
    private static final Map<UUID, Long> SUICIDE_HEARTBEAT = new HashMap<>();
    private static final Set<UUID> FORCED_DEATH = new HashSet<>();

    private KnockoutManager() {}

    private static final class Knockout {
        int remaining = KNOCKOUT_TICKS;
        UUID helper;
        int reviveProgress;
        int lastSentSecond = -1;
    }

    @SubscribeEvent
    public static void onLethalDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (FORCED_DEATH.remove(player.getUUID())) return;
        if (KNOCKED.containsKey(player.getUUID())) {
            event.setCanceled(true);
            return;
        }
        if (player.isCreative() || player.isSpectator() || player.isInvulnerable()) return;
        if (player.getHealth() > event.getAmount()) return;

        event.setCanceled(true);
        player.setHealth(KNOCKOUT_HEALTH);
        // Set the crawl/swimming pose once on entering knockout. Re-applying it
        // every tick fights vanilla's pose updates and causes visible jitter.
        // Pose.SWIMMING with the swimming flag OFF is the vanilla ground-crawl
        // pose. Setting the swimming flag ON makes the renderer rotate the
        // whole player as if actually swimming in water.
        player.setSwimming(false);
        player.setPose(Pose.SWIMMING);
        player.setSprinting(false);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2, false, false, true));
        KNOCKED.put(player.getUUID(), new Knockout());
        KnockoutNetwork.sendState(player, true, 60);
        player.displayClientMessage(Component.literal("Вы в тяжёлом состоянии."), true);
    }

    @SubscribeEvent
    public static void onKnockedHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && KNOCKED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (KNOCKED.containsKey(event.getPlayer().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer helper)
                || !(event.getTarget() instanceof ServerPlayer target)
                || helper == target || !helper.isCrouching()) return;
        Knockout data = KNOCKED.get(target.getUUID());
        if (data == null || data.helper != null || helper.distanceToSqr(target) > 16.0D) return;
        data.helper = helper.getUUID();
        data.reviveProgress = 0;
        helper.displayClientMessage(Component.literal("Вы помогаете поднять игрока. Не отходите."), true);
        target.displayClientMessage(Component.literal("Вас пытаются поднять!"), true);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        KNOCKED.remove(id);
        FORCED_DEATH.remove(id);
        SUICIDE_HOLD.remove(id);
        SUICIDE_HEARTBEAT.remove(id);
        for (Knockout data : KNOCKED.values()) {
            if (id.equals(data.helper)) {
                data.helper = null;
                data.reviveProgress = 0;
            }
        }
    }

    public static void setSuicideKey(ServerPlayer player, boolean held) {
        UUID id = player.getUUID();
        if (!KNOCKED.containsKey(id) || !held) {
            SUICIDE_HOLD.remove(id);
            SUICIDE_HEARTBEAT.remove(id);
            return;
        }

        // The client sends a small heartbeat while Q remains physically held.
        // A dropped packet cannot reset the counter; a real release or timeout can.
        SUICIDE_HOLD.putIfAbsent(id, 0);
        SUICIDE_HEARTBEAT.put(id, player.serverLevel().getGameTime());
    }

    private static void finishKnockoutDeath(ServerPlayer player) {
        UUID id = player.getUUID();
        SUICIDE_HOLD.remove(id);
        SUICIDE_HEARTBEAT.remove(id);
        KnockoutNetwork.sendState(player, false, 0);
        FORCED_DEATH.add(id);
        player.kill();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long gameTime = server.overworld().getGameTime();
        Iterator<Map.Entry<UUID, Knockout>> iterator = KNOCKED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Knockout> entry = iterator.next();
            ServerPlayer victim = server.getPlayerList().getPlayer(entry.getKey());
            if (victim == null) {
                iterator.remove();
                SUICIDE_HOLD.remove(entry.getKey());
                SUICIDE_HEARTBEAT.remove(entry.getKey());
                continue;
            }

            Knockout data = entry.getValue();
            if (victim.isSwimming()) victim.setSwimming(false);
            if (victim.getPose() != Pose.SWIMMING) victim.setPose(Pose.SWIMMING);
            victim.setSprinting(false);
            if (!victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                    || victim.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration() < 30) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2, false, false, true));
            }

            Integer held = SUICIDE_HOLD.get(victim.getUUID());
            Long heartbeat = SUICIDE_HEARTBEAT.get(victim.getUUID());
            if (held != null) {
                if (heartbeat == null || gameTime - heartbeat > SUICIDE_HEARTBEAT_TIMEOUT) {
                    SUICIDE_HOLD.remove(victim.getUUID());
                    SUICIDE_HEARTBEAT.remove(victim.getUUID());
                } else {
                    int next = held + 1;
                    SUICIDE_HOLD.put(victim.getUUID(), next);
                    if (next >= SUICIDE_TICKS) {
                        SUICIDE_HOLD.remove(victim.getUUID());
                        SUICIDE_HEARTBEAT.remove(victim.getUUID());
                        iterator.remove();
                        finishKnockoutDeath(victim);
                        continue;
                    }
                }
            }

            if (data.helper != null) {
                ServerPlayer helper = server.getPlayerList().getPlayer(data.helper);
                if (helper != null && helper.isAlive() && helper.isCrouching()
                        && helper.distanceToSqr(victim) <= 16.0D) {
                    data.reviveProgress++;
                    if (data.reviveProgress >= REVIVE_TICKS) {
                        helper.sendSystemMessage(Component.literal("Игрок поднят."));
                        victim.sendSystemMessage(Component.literal("Вас подняли."));
                        victim.setHealth(KNOCKOUT_HEALTH);
                        victim.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                        victim.setSwimming(false);
                        victim.setPose(Pose.STANDING);
                        iterator.remove();
                        SUICIDE_HOLD.remove(victim.getUUID());
                        SUICIDE_HEARTBEAT.remove(victim.getUUID());
                        KnockoutNetwork.sendState(victim, false, 0);
                        continue;
                    }
                } else {
                    data.helper = null;
                    data.reviveProgress = 0;
                    if (helper != null) helper.sendSystemMessage(Component.literal("Подъём прерван."));
                }
            }

            data.remaining--;
            int seconds = Math.max(0, (data.remaining + 19) / 20);
            if (seconds != data.lastSentSecond) {
                data.lastSentSecond = seconds;
                KnockoutNetwork.sendState(victim, true, seconds);
            }
            if (data.remaining <= 0) {
                iterator.remove();
                finishKnockoutDeath(victim);
            }
        }
    }
}
