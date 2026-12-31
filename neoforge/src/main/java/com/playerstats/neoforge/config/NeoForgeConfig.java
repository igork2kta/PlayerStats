package com.playerstats.neoforge.config;

import com.playerstats.Config;
import com.playerstats.PlayerStats;
import com.playerstats.util.AttributeUtils;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.*;

public class NeoForgeConfig implements Config.IConfigValues {

    public static final ModConfigSpec COMMON;
    public static final ModConfigSpec SERVER;

    private static final int CURRENT_CONFIG_VERSION = 1;

    public static final ModConfigSpec.BooleanValue DEBUG_MODE;
    public static final ModConfigSpec.IntValue CONFIG_VERSION;
    public static final ModConfigSpec.BooleanValue RESET_ON_DEATH;
    public static final ModConfigSpec.ConfigValue<Integer> HIGH_HEALTH;
    public static final ModConfigSpec.IntValue MAX_POINTS_PER_DAY;

    public static final ModConfigSpec.DoubleValue WITHER_CHANCE;
    public static final ModConfigSpec.DoubleValue ENDER_DRAGON_CHANCE;
    public static final ModConfigSpec.DoubleValue WARDEN_CHANCE;
    public static final ModConfigSpec.DoubleValue ELDER_GUARDIAN_CHANCE;
    public static final ModConfigSpec.DoubleValue HIGH_HEALTH_CHANCE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> CUSTOM_MOB_CHANCES;

    public static final ModConfigSpec.ConfigValue<List<? extends String>> CUSTOM_ATTRIBUTE_INCREMENT;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> IGNORED_ATTRIBUTES;

    public static final ModConfigSpec.BooleanValue CONSUME_XP;
    public static final ModConfigSpec.IntValue XP_COST_INCREMENT;
    public static final ModConfigSpec.IntValue REQUIRED_XP_FOR_RESET;
    public static final ModConfigSpec.IntValue REQUIRED_XP_FOR_ABILITY;

    public static final ModConfigSpec.IntValue BOOST_AMOUNT_MIN_MULTIPLIER;
    public static final ModConfigSpec.IntValue BOOST_AMOUNT_MAX_MULTIPLIER;
    public static final ModConfigSpec.IntValue BOOST_DURATION_MIN_MINUTES;
    public static final ModConfigSpec.IntValue BOOST_DURATION_MAX_MINUTES;

    public static final ModConfigSpec.IntValue HOMEWARD_CALL_XP_PER_10_BLOCKS;
    public static final ModConfigSpec.IntValue HOMEWARD_CALL_INTERDIMENSIONAL_LEVEL_COST;
    public static final ModConfigSpec.IntValue HOMEWARD_CALL_COOLDOWN_SECONDS;

    private static final Map<String, Double> cachedCustomMobChances = new HashMap<>();
    private static final Map<String, Double> cachedCustomAttributeIncrement = new HashMap<>();
    private static final Set<String> cachedIgnoredAttributes = new HashSet<>();

