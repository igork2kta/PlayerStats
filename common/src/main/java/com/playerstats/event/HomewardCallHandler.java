package com.playerstats.event;

import com.playerstats.Config;
import com.playerstats.ModAttributes;
import com.playerstats.PlayerStats;
import com.playerstats.network.PacketHandler;
import com.playerstats.network.SyncHomewardCallStatusPacket;
import com.playerstats.platform.Services;
import com.playerstats.util.AttributeUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class HomewardCallHandler {

    public static final String NBT_HOMEWARD_COOLDOWN = "HomewardCallCooldown";
    public static final int BASE_XP_COST = 15;
    public static final int MAX_DISTANCE_CAP = 50000;

    public static void activateAbility(ServerPlayer player) {
        double abilityValue = AttributeUtils.getAttributeValue(player, ModAttributes.HOMEWARD_CALL);
        int level = (int) Math.round(abilityValue);
        if (level <= 0) {
            player.sendSystemMessage(Component.translatable("gui.playerstats.homeward_call_locked")
                    .withStyle(ChatFormatting.RED));
            return;
        }

        CompoundTag data = Services.PLATFORM.getPersistentData(player);
        int currentCooldown = data.getInt(NBT_HOMEWARD_COOLDOWN);
        if (currentCooldown > 0) {
            int remainingSeconds = (currentCooldown + 19) / 20;
            player.displayClientMessage(Component.translatable("gui.playerstats.homeward_call_cooldown", formatTime(remainingSeconds))
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        // Resolve o ponto de renascimento (cama/âncora válida ou spawn do mundo), sem consumir carga da âncora
        DimensionTransition transition = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
        ServerLevel targetLevel = transition.newLevel();
        Vec3 targetPos = transition.pos();

        boolean isInterdimensional = !player.level().dimension().equals(targetLevel.dimension())
                || player.level().dimension().equals(Level.NETHER)
                || player.level().dimension().equals(Level.END);

        if (isInterdimensional) {
            if (level < 5) {
                player.sendSystemMessage(Component.translatable("gui.playerstats.homeward_call_dimension_locked")
                        .withStyle(ChatFormatting.RED));
                return;
            }

            int levelCost = Config.HOMEWARD_CALL_INTERDIMENSIONAL_LEVEL_COST.get();
            if (!player.isCreative() && player.experienceLevel < levelCost) {
                player.sendSystemMessage(Component.translatable("gui.playerstats.homeward_call_no_xp_levels", levelCost)
                        .withStyle(ChatFormatting.RED));
                return;
            }

            if (!player.isCreative() && levelCost > 0) {
                player.giveExperienceLevels(-levelCost);
            }

            performTeleport(player, transition, data);
            player.sendSystemMessage(Component.translatable("gui.playerstats.homeward_call_activated_levels", levelCost)
                    .withStyle(ChatFormatting.AQUA));
            return;
        }

        double distance = player.position().distanceTo(targetPos);
        int roundedDistance = (int) Math.round(distance);
        double maxRange = getMaxRangeForLevel(level);

        if (distance > maxRange) {
            player.sendSystemMessage(Component.translatable("gui.playerstats.homeward_call_out_of_range", roundedDistance, (int) maxRange)
                    .withStyle(ChatFormatting.RED));
            return;
        }

        int xpCost = calculateXpPointCost(distance);
        int approxLevels = getApproximateLevels(xpCost);
        if (!player.isCreative() && getTotalExperiencePoints(player) < xpCost) {
            player.sendSystemMessage(Component.translatable("gui.playerstats.homeward_call_no_xp_points", xpCost, approxLevels, roundedDistance)
                    .withStyle(ChatFormatting.RED));
            return;
        }

        if (!player.isCreative() && xpCost > 0) {
            player.giveExperiencePoints(-xpCost);
        }

        performTeleport(player, transition, data);
        player.sendSystemMessage(Component.translatable("gui.playerstats.homeward_call_activated_points", xpCost)
                .withStyle(ChatFormatting.AQUA));
    }

    public static void resetCooldown(ServerPlayer player) {
        CompoundTag data = Services.PLATFORM.getPersistentData(player);
        data.putInt(NBT_HOMEWARD_COOLDOWN, 0);
    }

    public static void handlePlayerTick(Player player) {
        if (player.level().isClientSide()) return;

        CompoundTag data = Services.PLATFORM.getPersistentData(player);
        int cooldown = data.getInt(NBT_HOMEWARD_COOLDOWN);
        if (cooldown > 0) {
            data.putInt(NBT_HOMEWARD_COOLDOWN, cooldown - 1);
        }
    }

    public static double getMaxRangeForLevel(int level) {
        return switch (level) {
            case 1 -> 2000.0D;
            case 2 -> 10000.0D;
            case 3 -> 50000.0D;
            default -> Double.POSITIVE_INFINITY;
        };
    }

    public static int calculateXpPointCost(double distance) {
        int xpPer10Blocks = Config.HOMEWARD_CALL_XP_PER_10_BLOCKS.get();
        int rawCost = BASE_XP_COST + ((int) Math.floor(distance / 10.0D)) * xpPer10Blocks;
        int maxCostCap = BASE_XP_COST + (MAX_DISTANCE_CAP / 10) * xpPer10Blocks;
        return Math.min(rawCost, maxCostCap);
    }

    public static int getApproximateLevels(int xpPoints) {
        if (xpPoints <= 0) return 0;
        int level = 0;
        int accumulated = 0;
        while (true) {
            int xpForNext = level >= 30 ? 112 + (level - 30) * 9 : (level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2);
            if (accumulated + xpForNext > xpPoints) {
                double fraction = (double) (xpPoints - accumulated) / xpForNext;
                return Math.max(1, (int) Math.round(level + fraction));
            }
            accumulated += xpForNext;
            level++;
        }
    }

    public static int getTotalExperiencePoints(Player player) {
        int level = player.experienceLevel;
        int pointsForLevel;
        if (level <= 16) {
            pointsForLevel = level * level + 6 * level;
        } else if (level <= 31) {
            pointsForLevel = (int) (2.5D * level * level - 40.5D * level + 360.0D);
        } else {
            pointsForLevel = (int) (4.5D * level * level - 162.5D * level + 2220.0D);
        }
        return pointsForLevel + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }

    private static void performTeleport(ServerPlayer player, DimensionTransition transition, CompoundTag data) {
        if (player.level() instanceof ServerLevel originLevel) {
            originLevel.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0D, player.getZ(), 25, 0.5D, 0.8D, 0.5D, 0.2D);
            originLevel.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.resetFallDistance();

        ServerLevel targetLevel = transition.newLevel();
        Vec3 targetPos = transition.pos();
        boolean sameDimension = player.level().dimension().equals(targetLevel.dimension());
        PlayerStats.LOGGER.info("[HomewardCall] Teleporting {} from {} ({}) to {} ({}) [sameDim={}]",
                player.getScoreboardName(),
                player.level().dimension().location(),
                player.position(),
                targetLevel.dimension().location(),
                targetPos,
                sameDimension);

        if (player.connection != null) {
            if (sameDimension) {
                boolean teleported = player.teleportTo(
                        targetLevel,
                        targetPos.x,
                        targetPos.y,
                        targetPos.z,
                        EnumSet.noneOf(RelativeMovement.class),
                        transition.yRot(),
                        transition.xRot()
                );
                if (!teleported) {
                    PlayerStats.LOGGER.warn("[HomewardCall] teleportTo returned false for {} (target={})",
                            player.getScoreboardName(), targetPos);
                }
            } else {
                var result = player.changeDimension(transition);
                if (result == null) {
                    PlayerStats.LOGGER.warn("[HomewardCall] changeDimension returned null for {} (targetDim={}, target={})",
                            player.getScoreboardName(), targetLevel.dimension().location(), targetPos);
                }
            }
        } else {
            player.setPos(targetPos.x, targetPos.y, targetPos.z);
        }

        targetLevel.sendParticles(ParticleTypes.PORTAL, targetPos.x, targetPos.y + 1.0D, targetPos.z, 30, 0.5D, 0.8D, 0.5D, 0.2D);
        targetLevel.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.1F);

        int cooldownTicks = Config.HOMEWARD_CALL_COOLDOWN_SECONDS.get() * 20;
        if (cooldownTicks > 0) {
            data.putInt(NBT_HOMEWARD_COOLDOWN, cooldownTicks);
        }
        syncStatus(player);
    }

    public static void syncStatus(ServerPlayer player) {
        double abilityValue = AttributeUtils.getAttributeValue(player, ModAttributes.HOMEWARD_CALL);
        int level = (int) Math.round(abilityValue);

        CompoundTag data = Services.PLATFORM.getPersistentData(player);
        int currentCooldownTicks = data.getInt(NBT_HOMEWARD_COOLDOWN);
        int cooldownSeconds = currentCooldownTicks > 0 ? (currentCooldownTicks + 19) / 20 : 0;

        int iceTimerTicks = data.getInt(InfiniteIceHandler.NBT_ICE_TIMER);
        int iceActiveSeconds = iceTimerTicks > 0 ? (iceTimerTicks + 19) / 20 : 0;
        int iceCooldownTicks = data.getInt(InfiniteIceHandler.NBT_ICE_COOLDOWN);
        int iceCooldownSeconds = iceCooldownTicks > 0 ? (iceCooldownTicks + 19) / 20 : 0;

        DimensionTransition transition = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
        ServerLevel targetLevel = transition.newLevel();
        Vec3 targetPos = transition.pos();

        boolean isInterdimensional = !player.level().dimension().equals(targetLevel.dimension())
                || player.level().dimension().equals(Level.NETHER)
                || player.level().dimension().equals(Level.END);

        if (isInterdimensional) {
            int levelCost = Config.HOMEWARD_CALL_INTERDIMENSIONAL_LEVEL_COST.get();
            boolean hasEnoughXp = player.isCreative() || player.experienceLevel >= levelCost;
            boolean inRange = level >= 5;
            PacketHandler.sendToClient(new SyncHomewardCallStatusPacket(
                    true, -1, levelCost, hasEnoughXp, inRange, -1, cooldownSeconds, iceActiveSeconds, iceCooldownSeconds
            ), player);
            return;
        }

        double distance = player.position().distanceTo(targetPos);
        int roundedDistance = (int) Math.round(distance);
        double maxRange = level > 0 ? getMaxRangeForLevel(level) : 2000.0D;
        int maxRangeInt = Double.isInfinite(maxRange) ? -1 : (int) maxRange;
        boolean inRange = level <= 0 || distance <= maxRange;

        int xpCost = calculateXpPointCost(distance);
        boolean hasEnoughXp = player.isCreative() || getTotalExperiencePoints(player) >= xpCost;

        PacketHandler.sendToClient(new SyncHomewardCallStatusPacket(
                false, roundedDistance, xpCost, hasEnoughXp, inRange, maxRangeInt, cooldownSeconds, iceActiveSeconds, iceCooldownSeconds
        ), player);
    }

    private static String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        if (minutes > 0) {
            return String.format("%dm %02ds", minutes, seconds);
        }
        return seconds + "s";
    }
}
