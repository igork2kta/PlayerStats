package com.playerstats.fabric.gametest;

import com.playerstats.gametest.AbilityGameTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class AbilityFabricGameTests {

    @GameTest
    public void itemRetentionDisabledByDefault(GameTestHelper helper) {
        AbilityGameTests.itemRetentionDisabledByDefault(helper);
    }

    @GameTest
    public void itemRetentionLevelsExtendAge(GameTestHelper helper) {
        AbilityGameTests.itemRetentionLevelsExtendAge(helper);
    }

    @GameTest
    public void itemRetentionAppliesToDeathDrop(GameTestHelper helper) {
        AbilityGameTests.itemRetentionAppliesToDeathDrop(helper);
    }

    @GameTest
    public void itemRetentionPreservesUnlimitedLifetime(GameTestHelper helper) {
        AbilityGameTests.itemRetentionPreservesUnlimitedLifetime(helper);
    }

    @GameTest
    public void itemGlowDisabledByDefault(GameTestHelper helper) {
        AbilityGameTests.itemGlowDisabledByDefault(helper);
    }

    @GameTest
    public void itemGlowDoesNotApplyWhenAlive(GameTestHelper helper) {
        AbilityGameTests.itemGlowDoesNotApplyWhenAlive(helper);
    }

    @GameTest
    public void itemGlowAppliesOnDeathDrop(GameTestHelper helper) {
        AbilityGameTests.itemGlowAppliesOnDeathDrop(helper);
    }

    @GameTest
    public void infiniteIceActivatesBlocksDropAndExpires(GameTestHelper helper) {
        AbilityGameTests.infiniteIceActivatesBlocksDropAndExpires(helper);
    }

    @GameTest
    public void vampirismHealsOnDamage(GameTestHelper helper) {
        AbilityGameTests.vampirismHealsOnDamage(helper);
    }

    @GameTest
    public void milkyAuraCleansesNearbyEffects(GameTestHelper helper) {
        AbilityGameTests.milkyAuraCleansesNearbyEffects(helper);
    }

    @GameTest
    public void tauntRedirectsHostileTarget(GameTestHelper helper) {
        AbilityGameTests.tauntRedirectsHostileTarget(helper);
    }

    @GameTest
    public void rebirthDropsSoulFragment(GameTestHelper helper) {
        AbilityGameTests.rebirthDropsSoulFragment(helper);
    }

    @GameTest
    public void frostWalkerFreezesWaterUnderHorse(GameTestHelper helper) {
        AbilityGameTests.frostWalkerFreezesWaterUnderHorse(helper);
    }

    @GameTest
    public void uniqueAbilitiesValidationAndToggle(GameTestHelper helper) {
        AbilityGameTests.uniqueAbilitiesValidationAndToggle(helper);
    }

    @GameTest
    public void homewardCallCostAndLevelCalculations(GameTestHelper helper) {
        AbilityGameTests.homewardCallCostAndLevelCalculations(helper);
    }

    @GameTest
    public void homewardCallBlockedWhenLockedNoXpOrOutOfRange(GameTestHelper helper) {
        AbilityGameTests.homewardCallBlockedWhenLockedNoXpOrOutOfRange(helper);
    }

    @GameTest
    public void homewardCallTeleportsConsumesXpAndAppliesCooldown(GameTestHelper helper) {
        AbilityGameTests.homewardCallTeleportsConsumesXpAndAppliesCooldown(helper);
    }
}
