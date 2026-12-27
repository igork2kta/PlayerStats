package com.playerstats.event;

import com.playerstats.ModAttributes;
import com.playerstats.entities.goals.DefendOwnerTargetGoal;
import com.playerstats.entities.goals.FollowOwnerGoal;
import com.playerstats.entities.goals.PatrolGoal;
import com.playerstats.items.ModItems;
import com.playerstats.mixin.MobAccessor;
import com.playerstats.platform.Services;
import com.playerstats.sounds.ModSounds;
import com.playerstats.util.ModDataComponents;
import com.playerstats.util.UniqueAbilitiesUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.*;

public class ModAbilityEvents {

    private static final Map<AbstractHorse, BlockPos> lastHorsePositions = new WeakHashMap<>();
    private static final Map<UUID, Long> howlCooldowns = new HashMap<>();

    public static void resetHowlCooldowns(ServerPlayer owner) {
        if (owner == null || owner.level().getServer() == null) return;
        UUID ownerId = owner.getUUID();
        howlCooldowns.keySet().removeIf(wolfId -> UniqueAbilitiesUtils.isEntityOwnedBy(owner.level().getServer(), wolfId, ownerId));
    }

    public static void handleAnimalTame(LivingEntity animal, LivingEntity tamer) {
        if (animal instanceof AbstractHorse horse && tamer != null) {
            Services.PLATFORM.getPersistentData(horse).store("Owner", UUIDUtil.CODEC, tamer.getUUID());
        }
    }

    public static void handleEntityJoin(Entity entity, Level level) {
        if (level.isClientSide()) return;
        if (entity instanceof AbstractHorse horse) {
            ((MobAccessor) horse).playerstats$getGoalSelector().addGoal(5, new FollowOwnerGoal(horse));
        }
        if (entity instanceof IronGolem golem) {
            ((MobAccessor) golem).playerstats$getTargetSelector().addGoal(1, new DefendOwnerTargetGoal(golem));
            ((MobAccessor) golem).playerstats$getGoalSelector().addGoal(2, new FollowOwnerGoal(golem));
            ((MobAccessor) golem).playerstats$getGoalSelector().addGoal(3, new PatrolGoal(golem, 1.0D, 16.0D));
        }
        if (entity instanceof Wolf wolf) {
            ((MobAccessor) wolf).playerstats$getGoalSelector().addGoal(5, new PatrolGoal(wolf, 1.0D, 16.0D));
        }
    }

    public static void handleHorseTick(LivingEntity entity) {
        if (!(entity instanceof AbstractHorse horse)) return;

        Level level = horse.level();
        if (level.isClientSide() || !horse.onGround()) return;

        AttributeInstance attr = horse.getAttribute(ModAttributes.FROST_WALKER);
        if (attr == null || attr.getValue() != 1.0D) return;

        BlockPos currentPos = horse.blockPosition();
        BlockPos lastPos = lastHorsePositions.get(horse);

        boolean hasMoved = !currentPos.equals(lastPos);
        boolean shouldRefreshStill = (level.getGameTime() % 20 == 0);

        if (hasMoved || shouldRefreshStill) {
            lastHorsePositions.put(horse, currentPos);
            applyFrostWalker(horse, level, currentPos, 1);
        }
    }

    public static void handleMobDrops(LivingEntity entity, Collection<ItemEntity> drops) {
        AttributeInstance revivable = entity.getAttribute(ModAttributes.REBIRTH);
        if (revivable != null && revivable.getValue() == 1.0D) {
            ItemStack soulFragment = new ItemStack(ModItems.SOUL_FRAGMENT.get());
            if (entity instanceof ServerPlayer player) {
                TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
                player.saveWithoutId(output);
                CompoundTag soulData = output.buildResult();
                soulData.putString("id", "minecraft:player");
                soulData.putString("UUID", player.getUUID().toString());
                soulData.putString("StoredEntityName", player.getDisplayName().getString());
                soulFragment.set(ModDataComponents.STORED_ENTITY.get(), soulData);
            } else {
                TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
                entity.save(output);
                CompoundTag soulData = output.buildResult();
                soulData.putString("StoredEntityName", entity.getDisplayName().getString());
                soulFragment.set(ModDataComponents.STORED_ENTITY.get(), soulData);
            }

            ItemEntity drop = new ItemEntity(entity.level(),
                    entity.getX(), entity.getY(), entity.getZ(),
                    soulFragment);

            drops.add(drop);
        }
    }

