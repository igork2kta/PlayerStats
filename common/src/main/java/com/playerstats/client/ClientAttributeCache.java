package com.playerstats.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ClientAttributeCache {
    private static int points;
    private static int abilityPoints;
    private static final Map<Integer, Map<String, Integer>> entityAbilityLevels = new HashMap<>();
    private static final Map<Integer, Set<String>> entityDisabledAbilities = new HashMap<>();
    private static final Map<Integer, Integer> entityUpgradeCounts = new HashMap<>();
    private static final Map<Integer, Map<String, Integer>> entityUpgrades = new HashMap<>();
    private static final Map<Integer, Set<String>> entityDisabledAttributes = new HashMap<>();
    private static HomewardCallStatus homewardCallStatus = null;

    public record HomewardCallStatus(
            boolean isInterdimensional,
            int distance,
            int cost,
            boolean hasEnoughXp,
            boolean inRange,
            int maxRange,
            int cooldownSeconds,
            int iceActiveSeconds,
            int iceCooldownSeconds,
            long syncedAtMillis
    ) {
        public int getRemainingCooldownSeconds() {
            if (cooldownSeconds <= 0) return 0;
            long elapsedSeconds = (System.currentTimeMillis() - syncedAtMillis) / 1000L;
            return (int) Math.max(0L, cooldownSeconds - elapsedSeconds);
        }

        public int getRemainingIceActiveSeconds() {
            if (iceActiveSeconds <= 0) return 0;
            long elapsedSeconds = (System.currentTimeMillis() - syncedAtMillis) / 1000L;
            return (int) Math.max(0L, iceActiveSeconds - elapsedSeconds);
        }

        public int getRemainingIceCooldownSeconds() {
            if (iceCooldownSeconds <= 0) return 0;
            long elapsedSeconds = (System.currentTimeMillis() - syncedAtMillis) / 1000L;
            return (int) Math.max(0L, iceCooldownSeconds - elapsedSeconds);
        }
    }

    public static void clean() {
        points = 0;
        abilityPoints = 0;
        entityAbilityLevels.clear();
        entityDisabledAbilities.clear();
        entityUpgradeCounts.clear();
        entityUpgrades.clear();
        entityDisabledAttributes.clear();
        homewardCallStatus = null;
    }

    public static void setHomewardCallStatus(HomewardCallStatus status) {
        homewardCallStatus = status;
    }

    public static HomewardCallStatus getHomewardCallStatus() {
        return homewardCallStatus;
    }

    public static void setEntityUpgrades(int entityId, int upgradeCount, Map<String, Integer> upgrades, Set<String> disabled) {
        entityUpgradeCounts.put(entityId, upgradeCount);
        entityUpgrades.put(entityId, new HashMap<>(upgrades));
        entityDisabledAttributes.put(entityId, new HashSet<>(disabled));
    }

    public static int getEntityUpgradeCount(int entityId, String attributeId) {
        Map<String, Integer> map = entityUpgrades.get(entityId);
        return map != null ? map.getOrDefault(attributeId, 0) : 0;
    }

    public static boolean isAttributeDisabled(int entityId, String attributeId) {
        Set<String> set = entityDisabledAttributes.get(entityId);
        return set != null && set.contains(attributeId);
    }

    public static boolean hasEntitySynced(int entityId) {
        return entityUpgrades.containsKey(entityId);
    }

    public static void setAbilityDisabled(int entityId, String attributeId, boolean disabled) {
        Set<String> set = entityDisabledAbilities.computeIfAbsent(entityId, k -> new HashSet<>());
        String descKey = "attribute." + attributeId.replace(':', '.');
        if (disabled) {
            set.add(attributeId);
            set.add(descKey);
        } else {
            set.remove(attributeId);
            set.remove(descKey);
        }
    }

    public static boolean isAbilityDisabled(int entityId, String key) {
        if (key == null) return false;
        Set<String> set = entityDisabledAbilities.get(entityId);
        if (set == null) return false;
        String descKey = "attribute." + key.replace(':', '.');
        return set.contains(key) || set.contains(descKey);
    }

    public static void setAbilityLevel(int entityId, String attributeId, int level) {
        String descKey = "attribute." + attributeId.replace(':', '.');
        if (level > 0) {
            setAbilityDisabled(entityId, attributeId, false);
            Map<String, Integer> map = entityAbilityLevels.computeIfAbsent(entityId, k -> new HashMap<>());
            map.put(attributeId, level);
            map.put(descKey, level);
        } else if (level == 0) {
            setAbilityDisabled(entityId, attributeId, true);
        } else {
            setAbilityDisabled(entityId, attributeId, false);
            Map<String, Integer> map = entityAbilityLevels.get(entityId);
            if (map != null) {
                map.remove(attributeId);
                map.remove(descKey);
            }
        }
    }

    public static int getAbilityLevel(int entityId, String key) {
        if (key == null) return 0;
        Map<String, Integer> map = entityAbilityLevels.get(entityId);
        if (map == null) return 0;

        Integer val = map.get(key);
        if (val != null) return val;

        if (key.startsWith("attribute.")) {
            String converted = key.substring("attribute.".length()).replaceFirst("\\.", ":");
            val = map.get(converted);
            if (val != null) return val;
        }

        String asDesc = "attribute." + key.replace(':', '.');
        return map.getOrDefault(asDesc, 0);
    }

    public static void setPoints(int pts) {
        points = pts;
    }

    public static void setAbilityPoints(int pts) {
        abilityPoints = pts;
    }

    public static int getPoints() {
        return points;
    }

    public static int getAbilityPoints() {
        return abilityPoints;
    }

    public static void setUpgradeCount(int entityId, int count) {
        entityUpgradeCounts.put(entityId, count);
    }

    public static int getUpgradeCount(int entityId) {
        return entityUpgradeCounts.getOrDefault(entityId, 0);
    }
}
