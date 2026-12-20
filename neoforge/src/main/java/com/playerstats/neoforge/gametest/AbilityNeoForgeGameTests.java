package com.playerstats.neoforge.gametest;

import com.playerstats.PlayerStats;
import com.playerstats.gametest.AbilityGameTests;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class AbilityNeoForgeGameTests {

    private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, PlayerStats.MODID);

    private static final Map<Identifier, ResourceKey<Consumer<GameTestHelper>>> REGISTERED_TESTS = new LinkedHashMap<>();

    static {
        registerTestFunction("item_retention_disabled_by_default", AbilityGameTests::itemRetentionDisabledByDefault);
        registerTestFunction("item_retention_levels_extend_age", AbilityGameTests::itemRetentionLevelsExtendAge);
        registerTestFunction("item_retention_applies_to_death_drop", AbilityGameTests::itemRetentionAppliesToDeathDrop);
        registerTestFunction("item_retention_preserves_unlimited_lifetime", AbilityGameTests::itemRetentionPreservesUnlimitedLifetime);
        registerTestFunction("item_glow_disabled_by_default", AbilityGameTests::itemGlowDisabledByDefault);
        registerTestFunction("item_glow_does_not_apply_when_alive", AbilityGameTests::itemGlowDoesNotApplyWhenAlive);
        registerTestFunction("item_glow_applies_on_death_drop", AbilityGameTests::itemGlowAppliesOnDeathDrop);
        registerTestFunction("infinite_ice_activates_blocks_drop_and_expires", AbilityGameTests::infiniteIceActivatesBlocksDropAndExpires);
        registerTestFunction("vampirism_heals_on_damage", AbilityGameTests::vampirismHealsOnDamage);
        registerTestFunction("milky_aura_cleanses_nearby_effects", AbilityGameTests::milkyAuraCleansesNearbyEffects);
        registerTestFunction("taunt_redirects_hostile_target", AbilityGameTests::tauntRedirectsHostileTarget);
        registerTestFunction("rebirth_drops_soul_fragment", AbilityGameTests::rebirthDropsSoulFragment);
        registerTestFunction("frost_walker_freezes_water_under_horse", AbilityGameTests::frostWalkerFreezesWaterUnderHorse);
        registerTestFunction("unique_abilities_validation_and_toggle", AbilityGameTests::uniqueAbilitiesValidationAndToggle);
        registerTestFunction("homeward_call_cost_and_level_calculations", AbilityGameTests::homewardCallCostAndLevelCalculations);
        registerTestFunction("homeward_call_blocked_when_locked_no_xp_or_out_of_range", AbilityGameTests::homewardCallBlockedWhenLockedNoXpOrOutOfRange);
        registerTestFunction("homeward_call_teleports_consumes_xp_and_applies_cooldown", AbilityGameTests::homewardCallTeleportsConsumesXpAndAppliesCooldown);
    }

    private static void registerTestFunction(String name, Consumer<GameTestHelper> fn) {
        var holder = TEST_FUNCTIONS.register(name, () -> fn);
        Identifier id = Identifier.fromNamespaceAndPath(PlayerStats.MODID, name);
        REGISTERED_TESTS.put(id, holder.getKey());
    }

    public static void register(IEventBus modEventBus) {
        TEST_FUNCTIONS.register(modEventBus);
        modEventBus.addListener(AbilityNeoForgeGameTests::onRegisterGameTests);
    }

    private static void onRegisterGameTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(PlayerStats.MODID, "default")
        );
        Identifier structureId = Identifier.fromNamespaceAndPath(PlayerStats.MODID, "empty");

        for (Map.Entry<Identifier, ResourceKey<Consumer<GameTestHelper>>> entry : REGISTERED_TESTS.entrySet()) {
            TestData<Holder<TestEnvironmentDefinition<?>>> data = new TestData<>(
                    env,
                    structureId,
                    20,
                    0,
                    true,
                    Rotation.NONE,
                    false,
                    1,
                    1,
                    false,
                    1
            );
            event.registerTest(entry.getKey(), new FunctionGameTestInstance(entry.getValue(), data));
        }
    }
}
