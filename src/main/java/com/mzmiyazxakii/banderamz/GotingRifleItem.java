package com.mzmiyazxakii.banderamz;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public final class GotingRifleItem extends Item {
    public static final int MAGAZINE_SIZE = 30;
    private static final String AMMO_TAG = "GotingaMagazine";
    private static final int FIRE_INTERVAL_TICKS = 4;
    private static final double HIT_RANGE = 32.0D;
    private static final float HIT_DAMAGE = 3.5F;

    public GotingRifleItem(Properties properties) {
        super(properties);
    }

    private static int getMagazine(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(AMMO_TAG)
            ? stack.getTag().getInt(AMMO_TAG) : MAGAZINE_SIZE;
    }

    private static void setMagazine(ItemStack stack, int amount) {
        stack.getOrCreateTag().putInt(AMMO_TAG, Math.max(0, Math.min(MAGAZINE_SIZE, amount)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isCrouching()) {
            if (!level.isClientSide) reload(stack, player);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (getMagazine(stack) <= 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.banderamz.goting_empty"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    private static void reload(ItemStack rifle, Player player) {
        int loaded = getMagazine(rifle);
        int missing = MAGAZINE_SIZE - loaded;
        if (missing <= 0) {
            player.displayClientMessage(Component.translatable("message.banderamz.goting_full"), true);
            return;
        }

        int added = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && added < missing; slot++) {
            ItemStack ammo = player.getInventory().getItem(slot);
            if (!ammo.isEmpty() && ammo.is(ModItems.GOTING_AMMO.get())) {
                int take = Math.min(missing - added, ammo.getCount());
                ammo.shrink(take);
                added += take;
            }
        }

        if (added > 0) {
            setMagazine(rifle, loaded + added);
            player.displayClientMessage(Component.translatable("message.banderamz.goting_reloaded", added, loaded + added), true);
        } else {
            player.displayClientMessage(Component.translatable("message.banderamz.goting_no_ammo"), true);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.CROSSBOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
        if (level.isClientSide || !(user instanceof Player player)) return;

        int elapsed = getUseDuration(stack) - remainingUseDuration;
        if (elapsed % FIRE_INTERVAL_TICKS != 0) return;

        int loaded = getMagazine(stack);
        if (loaded <= 0) {
            player.stopUsingItem();
            return;
        }

        setMagazine(stack, loaded - 1);
        player.setXRot(Math.max(-90.0F, player.getXRot() - 0.35F));
        level.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT,
            SoundSource.PLAYERS, 0.45F, 1.65F);

        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle();
        Vec3 end = start.add(direction.scale(HIT_RANGE));
        BlockHitResult blockHit = level.clip(new ClipContext(start, end,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDistance = blockHit.getType() == HitResult.Type.MISS
            ? HIT_RANGE * HIT_RANGE : start.distanceToSqr(blockHit.getLocation());

        AABB searchArea = player.getBoundingBox().expandTowards(direction.scale(HIT_RANGE)).inflate(1.0D);
        LivingEntity closest = null;
        Vec3 closestHit = null;
        double closestDistance = maxDistance;

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchArea,
            candidate -> candidate != player && candidate.isAlive() && candidate.isPickable())) {
            Optional<Vec3> intersection = target.getBoundingBox().inflate(0.15D).clip(start, end);
            if (intersection.isPresent()) {
                double distance = start.distanceToSqr(intersection.get());
                if (distance < closestDistance) {
                    closestDistance = distance;
                    closest = target;
                    closestHit = intersection.get();
                }
            }
        }

        if (closest != null) {
            closest.hurt(player.damageSources().playerAttack(player), HIT_DAMAGE);
            if (closestHit != null) {
                level.addParticle(ParticleTypes.CRIT, closestHit.x, closestHit.y, closestHit.z, 0.0D, 0.02D, 0.0D);
            }
        }

        if (getMagazine(stack) <= 0) player.stopUsingItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.banderamz.goting_rifle.magazine", getMagazine(stack), MAGAZINE_SIZE));
        tooltip.add(Component.translatable("item.banderamz.goting_rifle.reload_hint"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