    public static void handleWolfCombat(Wolf wolf, LivingEntity target) {
        if (target == null || !wolf.isAlive() || wolf.level().isClientSide()) return;

        LivingEntity owner = wolf.getOwner();
        if (owner == null && wolf.level() instanceof ServerLevel sl) {
            CompoundTag data = Services.PLATFORM.getPersistentData(wolf);
            if (data.contains("Owner")) {
                data.read("Owner", UUIDUtil.CODEC).ifPresent(uuid -> {
                    // find player by uuid if online
                });
            }
        }
        if (owner != null && owner == target) return;

        var attrInstance = wolf.getAttribute(ModAttributes.HOWL_BUFF);
        if (attrInstance == null || attrInstance.getValue() <= 0.0D) return;

        int level = Math.max(1, Math.min(3, (int) Math.round(attrInstance.getValue())));

        Long lastHowl = howlCooldowns.get(wolf.getUUID());
        long cooldownTicks = 20L * Math.max(60, 240 - level * 60); // Nível 1: 180s, Nível 2: 120s, Nível 3: 60s
        if (lastHowl != null && wolf.level().getGameTime() - lastHowl < cooldownTicks) return;

        howlCooldowns.put(wolf.getUUID(), wolf.level().getGameTime());

        double howlRadius = 4.0D + (level * 4.0D); // 8, 12, 16 blocos
        int durationTicks = 20 * (15 + level * 15); // 30s, 45s, 60s
        int amplifier = level >= 3 ? 1 : 0; // Nível 3 confere efeito nível II (amplifier 1)

        // Buff no próprio lobo
        wolf.addEffect(new MobEffectInstance(MobEffects.STRENGTH, durationTicks, amplifier));
        wolf.addEffect(new MobEffectInstance(MobEffects.SPEED, durationTicks, amplifier));
        wolf.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, durationTicks, amplifier));

        // Buff nos lobos aliados no raio de alcance
        List<Wolf> allies = wolf.level().getEntitiesOfClass(Wolf.class,
                wolf.getBoundingBox().inflate(howlRadius),
                w -> w.isAlive() && w != wolf);

        for (Wolf ally : allies) {
            ally.addEffect(new MobEffectInstance(MobEffects.STRENGTH, durationTicks, amplifier));
            ally.addEffect(new MobEffectInstance(MobEffects.SPEED, durationTicks, amplifier));
            ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, durationTicks, amplifier));
        }

        // Buff no dono caso esteja vivo e próximo
        if (owner instanceof Player playerOwner && playerOwner.isAlive() && wolf.distanceToSqr(playerOwner) <= (howlRadius * 2) * (howlRadius * 2)) {
            playerOwner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, durationTicks, amplifier));
            playerOwner.addEffect(new MobEffectInstance(MobEffects.SPEED, durationTicks, amplifier));
            playerOwner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, durationTicks, amplifier));
        }

        // Partículas místicas de alma
        if (wolf.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL, wolf.getX(), wolf.getY() + 0.6, wolf.getZ(),
                    25 + level * 10, 0.4, 0.5, 0.4, 0.05);
        }

        // Som do uivo do lobo
        wolf.playSound(ModSounds.WOLF_HOWL.get(), 1.4F, 1.0F);
    }

    public static void handleWolfTargetChange(LivingEntity entity, LivingEntity newTarget) {
        if (entity instanceof Wolf wolf && newTarget != null) {
            handleWolfCombat(wolf, newTarget);
        }
    }

    public static void handleWolfDamage(LivingEntity entity, DamageSource source) {
        if (entity instanceof Wolf wolf && source.getEntity() instanceof LivingEntity attacker) {
            handleWolfCombat(wolf, attacker);
        } else if (source.getEntity() instanceof Wolf wolf && entity != null) {
            handleWolfCombat(wolf, entity);
        }
    }

    public static void applyFrostWalker(AbstractHorse horse, Level level, BlockPos pos, int levelFrost) {
        if (!horse.onGround()) return;

        BlockState frostedIce = Blocks.FROSTED_ICE.defaultBlockState();
        float radius = Math.min(16, 2 + levelFrost);

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (BlockPos blockpos : BlockPos.betweenClosed(pos.offset((int) -radius, -1, (int) -radius), pos.offset((int) radius, -1, (int) radius))) {
            if (blockpos.closerToCenterThan(horse.position(), radius)) {
                mutable.set(blockpos.getX(), blockpos.getY() + 1, blockpos.getZ());
                if (level.getBlockState(mutable).isAir()) {
                    BlockState state = level.getBlockState(blockpos);
                    if (state.getBlock() == Blocks.WATER
                            && state.getValue(LiquidBlock.LEVEL) == 0
                            && frostedIce.canSurvive(level, blockpos)
                            && level.isUnobstructed(frostedIce, blockpos, CollisionContext.empty())) {
                        level.setBlockAndUpdate(blockpos, frostedIce);
                        level.scheduleTick(blockpos, Blocks.FROSTED_ICE, Mth.nextInt(horse.getRandom(), 60, 120));
                    }
                }
            }
        }
    }
}
