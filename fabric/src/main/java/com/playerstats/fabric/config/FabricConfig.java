package com.playerstats.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.playerstats.Config;
import com.playerstats.PlayerStats;
import com.playerstats.fabric.PlayerStatsFabric;
import com.playerstats.platform.Services;
import com.playerstats.util.AttributeUtils;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class FabricConfig implements Config.IConfigValues {

    private static final int CURRENT_CONFIG_VERSION = 1;
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private static FabricConfig instance;

    private final Path configPath;
    private ConfigData localData = new ConfigData();
    private ConfigCaches localCaches = new ConfigCaches();

    private volatile ConfigData syncedServerData = null;
    private volatile ConfigCaches syncedServerCaches = null;

    private FabricConfig(Path configPath) {
        this.configPath = configPath;
    }

    public static FabricConfig load() {
        Path path = Services.PLATFORM.getConfigDir().resolve(PlayerStats.MODID + ".json");
        FabricConfig config = new FabricConfig(path);
        instance = config;
        config.reloadConfig();
        return config;
    }

    public static FabricConfig getInstance() {
        return instance;
    }

    @Override
    public void reloadConfig() {
        boolean shouldSave = false;

        if (Files.exists(configPath)) {
            try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
                ConfigData loaded = GSON.fromJson(reader, ConfigData.class);
                if (loaded != null) {
                    loaded.ensureNonNullSections();
                    this.localData = loaded;
                } else {
                    PlayerStats.LOGGER.warn("Arquivo de configuração {} está vazio; usando valores padrão.", configPath);
                    this.localData = ConfigData.createDefault();
                    shouldSave = true;
                }
            } catch (IOException | JsonParseException e) {
                PlayerStats.LOGGER.error("Erro ao carregar configuração em {}: {}. Usando valores padrão.", configPath, e.getMessage());
                this.localData = ConfigData.createDefault();
            }
        } else {
            this.localData = ConfigData.createDefault();
            shouldSave = true;
        }

        if (localData.geral.configVersion < CURRENT_CONFIG_VERSION) {
            migrateConfig(localData);
            shouldSave = true;
        }

        clampValues(localData);
        this.localCaches = buildCaches(localData);

        if (shouldSave) {
            save();
        }

        PlayerStatsFabric.syncConfigToAllPlayers();
    }

    public String serializeLocalConfig() {
        return GSON.toJson(localData);
    }

    public static void applySyncedServerConfig(String configJson) {
        if (instance == null || configJson == null || configJson.isEmpty()) return;
        try {
            ConfigData synced = GSON.fromJson(configJson, ConfigData.class);
            if (synced != null) {
                synced.ensureNonNullSections();
                clampValues(synced);
                instance.syncedServerCaches = buildCaches(synced);
                instance.syncedServerData = synced;
            }
        } catch (JsonParseException e) {
            PlayerStats.LOGGER.warn("Falha ao aplicar configuração sincronizada do servidor: {}", e.getMessage());
        }
    }

    public static void clearSyncedServerConfig() {
        if (instance != null) {
            instance.syncedServerData = null;
            instance.syncedServerCaches = null;
        }
    }

    private ConfigData activeData() {
        ConfigData synced = syncedServerData;
        return synced != null ? synced : localData;
    }

    private ConfigCaches activeCaches() {
        ConfigCaches synced = syncedServerCaches;
        return synced != null ? synced : localCaches;
    }

    private static void migrateConfig(ConfigData data) {
        Set<String> mergedIgnored = new LinkedHashSet<>(AttributeUtils.IGNORED_ATTRIBUTES);
        for (String entry : data.attribute_settings.ignoredAttributes) {
            if (entry != null) {
                String trimmed = entry.trim();
                if (!trimmed.isEmpty()) {
                    mergedIgnored.add(trimmed);
                }
            }
        }
        data.attribute_settings.ignoredAttributes = new ArrayList<>(mergedIgnored);

        List<String> mergedIncrements = new ArrayList<>();
        Set<String> existingKeys = new HashSet<>();
        for (String entry : data.attribute_settings.customAttributeIncrement) {
            if (entry != null) {
                String trimmed = entry.trim();
                if (!trimmed.isEmpty()) {
                    mergedIncrements.add(trimmed);
                    int eqIndex = trimmed.indexOf('=');
                    if (eqIndex > 0) {
                        existingKeys.add(trimmed.substring(0, eqIndex).trim());
                    }
                }
            }
        }
        for (String defaultEntry : AttributeUtils.getDefaultCustomAttributeIncrements()) {
            int eqIndex = defaultEntry.indexOf('=');
            if (eqIndex > 0) {
                String key = defaultEntry.substring(0, eqIndex).trim();
                if (!existingKeys.contains(key)) {
                    mergedIncrements.add(defaultEntry);
                    existingKeys.add(key);
                }
            }
        }
        data.attribute_settings.customAttributeIncrement = mergedIncrements;
        data.geral.configVersion = CURRENT_CONFIG_VERSION;
    }

    private static void clampValues(ConfigData data) {
        data.geral.highHealthAmount = Math.max(1, data.geral.highHealthAmount);
        data.geral.maxPointsPerDay = Math.max(0, data.geral.maxPointsPerDay);

        data.mob_chances.witherChance = clamp(data.mob_chances.witherChance, 0.0, 1.0);
        data.mob_chances.enderDragonChance = clamp(data.mob_chances.enderDragonChance, 0.0, 1.0);
        data.mob_chances.wardenChance = clamp(data.mob_chances.wardenChance, 0.0, 1.0);
        data.mob_chances.elderGuardianChance = clamp(data.mob_chances.elderGuardianChance, 0.0, 1.0);
        data.mob_chances.highHealthChance = clamp(data.mob_chances.highHealthChance, 0.0, 1.0);

        data.experience.experienceCostIncrement = clamp(data.experience.experienceCostIncrement, 1, 999);
        data.experience.requiredXpForReset = clamp(data.experience.requiredXpForReset, 1, 999);
        data.experience.requiredXpForAbility = clamp(data.experience.requiredXpForAbility, 1, 999);

        data.attribute_boost.boostAmountMinMultiplier = clamp(data.attribute_boost.boostAmountMinMultiplier, 1, 10);
        data.attribute_boost.boostAmountMaxMultiplier = clamp(data.attribute_boost.boostAmountMaxMultiplier, 1, 10);
        data.attribute_boost.boostDurationMinMinutes = clamp(data.attribute_boost.boostDurationMinMinutes, 1, 240);
        data.attribute_boost.boostDurationMaxMinutes = clamp(data.attribute_boost.boostDurationMaxMinutes, 1, 240);

        data.homeward_call.homewardCallXpPer10Blocks = clamp(data.homeward_call.homewardCallXpPer10Blocks, 0, 100);
        data.homeward_call.homewardCallInterdimensionalLevelCost = clamp(data.homeward_call.homewardCallInterdimensionalLevelCost, 0, 100);
        data.homeward_call.homewardCallCooldownSeconds = clamp(data.homeward_call.homewardCallCooldownSeconds, 0, 86400);
    }

    private static ConfigCaches buildCaches(ConfigData data) {
        ConfigCaches caches = new ConfigCaches();

        for (String line : data.mob_chances.customMobChances) {
            if (line == null) continue;
            String[] parts = line.split("=");
            if (parts.length == 2) {
                try {
                    caches.customMobChances.put(parts[0].trim(), Double.parseDouble(parts[1].trim()));
                } catch (NumberFormatException e) {
                    PlayerStats.LOGGER.warn("Valor inválido: {}", line);
                }
            }
        }

        for (String line : data.attribute_settings.customAttributeIncrement) {
            if (line == null) continue;
            String[] parts = line.split("=");
            if (parts.length == 2) {
                try {
                    caches.customAttributeIncrement.put(parts[0].trim(), Double.parseDouble(parts[1].trim()));
                } catch (NumberFormatException e) {
                    PlayerStats.LOGGER.warn("Valor inválido de atributo: {}", line);
                }
            }
        }

        for (String line : data.attribute_settings.ignoredAttributes) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                caches.ignoredAttributes.add(trimmed);
            }
        }

        return caches;
    }

    public void save() {
        try {
            Files.createDirectories(configPath.getParent());
            try (Writer writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
                GSON.toJson(localData, writer);
            }
        } catch (IOException e) {
            PlayerStats.LOGGER.error("Erro ao salvar configuração em {}: {}", configPath, e.getMessage());
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override public boolean isDebugMode() { return localData.geral.debugMode; }
    @Override public boolean isResetOnDeath() { return activeData().geral.resetOnDeath; }
    @Override public int getHighHealth() { return activeData().geral.highHealthAmount; }
    @Override public int getMaxPointsPerDay() { return activeData().geral.maxPointsPerDay; }
    @Override public double getWitherChance() { return activeData().mob_chances.witherChance; }
    @Override public double getEnderDragonChance() { return activeData().mob_chances.enderDragonChance; }
    @Override public double getWardenChance() { return activeData().mob_chances.wardenChance; }
    @Override public double getElderGuardianChance() { return activeData().mob_chances.elderGuardianChance; }
    @Override public double getHighHealthChance() { return activeData().mob_chances.highHealthChance; }
    @Override public int getExperienceCostIncrement() { return activeData().experience.experienceCostIncrement; }
    @Override public int getRequiredXpForReset() { return activeData().experience.requiredXpForReset; }
    @Override public boolean isConsumeExperience() { return activeData().experience.consumeExperience; }
    @Override public int getRequiredXpForAbility() { return activeData().experience.requiredXpForAbility; }
    @Override public int getBoostAmountMinMultiplier() { return activeData().attribute_boost.boostAmountMinMultiplier; }
    @Override public int getBoostAmountMaxMultiplier() { return activeData().attribute_boost.boostAmountMaxMultiplier; }
    @Override public int getBoostDurationMinMinutes() { return activeData().attribute_boost.boostDurationMinMinutes; }
    @Override public int getBoostDurationMaxMinutes() { return activeData().attribute_boost.boostDurationMaxMinutes; }
    @Override public int getHomewardCallXpPer10Blocks() { return activeData().homeward_call.homewardCallXpPer10Blocks; }
    @Override public int getHomewardCallInterdimensionalLevelCost() { return activeData().homeward_call.homewardCallInterdimensionalLevelCost; }
    @Override public int getHomewardCallCooldownSeconds() { return activeData().homeward_call.homewardCallCooldownSeconds; }
    @Override public Map<String, Double> getCustomMobChances() { return activeCaches().customMobChances; }
    @Override public Map<String, Double> getCustomAttributeIncrement() { return activeCaches().customAttributeIncrement; }
    @Override public Set<String> getIgnoredAttributes() { return activeCaches().ignoredAttributes; }

    private static class ConfigCaches {
        final Map<String, Double> customMobChances = new HashMap<>();
        final Map<String, Double> customAttributeIncrement = new HashMap<>();
        final Set<String> ignoredAttributes = new HashSet<>();
    }

    public static class ConfigData {
        public GeralSection geral = new GeralSection();
        public MobChancesSection mob_chances = new MobChancesSection();
        public AttributeSettingsSection attribute_settings = new AttributeSettingsSection();
        public ExperienceSection experience = new ExperienceSection();
        public AttributeBoostSection attribute_boost = new AttributeBoostSection();
        public HomewardCallSection homeward_call = new HomewardCallSection();

        static ConfigData createDefault() {
            ConfigData defaults = new ConfigData();
            defaults.geral.configVersion = CURRENT_CONFIG_VERSION;
            defaults.attribute_settings.customAttributeIncrement = new ArrayList<>(AttributeUtils.getDefaultCustomAttributeIncrements());
            defaults.attribute_settings.ignoredAttributes = new ArrayList<>(AttributeUtils.IGNORED_ATTRIBUTES);
            return defaults;
        }

        void ensureNonNullSections() {
            if (geral == null) geral = new GeralSection();
            if (mob_chances == null) mob_chances = new MobChancesSection();
            if (mob_chances.customMobChances == null) mob_chances.customMobChances = new ArrayList<>();
            if (attribute_settings == null) attribute_settings = new AttributeSettingsSection();
            if (attribute_settings.customAttributeIncrement == null) {
                attribute_settings.customAttributeIncrement = new ArrayList<>(AttributeUtils.getDefaultCustomAttributeIncrements());
            }
            if (attribute_settings.ignoredAttributes == null) {
                attribute_settings.ignoredAttributes = new ArrayList<>(AttributeUtils.IGNORED_ATTRIBUTES);
            }
            if (experience == null) experience = new ExperienceSection();
            if (attribute_boost == null) attribute_boost = new AttributeBoostSection();
            if (homeward_call == null) homeward_call = new HomewardCallSection();
        }
    }

    public static class GeralSection {
        public int configVersion = 0;
        public boolean debugMode = false;
        public boolean resetOnDeath = false;
        public int highHealthAmount = 50;
        public int maxPointsPerDay = 1;
    }

    public static class MobChancesSection {
        public double witherChance = 0.5;
        public double enderDragonChance = 0.5;
        public double wardenChance = 0.3;
        public double elderGuardianChance = 0.5;
        public double highHealthChance = 0.05;
        public List<String> customMobChances = new ArrayList<>();
    }

    public static class AttributeSettingsSection {
        public List<String> customAttributeIncrement = new ArrayList<>();
        public List<String> ignoredAttributes = new ArrayList<>();
    }

    public static class ExperienceSection {
        public int experienceCostIncrement = 5;
        public int requiredXpForReset = 50;
        public boolean consumeExperience = true;
        public int requiredXpForAbility = 30;
    }

    public static class AttributeBoostSection {
        public int boostAmountMinMultiplier = 1;
        public int boostAmountMaxMultiplier = 3;
        public int boostDurationMinMinutes = 10;
        public int boostDurationMaxMinutes = 30;
    }

    public static class HomewardCallSection {
        public int homewardCallXpPer10Blocks = 1;
        public int homewardCallInterdimensionalLevelCost = 25;
        public int homewardCallCooldownSeconds = 1200;
    }
}