    static {
        ModConfigSpec.Builder commonBuilder = new ModConfigSpec.Builder();
        commonBuilder.comment("General configuration options").translation("playerstats.configuration.geral").push("geral");
        DEBUG_MODE = commonBuilder.comment("Activate debug mode").translation("playerstats.configuration.debug_mode").define("debugMode", false);
        commonBuilder.pop();
        COMMON = commonBuilder.build();

        ModConfigSpec.Builder serverBuilder = new ModConfigSpec.Builder();
        serverBuilder.comment("General configuration options").translation("playerstats.configuration.geral").push("geral");
        CONFIG_VERSION = serverBuilder.comment("Internal config version for automatic migrations (do not edit)").translation("playerstats.configuration.config_version").defineInRange("configVersion", 0, 0, Integer.MAX_VALUE);
        RESET_ON_DEATH = serverBuilder.comment("Reset attributes on death").translation("playerstats.configuration.reset_on_death").define("resetOnDeath", false);
        HIGH_HEALTH = serverBuilder.comment("Amount of health considered high").translation("playerstats.configuration.high_health_amount").define("highHealthAmount", 50);
        MAX_POINTS_PER_DAY = serverBuilder.comment("Maximum number of attribute points a player can earn per Minecraft day (0 = unlimited)").translation("playerstats.configuration.max_points_per_day").defineInRange("maxPointsPerDay", 1, 0, Integer.MAX_VALUE);
        serverBuilder.pop();

        serverBuilder.comment("Chances of acquiring points upon defeating bosses and high-health mobs").translation("playerstats.configuration.mob_chances").push("mob_chances");
        WITHER_CHANCE = serverBuilder.comment("Chance to gain points when killing Wither").translation("playerstats.configuration.wither_chance").defineInRange("witherChance", 0.5, 0.0, 1.0);
        ENDER_DRAGON_CHANCE = serverBuilder.comment("Chance to gain points when killing Ender Dragon").translation("playerstats.configuration.ender_dragon_chance").defineInRange("enderDragonChance", 0.5, 0.0, 1.0);
        WARDEN_CHANCE = serverBuilder.comment("Chance to gain points when killing Warden").translation("playerstats.configuration.warden_chance").defineInRange("wardenChance", 0.3, 0.0, 1.0);
        ELDER_GUARDIAN_CHANCE = serverBuilder.comment("Chance to gain points when killing Elder Guardian").translation("playerstats.configuration.elder_guardian_chance").defineInRange("elderGuardianChance", 0.5, 0.0, 1.0);
        HIGH_HEALTH_CHANCE = serverBuilder.comment("Chance to gain points when killing mobs with high health").translation("playerstats.configuration.high_health_chance").defineInRange("highHealthChance", 0.05, 0.0, 1.0);
        CUSTOM_MOB_CHANCES = serverBuilder.comment("Custom mob chances (id=chance)").translation("playerstats.configuration.custom_mob_chances")
                .defineListAllowEmpty("customMobChances", List.of(), () -> "entity.minecraft.chicken=0.1", o -> o instanceof String && ((String) o).contains("="));
        serverBuilder.pop();

        serverBuilder.comment("Customize attribute increments and ignored attributes").translation("playerstats.configuration.attribute_settings").push("attribute_settings");
        CUSTOM_ATTRIBUTE_INCREMENT = serverBuilder.comment("Custom attribute increment (id=increment)").translation("playerstats.configuration.custom_attribute_increment")
                .defineListAllowEmpty("customAttributeIncrement", AttributeUtils.getDefaultCustomAttributeIncrements(), () -> "attribute.name.generic.max_health=2.0", o -> o instanceof String && ((String) o).contains("="));
        IGNORED_ATTRIBUTES = serverBuilder.comment("List of attribute names to ignore").translation("playerstats.configuration.ignored_attributes")
                .defineListAllowEmpty("ignoredAttributes", AttributeUtils.IGNORED_ATTRIBUTES, () -> "attribute.name.generic.armor", o -> o instanceof String);
        serverBuilder.pop();

        serverBuilder.comment("Experience costs for upgrading attributes, abilities, and resetting").translation("playerstats.configuration.experience").push("experience");
        XP_COST_INCREMENT = serverBuilder.comment("The cost of experience that will be incremented for the next upgrade").translation("playerstats.configuration.experience_cost_increment").defineInRange("experienceCostIncrement", 5, 1, 999);
        REQUIRED_XP_FOR_RESET = serverBuilder.comment("The cost of experience that will be required for reset").translation("playerstats.configuration.required_xp_for_reset").defineInRange("requiredXpForReset", 50, 1, 999);
        CONSUME_XP = serverBuilder.comment("Consume experience on upgrade?").translation("playerstats.configuration.consume_experience").define("consumeExperience", true);
        REQUIRED_XP_FOR_ABILITY = serverBuilder.comment("The cost of experience that will be required to by an ability").translation("playerstats.configuration.required_xp_for_ability").defineInRange("requiredXpForAbility", 30, 1, 999);
        serverBuilder.pop();

        serverBuilder.comment("Configure multipliers and duration for attribute boost scrolls").translation("playerstats.configuration.attribute_boost").push("attribute_boost");
        BOOST_AMOUNT_MIN_MULTIPLIER = serverBuilder.comment("Minimum multiplier for attribute boost").translation("playerstats.configuration.boost_amount_min_multiplier").defineInRange("boostAmountMinMultiplier", 1, 1, 10);
        BOOST_AMOUNT_MAX_MULTIPLIER = serverBuilder.comment("Maximum multiplier for attribute boost").translation("playerstats.configuration.boost_amount_max_multiplier").defineInRange("boostAmountMaxMultiplier", 3, 1, 10);
        BOOST_DURATION_MIN_MINUTES = serverBuilder.comment("Minimum duration of boost in minutes").translation("playerstats.configuration.boost_duration_min_minutes").defineInRange("boostDurationMinMinutes", 10, 1, 240);
        BOOST_DURATION_MAX_MINUTES = serverBuilder.comment("Maximum duration of boost in minutes").translation("playerstats.configuration.boost_duration_max_minutes").defineInRange("boostDurationMaxMinutes", 30, 1, 240);
        serverBuilder.pop();

        serverBuilder.comment("Configure Homeward Call ability XP costs and cooldown").translation("playerstats.configuration.homeward_call").push("homeward_call");
        HOMEWARD_CALL_XP_PER_10_BLOCKS = serverBuilder.comment("XP points charged per 10 blocks of distance").translation("playerstats.configuration.homeward_call_xp_per_10_blocks").defineInRange("homewardCallXpPer10Blocks", 1, 0, 100);
        HOMEWARD_CALL_INTERDIMENSIONAL_LEVEL_COST = serverBuilder.comment("Fixed XP level cost when returning from Nether or The End").translation("playerstats.configuration.homeward_call_interdimensional_level_cost").defineInRange("homewardCallInterdimensionalLevelCost", 25, 0, 100);
        HOMEWARD_CALL_COOLDOWN_SECONDS = serverBuilder.comment("Cooldown in seconds (1200 = 1 Minecraft day)").translation("playerstats.configuration.homeward_call_cooldown_seconds").defineInRange("homewardCallCooldownSeconds", 1200, 0, 86400);
        serverBuilder.pop();

        SERVER = serverBuilder.build();
    }

