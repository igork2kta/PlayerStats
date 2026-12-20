package com.playerstats.neoforge.gametest;

import com.playerstats.PlayerStats;
import com.playerstats.gametest.AbilityGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(PlayerStats.MODID)
@PrefixGameTestTemplate(false)
public class AbilityNeoForgeGameTests {

    @GameTest(template = "empty")
    public static void itemRetentionDisabledByDefault(GameTestHelper helper) {
        AbilityGameTests.itemRetentionDisabledByDefault(helper);
    }

    @GameTest(template = "empty")
    public static void itemRetentionLevelsExtendAge(GameTestHelper helper) {
        AbilityGameTests.itemRetentionLevelsExtendAge(helper);
    }

    @GameTest(template = "empty")
    public static void itemRetentionAppliesToDeathDrop(GameTestHelper helper) {
        AbilityGameTests.itemRetentionAppliesToDeathDrop(helper);
    }

    @GameTest(template = "empty")
    public static void itemRetentionPreservesUnlimitedLifetime(GameTestHelper helper) {
        AbilityGameTests.itemRetentionPreservesUnlimitedLifetime(helper);
    }

    @GameTest(template = "empty")
    public static void itemGlowDisabledByDefault(GameTestHelper helper) {
        AbilityGameTests.itemGlowDisabledByDefault(helper);
    }

    @GameTest(template = "empty")
    public static void itemGlowDoesNotApplyWhenAlive(GameTestHelper helper) {
        AbilityGameTests.itemGlowDoesNotApplyWhenAlive(helper);
    }

    @GameTest(template = "empty")
    public static void itemGlowAppliesOnDeathDrop(GameTestHelper helper) {
        AbilityGameTests.itemGlowAppliesOnDeathDrop(helper);
    }

    @GameTest(template = "empty")
    public static void infiniteIceActivatesBlocksDropAndExpires(GameTestHelper helper) {
        AbilityGameTests.infiniteIceActivatesBlocksDropAndExpires(helper);
    }

    @GameTest(template = "empty")
    public static void vampirismHealsOnDamage(GameTestHelper helper) {
        AbilityGameTests.vampirismHealsOnDamage(helper);
    }

    @GameTest(template = "empty")
    public static void milkyAuraCleansesNearbyEffects(GameTestHelper helper) {
        AbilityGameTests.milkyAuraCleansesNearbyEffects(helper);
    }

    @GameTest(template = "empty")
    public static void tauntRedirectsHostileTarget(GameTestHelper helper) {
        AbilityGameTests.tauntRedirectsHostileTarget(helper);
    }

    @GameTest(template = "empty")
    public static void rebirthDropsSoulFragment(GameTestHelper helper) {
        AbilityGameTests.rebirthDropsSoulFragment(helper);
    }

    @GameTest(template = "empty")
    public static void frostWalkerFreezesWaterUnderHorse(GameTestHelper helper) {
        AbilityGameTests.frostWalkerFreezesWaterUnderHorse(helper);
    }

    @GameTest(template = "empty")
    public static void uniqueAbilitiesValidationAndToggle(GameTestHelper helper) {
        AbilityGameTests.uniqueAbilitiesValidationAndToggle(helper);
    }

    @GameTest(template = "empty")
    public static void homewardCallCostAndLevelCalculations(GameTestHelper helper) {
        AbilityGameTests.homewardCallCostAndLevelCalculations(helper);
    }

    @GameTest(template = "empty")
    public static void homewardCallBlockedWhenLockedNoXpOrOutOfRange(GameTestHelper helper) {
        AbilityGameTests.homewardCallBlockedWhenLockedNoXpOrOutOfRange(helper);
    }

    @GameTest(template = "empty")
    public static void homewardCallTeleportsConsumesXpAndAppliesCooldown(GameTestHelper helper) {
        AbilityGameTests.homewardCallTeleportsConsumesXpAndAppliesCooldown(helper);
    }
}
