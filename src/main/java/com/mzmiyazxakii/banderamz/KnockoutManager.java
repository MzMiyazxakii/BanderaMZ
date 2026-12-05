package com.mzmiyazxakii.banderamz;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.level.BlockEvent;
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
    private static final int KNOCKOUT_TICKS = 30 * 20;
    private static final int REVIVE_TICKS = 5 * 20;
    private static final int SUICIDE_TICKS = 3 * 20;
    private static final int SUICIDE_HEARTBEAT_TIMEOUT = 5;
    private static final float KNOCKOUT_HEALTH = 1.0F;
    private static final String PERSISTENT_KNOCKOUT_TICKS = "banderamz_knockout_remaining";

    private static final Map<UUID, Knockout> KNOCKED = new HashMap<>();
    private static final Map<UUID, Integer> SUICIDE_HOLD = new HashMap<>();
    private static final Map<UUID, Long> SUICIDE_HEARTBEAT = new HashMap<>();
    private static final Set<UUID> FORCED_DEATH = new HashSet<>();
    private static final DustParticleOptions BLOOD_PARTICLE =
            new DustParticleOptions(new Vector3f(0.85F, 0.015F, 0.015F), 1.15F);

    private KnockoutManager() {}

    private static final class Knockout {
        int remaining = KNOCKOUT_TICKS;
        UUID helper;
        int reviveProgress;
        int lastSentSecond = -1;
        Vec3 waterLockPosition;
    }

    private static void applyKnockoutState(ServerPlayer player) {
        player.setSwimming(false);
        player.setPose(Pose.SWIMMING);
        player.setSprinting(false);
        player.stopUsingItem();
        if (!player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                || player.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() < 4
                || player.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration() < 30) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4, false, false, true));
        }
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
        // Lava is always fatal: do not intercept lethal lava damage with knockout.
        if (player.isInLava()) return;
        if (player.getHealth() > event.getAmount()) return;

        event.setCanceled(true);
        player.setHealth(KNOCKOUT_HEALTH);
        Knockout data = new Knockout();
        KNOCKED.put(player.getUUID(), data);
        // Immediately drop every mob's current aggro on the newly downed player.
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(32.0D), candidate -> candidate.getTarget() == player)) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        player.getPersistentData().putInt(PERSISTENT_KNOCKOUT_TICKS, data.remaining);
        applyKnockoutState(player);
        KnockoutNetwork.sendState(player, true, 30);
        player.displayClientMessage(Component.literal("Вы в тяжёлом состоянии."), true);
    }

    // Hostile mobs must not reacquire a player while that player is knocked out.
    @SubscribeEvent
    public static void onMobTargetChange(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof ServerPlayer player
                && KNOCKED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onKnockedHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && KNOCKED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    // Block eating/drinking item use, block interaction, and entity interaction.
    @SubscribeEvent
    public static void onKnockedRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (KNOCKED.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockedRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (KNOCKED.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockedLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (KNOCKED.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockedEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (KNOCKED.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockedEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (KNOCKED.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockedAttack(AttackEntityEvent event) {
        if (KNOCKED.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockedBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && KNOCKED.containsKey(event.getPlayer().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onKnockedBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && KNOCKED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (KNOCKED.containsKey(event.getPlayer().getUUID())) event.setCanceled(true);
    }

    // Revive interaction is deliberately allowed for a standing helper.
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer helper)
                || !(event.getTarget() instanceof ServerPlayer target)
                || helper == target || !helper.isCrouching()
                || KNOCKED.containsKey(helper.getUUID())) return;
        Knockout data = KNOCKED.get(target.getUUID());
        if (data == null || data.helper != null || helper.distanceToSqr(target) > 16.0D) return;
        data.helper = helper.getUUID();
        data.reviveProgress = 0;
        helper.displayClientMessage(Component.literal("Вы помогаете поднять игрока. Не отходите."), true);
        target.displayClientMessage(Component.literal("Вас пытаются поднять!"), true);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();
        Knockout data = KNOCKED.get(id);
        if (data == null && player.getPersistentData().contains(PERSISTENT_KNOCKOUT_TICKS)) {
            data = new Knockout();
            data.remaining = Math.max(1, Math.min(KNOCKOUT_TICKS,
                    player.getPersistentData().getInt(PERSISTENT_KNOCKOUT_TICKS)));
            KNOCKED.put(id, data);
        }
        if (data != null) {
            player.setHealth(KNOCKOUT_HEALTH);
            applyKnockoutState(player);
            KnockoutNetwork.sendState(player, true, Math.max(1, (data.remaining + 19) / 20));
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        Knockout data = KNOCKED.get(id);
        if (data != null) {
            event.getEntity().getPersistentData().putInt(PERSISTENT_KNOCKOUT_TICKS, data.remaining);
            // Keep the knockout record while the player is offline. The countdown pauses.
        }
        FORCED_DEATH.remove(id);
        SUICIDE_HOLD.remove(id);
        SUICIDE_HEARTBEAT.remove(id);
        for (Knockout other : KNOCKED.values()) {
            if (id.equals(other.helper)) {
                other.helper = null;
                other.reviveProgress = 0;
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
        SUICIDE_HOLD.putIfAbsent(id, 0);
        SUICIDE_HEARTBEAT.put(id, player.serverLevel().getGameTime());
    }

    private static void finishKnockoutDeath(ServerPlayer player) {
        UUID id = player.getUUID();
        SUICIDE_HOLD.remove(id);
        SUICIDE_HEARTBEAT.remove(id);
        player.getPersistentData().remove(PERSISTENT_KNOCKOUT_TICKS);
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
            if (victim == null) continue;

            Knockout data = entry.getValue();
            applyKnockoutState(victim);
            // Lock the downed player to one position while submerged.
            if (victim.isInWater()) {
                if (data.waterLockPosition == null) data.waterLockPosition = victim.position();
                Vec3 lock = data.waterLockPosition;
                victim.teleportTo(lock.x, lock.y, lock.z);
                victim.setDeltaMovement(Vec3.ZERO);
                victim.hurtMarked = true;
            } else {
                data.waterLockPosition = null;
            }
            victim.getPersistentData().putInt(PERSISTENT_KNOCKOUT_TICKS, data.remaining);

            // Red dust particles around the downed player are emitted by the server,
            // so every tracking client sees the same blood effect.
            if (data.remaining % 5 == 0) {
                Vec3 pos = victim.position();
                victim.serverLevel().sendParticles(BLOOD_PARTICLE,
                        pos.x, pos.y + 0.12D, pos.z, 5, 0.28D, 0.06D, 0.28D, 0.015D);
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
                        victim.getPersistentData().remove(PERSISTENT_KNOCKOUT_TICKS);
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
            victim.getPersistentData().putInt(PERSISTENT_KNOCKOUT_TICKS, data.remaining);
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
