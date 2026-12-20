package com.playerstats.fabric.gametest;

import com.playerstats.gametest.AbilityGameTests;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class AbilityFabricGameTests implements FabricGameTest {

    @GameTest(template = "playerstats:empty")
    public void itemRetentionDisabledByDefault(GameTestHelper helper) {
        AbilityGameTests.itemRetentionDisabledByDefault(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void itemRetentionLevelsExtendAge(GameTestHelper helper) {
        AbilityGameTests.itemRetentionLevelsExtendAge(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void itemRetentionAppliesToDeathDrop(GameTestHelper helper) {
        AbilityGameTests.itemRetentionAppliesToDeathDrop(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void itemRetentionPreservesUnlimitedLifetime(GameTestHelper helper) {
        AbilityGameTests.itemRetentionPreservesUnlimitedLifetime(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void itemGlowDisabledByDefault(GameTestHelper helper) {
        AbilityGameTests.itemGlowDisabledByDefault(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void itemGlowDoesNotApplyWhenAlive(GameTestHelper helper) {
        AbilityGameTests.itemGlowDoesNotApplyWhenAlive(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void itemGlowAppliesOnDeathDrop(GameTestHelper helper) {
        AbilityGameTests.itemGlowAppliesOnDeathDrop(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void infiniteIceActivatesBlocksDropAndExpires(GameTestHelper helper) {
        AbilityGameTests.infiniteIceActivatesBlocksDropAndExpires(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void vampirismHealsOnDamage(GameTestHelper helper) {
        AbilityGameTests.vampirismHealsOnDamage(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void milkyAuraCleansesNearbyEffects(GameTestHelper helper) {
        AbilityGameTests.milkyAuraCleansesNearbyEffects(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void tauntRedirectsHostileTarget(GameTestHelper helper) {
        AbilityGameTests.tauntRedirectsHostileTarget(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void rebirthDropsSoulFragment(GameTestHelper helper) {
        AbilityGameTests.rebirthDropsSoulFragment(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void frostWalkerFreezesWaterUnderHorse(GameTestHelper helper) {
        AbilityGameTests.frostWalkerFreezesWaterUnderHorse(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void uniqueAbilitiesValidationAndToggle(GameTestHelper helper) {
        AbilityGameTests.uniqueAbilitiesValidationAndToggle(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void homewardCallCostAndLevelCalculations(GameTestHelper helper) {
        AbilityGameTests.homewardCallCostAndLevelCalculations(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void homewardCallBlockedWhenLockedNoXpOrOutOfRange(GameTestHelper helper) {
        AbilityGameTests.homewardCallBlockedWhenLockedNoXpOrOutOfRange(helper);
    }

    @GameTest(template = "playerstats:empty")
    public void homewardCallTeleportsConsumesXpAndAppliesCooldown(GameTestHelper helper) {
        AbilityGameTests.homewardCallTeleportsConsumesXpAndAppliesCooldown(helper);
    }
}