    public static void reload() {
        if (!SERVER.isLoaded()) return;

        if (CONFIG_VERSION.get() < CURRENT_CONFIG_VERSION) {
            Set<String> mergedIgnored = new LinkedHashSet<>(AttributeUtils.IGNORED_ATTRIBUTES);
            for (String entry : IGNORED_ATTRIBUTES.get()) {
                String trimmed = entry.trim();
                if (!trimmed.isEmpty()) {
                    mergedIgnored.add(trimmed);
                }
            }
            IGNORED_ATTRIBUTES.set(new ArrayList<>(mergedIgnored));

            List<String> mergedIncrements = new ArrayList<>();
            Set<String> existingKeys = new HashSet<>();
            for (String entry : CUSTOM_ATTRIBUTE_INCREMENT.get()) {
                String trimmed = entry.trim();
                if (!trimmed.isEmpty()) {
                    mergedIncrements.add(trimmed);
                    int eqIndex = trimmed.indexOf('=');
                    if (eqIndex > 0) {
                        existingKeys.add(trimmed.substring(0, eqIndex).trim());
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
            CUSTOM_ATTRIBUTE_INCREMENT.set(mergedIncrements);

            CONFIG_VERSION.set(CURRENT_CONFIG_VERSION);
            SERVER.save();
        }

        cachedCustomMobChances.clear();
        cachedCustomAttributeIncrement.clear();
        cachedIgnoredAttributes.clear();

        for (String line : CUSTOM_MOB_CHANCES.get()) {
            String[] parts = line.split("=");
            if (parts.length == 2) {
                try {
                    cachedCustomMobChances.put(parts[0].trim(), Double.parseDouble(parts[1].trim()));
                } catch (NumberFormatException e) {
                    PlayerStats.LOGGER.warn("Valor inválido: {}", line);
                }
            }
        }

        for (String line : CUSTOM_ATTRIBUTE_INCREMENT.get()) {
            String[] parts = line.split("=");
            if (parts.length == 2) {
                try {
                    cachedCustomAttributeIncrement.put(parts[0].trim(), Double.parseDouble(parts[1].trim()));
                } catch (NumberFormatException e) {
                    PlayerStats.LOGGER.warn("Valor inválido de atributo: {}", line);
                }
            }
        }

        for (String line : IGNORED_ATTRIBUTES.get()) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                cachedIgnoredAttributes.add(trimmed);
            }
        }
    }

    @Override public boolean isDebugMode() { return DEBUG_MODE.get(); }
    @Override public boolean isResetOnDeath() { return RESET_ON_DEATH.get(); }
    @Override public int getHighHealth() { return HIGH_HEALTH.get(); }
    @Override public int getMaxPointsPerDay() { return MAX_POINTS_PER_DAY.get(); }
    @Override public double getWitherChance() { return WITHER_CHANCE.get(); }
    @Override public double getEnderDragonChance() { return ENDER_DRAGON_CHANCE.get(); }
    @Override public double getWardenChance() { return WARDEN_CHANCE.get(); }
    @Override public double getElderGuardianChance() { return ELDER_GUARDIAN_CHANCE.get(); }
    @Override public double getHighHealthChance() { return HIGH_HEALTH_CHANCE.get(); }
    @Override public int getExperienceCostIncrement() { return XP_COST_INCREMENT.get(); }
    @Override public int getRequiredXpForReset() { return REQUIRED_XP_FOR_RESET.get(); }
    @Override public boolean isConsumeExperience() { return CONSUME_XP.get(); }
    @Override public int getRequiredXpForAbility() { return REQUIRED_XP_FOR_ABILITY.get(); }
    @Override public int getBoostAmountMinMultiplier() { return BOOST_AMOUNT_MIN_MULTIPLIER.get(); }
    @Override public int getBoostAmountMaxMultiplier() { return BOOST_AMOUNT_MAX_MULTIPLIER.get(); }
    @Override public int getBoostDurationMinMinutes() { return BOOST_DURATION_MIN_MINUTES.get(); }
    @Override public int getBoostDurationMaxMinutes() { return BOOST_DURATION_MAX_MINUTES.get(); }
    @Override public int getHomewardCallXpPer10Blocks() { return HOMEWARD_CALL_XP_PER_10_BLOCKS.get(); }
    @Override public int getHomewardCallInterdimensionalLevelCost() { return HOMEWARD_CALL_INTERDIMENSIONAL_LEVEL_COST.get(); }
    @Override public int getHomewardCallCooldownSeconds() { return HOMEWARD_CALL_COOLDOWN_SECONDS.get(); }
    @Override public Map<String, Double> getCustomMobChances() { return cachedCustomMobChances; }
    @Override public Map<String, Double> getCustomAttributeIncrement() { return cachedCustomAttributeIncrement; }
    @Override public Set<String> getIgnoredAttributes() { return !SERVER.isLoaded() ? new HashSet<>(AttributeUtils.IGNORED_ATTRIBUTES) : cachedIgnoredAttributes; }
    @Override public void reloadConfig() { reload(); }
}
