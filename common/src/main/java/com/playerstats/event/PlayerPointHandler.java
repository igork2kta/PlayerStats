package com.playerstats.event;

import com.playerstats.Config;
import com.playerstats.PlayerStats;
import com.playerstats.platform.Services;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class PlayerPointHandler {

    private static final String LAST_POINT_DAY_TAG = "PlayerStatsLastPointDay";
    private static final String DAILY_POINTS_COUNT_TAG = "PlayerStatsDailyPoints";

    public static void copyPersistentData(Player original, Player target) {
        CompoundTag originalData = Services.PLATFORM.getPersistentData(original);
        CompoundTag targetData = Services.PLATFORM.getPersistentData(target);
        if (originalData.contains(LAST_POINT_DAY_TAG)) {
            targetData.putLong(LAST_POINT_DAY_TAG, originalData.getLong(LAST_POINT_DAY_TAG));
        }
        if (originalData.contains(DAILY_POINTS_COUNT_TAG)) {
            targetData.putInt(DAILY_POINTS_COUNT_TAG, originalData.getInt(DAILY_POINTS_COUNT_TAG));
        }
    }

    public static void handleMobKilled(LivingEntity mob, DamageSource damageSource) {
        if (mob == null || damageSource == null) return;
        if (!(damageSource.getEntity() instanceof ServerPlayer player)) return;

        int totalKills = player.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS));

        if (totalKills > 0 && (totalKills == 100 || totalKills % 1000 == 0)) {
            player.sendSystemMessage(Component.translatable("event.playerstats.mobs_killed", totalKills));
            givePoint(player, true);
        }

        double baseChance = 0.0;

        if (isProgressiveBossesInstalled()) {
            if (String.valueOf(mob.getType()).contains("wither") && !String.valueOf(mob.getType()).contains("skeleton")) {
                baseChance = Config.WITHER_CHANCE.get();

                if (Config.DEBUG_MODE.get()) {
                    PlayerStats.LOGGER.info("Wither killed via Progressive Bosses!");
                    player.sendSystemMessage(Component.literal("PlayerStatsDebug: Wither killed via Progressive Bosses!"));
                }

                processChance(player, baseChance);
                return;
            }
        }

        if (mob.getType() == EntityType.WITHER) {
            baseChance = Config.WITHER_CHANCE.get();
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("Wither killed!");
                player.sendSystemMessage(Component.literal("PlayerStatsDebug: Wither killed!"));
            }
        } else if (mob.getType() == EntityType.ENDER_DRAGON) {
            baseChance = Config.ENDER_DRAGON_CHANCE.get();
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("Ender dragon killed!");
                player.sendSystemMessage(Component.literal("PlayerStatsDebug: Ender dragon killed!"));
            }
        } else if (mob.getType() == EntityType.WARDEN) {
            baseChance = Config.WARDEN_CHANCE.get();
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("Warden killed!");
                player.sendSystemMessage(Component.literal("PlayerStatsDebug: Warden killed!"));
            }
        } else if (mob.getType() == EntityType.ELDER_GUARDIAN) {
            baseChance = Config.ELDER_GUARDIAN_CHANCE.get();
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("Elder guardian killed!");
                player.sendSystemMessage(Component.literal("PlayerStatsDebug: Elder guardian killed!"));
            }
        } else if (mob.getMaxHealth() >= Config.HIGH_HEALTH.get()) {
            baseChance = Config.HIGH_HEALTH_CHANCE.get();
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("High health mob killed {}", mob.getType());
                player.sendSystemMessage(Component.literal(String.format("PlayerStatsDebug: High health mob killed %s", mob.getType())));
            }
        }

        if (Config.getCustomMobChances().containsKey(mob.getType().getDescriptionId())) {
            baseChance = Config.getCustomMobChances().get(mob.getType().getDescriptionId());
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("Custom mob killed: {}", mob.getType());
                player.sendSystemMessage(Component.literal(String.format("PlayerStatsDebug: Custom mob killed: %s", mob.getType())));
            }
        }

        if (baseChance == 0.0) {
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("Mob killed with no point chance: {}", mob.getType());
                player.sendSystemMessage(Component.literal(String.format("PlayerStatsDebug: Mob killed with no point chance: %s", mob.getType())));
            }
            return;
        }

        processChance(player, baseChance);
    }

    private static void processChance(ServerPlayer player, double baseChance) {
        if (Config.DEBUG_MODE.get()) {
            PlayerStats.LOGGER.info("Point chance: {}", baseChance);
            player.sendSystemMessage(Component.literal(String.format("PlayerStatsDebug: Point chance: %s", baseChance)));
        }

        if (player.level().random.nextDouble() < baseChance) {
            givePoint(player, false);
        }
    }

    private static void givePoint(ServerPlayer player, boolean bypassDailyLimit) {
        if (!bypassDailyLimit) {
            int maxPointsPerDay = Config.MAX_POINTS_PER_DAY.get();
            if (maxPointsPerDay > 0) {
                long currentDay = player.level().getDayTime() / 24000L;
                CompoundTag data = Services.PLATFORM.getPersistentData(player);
                long lastDay = data.contains(LAST_POINT_DAY_TAG) ? data.getLong(LAST_POINT_DAY_TAG) : -1L;
                int pointsToday = (lastDay == currentDay) ? data.getInt(DAILY_POINTS_COUNT_TAG) : 0;

                if (pointsToday >= maxPointsPerDay) {
                    if (Config.DEBUG_MODE.get()) {
                        PlayerStats.LOGGER.info("Player {} already reached daily point limit ({}/{}), ignoring.",
                                player.getName().getString(), pointsToday, maxPointsPerDay);
                        player.sendSystemMessage(Component.literal(String.format(
                                "PlayerStatsDebug: Player %s already reached daily point limit (%d/%d), ignoring.",
                                player.getName().getString(), pointsToday, maxPointsPerDay)));
                    }
                    return;
                }

                data.putLong(LAST_POINT_DAY_TAG, currentDay);
                data.putInt(DAILY_POINTS_COUNT_TAG, pointsToday + 1);
            }
        }

        PlayerAttributePersistence.addPoints(player, 1);
    }

    public static boolean isProgressiveBossesInstalled() {
        if (Services.PLATFORM.isModLoaded("progressivebosses")) {
            if (Config.DEBUG_MODE.get()) {
                PlayerStats.LOGGER.info("Progressive Bosses mod detected!");
            }
            return true;
        }
        return false;
    }
}
