package com.playerstats.gametest;

import com.mojang.authlib.GameProfile;
import com.playerstats.ModAttributes;
import com.playerstats.PlayerStats;
import com.playerstats.event.*;
import com.playerstats.items.ModItems;
import com.playerstats.mixin.ItemEntityAccessor;
import com.playerstats.platform.Services;
import com.playerstats.util.ModDataComponents;
import com.playerstats.util.UniqueAbilitiesUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Testes compartilhados de todas as habilidades do PlayerStats (Fabric e NeoForge).
 */
public final class AbilityGameTests {

    private static final ResourceLocation TEST_ABILITY_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(PlayerStats.MODID, "gametest_ability_mod");

    private AbilityGameTests() {
    }

    // --- Item Retention ---

    public static void itemRetentionDisabledByDefault(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);
        ItemEntity dropped = player.drop(new ItemStack(Items.DIAMOND), false, true);

        helper.assertTrue(dropped != null, "Expected ItemEntity to be created on drop");
        helper.assertValueEqual(dropped.getAge(), 0, "ItemEntity age without Item Retention");
        dropped.discard();
        helper.succeed();
    }

    public static void itemRetentionLevelsExtendAge(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);

        for (int level = 1; level <= 3; level++) {
            setAttributeLevel(player, ModAttributes.ITEM_RETENTION, level);
            ItemEntity dropped = player.drop(new ItemStack(Items.DIAMOND), false, true);

            helper.assertTrue(dropped != null, "Expected ItemEntity at level " + level);
            int expectedAge = -level * ItemRetentionHandler.TICKS_PER_LEVEL;
            helper.assertValueEqual(dropped.getAge(), expectedAge, "ItemEntity age at level " + level);
            dropped.discard();
        }

        helper.succeed();
    }

    public static void itemRetentionAppliesToDeathDrop(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);
        setAttributeLevel(player, ModAttributes.ITEM_RETENTION, 2.0D);

        // Inventory.dropAll() chama player.drop(stack, true, false) ao morrer
        ItemEntity dropped = player.drop(new ItemStack(Items.EMERALD), true, false);

        helper.assertTrue(dropped != null, "Expected ItemEntity on death-style drop");
        helper.assertValueEqual(dropped.getAge(), -12000, "ItemEntity age on death-style drop at level 2");
        dropped.discard();
        helper.succeed();
    }

    public static void itemRetentionPreservesUnlimitedLifetime(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);
        setAttributeLevel(player, ModAttributes.ITEM_RETENTION, 3.0D);

        ServerLevel level = helper.getLevel();
        Vec3 pos = helper.absoluteVec(new Vec3(0.5, 1.0, 0.5));
        ItemEntity itemEntity = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(Items.NETHER_STAR));
        ((ItemEntityAccessor) itemEntity).playerstats$setAge(-32768);

        ItemRetentionHandler.applyItemRetention(player, itemEntity);

        helper.assertValueEqual(itemEntity.getAge(), -32768, "Unlimited lifetime age should remain -32768");
        itemEntity.discard();
        helper.succeed();
    }

    // --- Demais Habilidades ---

    public static void infiniteIceActivatesBlocksDropAndExpires(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);
        setAttributeLevel(player, ModAttributes.INFINITE_ICE, 1.0D);

        InfiniteIceHandler.activateAbility(player);

        helper.assertTrue(InfiniteIceHandler.isAbilityActive(player), "Infinite Ice should be active after activation");
        helper.assertTrue(player.getMainHandItem().is(ModItems.INFINITE_ICE.get()), "Main hand should hold Infinite Ice");

        // MixinServerPlayer deve impedir o drop do gelo infinito
        ItemEntity dropAttempt = player.drop(player.getMainHandItem().copy(), false, true);
        helper.assertTrue(dropAttempt == null, "Infinite Ice item should not be droppable");

        for (int i = 0; i < InfiniteIceHandler.DURATION_TICKS; i++) {
            InfiniteIceHandler.handlePlayerTick(player);
        }

        helper.assertTrue(!InfiniteIceHandler.isAbilityActive(player), "Infinite Ice should expire after duration");
        helper.assertTrue(!player.getMainHandItem().is(ModItems.INFINITE_ICE.get()), "Infinite Ice item should be removed after expiration");
        CompoundTag data = Services.PLATFORM.getPersistentData(player);
        helper.assertValueEqual(data.getInt(InfiniteIceHandler.NBT_ICE_COOLDOWN), InfiniteIceHandler.COOLDOWN_TICKS, "Cooldown should be set after expiration");

        helper.succeed();
    }

    public static void vampirismHealsOnDamage(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);
        setAttributeLevel(player, ModAttributes.VAMPIRISM, 5.0D);
        player.setHealth(10.0F);

        Cow victim = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));

        // Dano em si mesmo não deve curar
        VampirismHandler.handleLivingDamage(player, player.damageSources().playerAttack(player), 10.0F);
        helper.assertTrue(player.getHealth() == 10.0F, "Self-damage should not trigger Vampirism");

        // Com nível 5 (35% de chance), 40 tentativas têm chance de falha < 10^-7
        boolean healed = false;
        for (int i = 0; i < 40; i++) {
            VampirismHandler.handleLivingDamage(victim, player.damageSources().playerAttack(player), 10.0F);
            if (player.getHealth() > 10.0F) {
                healed = true;
                break;
            }
        }

        helper.assertTrue(healed, "Vampirism should heal attacker on hit");
        victim.discard();
        helper.succeed();
    }

    public static void milkyAuraCleansesNearbyEffects(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        setAttributeLevel(cow, ModAttributes.MILKY_AURA, 2.0D);

        Zombie nearby = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 1));
        nearby.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        helper.assertTrue(nearby.hasEffect(MobEffects.WEAKNESS), "Zombie should initially have Weakness");

        cow.tickCount = 10;
        MilkyAuraHandler.handleEntityTick(cow);

        helper.assertTrue(!nearby.hasEffect(MobEffects.WEAKNESS), "Milky Aura should cleanse Weakness from nearby entity");
        cow.discard();
        nearby.discard();
        helper.succeed();
    }

    public static void tauntRedirectsHostileTarget(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);
        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(1, 1, 1));
        setAttributeLevel(golem, ModAttributes.TAUNT, 1.0D);

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 1));
        LivingEntity evaluated = TauntHandler.evaluateTarget(zombie, player);

        helper.assertTrue(evaluated == golem, "Taunt should redirect Zombie target from player to Iron Golem");
        golem.discard();
        zombie.discard();
        helper.succeed();
    }

    public static void rebirthDropsSoulFragment(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        setAttributeLevel(cow, ModAttributes.REBIRTH, 1.0D);

        List<ItemEntity> drops = new ArrayList<>();
        ModAbilityEvents.handleMobDrops(cow, drops);

        helper.assertValueEqual(drops.size(), 1, "Rebirth should add 1 Soul Fragment drop");
        ItemStack stack = drops.get(0).getItem();
        helper.assertTrue(stack.is(ModItems.SOUL_FRAGMENT.get()), "Drop should be a Soul Fragment");
        helper.assertTrue(stack.has(ModDataComponents.STORED_ENTITY.get()), "Soul Fragment should store entity NBT");

        cow.discard();
        helper.succeed();
    }

    public static void frostWalkerFreezesWaterUnderHorse(GameTestHelper helper) {
        BlockPos waterPos = new BlockPos(1, 1, 1);
        helper.setBlock(waterPos, Blocks.WATER);

        Horse horse = helper.spawn(EntityType.HORSE, waterPos.above());
        setAttributeLevel(horse, ModAttributes.FROST_WALKER, 1.0D);
        horse.setOnGround(true);

        ModAbilityEvents.handleHorseTick(horse);

        helper.assertBlockPresent(Blocks.FROSTED_ICE, waterPos);
        horse.discard();
        helper.succeed();
    }

    public static void uniqueAbilitiesValidationAndToggle(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper);
        Horse horse = helper.spawn(EntityType.HORSE, new BlockPos(1, 1, 1));

        // Teleport to Owner exige Follow Owner ativo
        boolean teleportAllowed = UniqueAbilitiesUtils.validateAbility(horse, player, "attribute.playerstats.teleport_to_owner", true);
        helper.assertTrue(!teleportAllowed, "Teleport to Owner should be blocked when Follow Owner is inactive");

        // Life Regen aplica e remove Regeneração
        UniqueAbilitiesUtils.validateAbility(horse, player, "attribute.playerstats.life_regen", true);
        helper.assertTrue(horse.hasEffect(MobEffects.REGENERATION), "Life Regen should apply Regeneration effect");
        UniqueAbilitiesUtils.validateAbility(horse, player, "attribute.playerstats.life_regen", false);
        helper.assertTrue(!horse.hasEffect(MobEffects.REGENERATION), "Disabling Life Regen should remove Regeneration effect");

        // Patrol salva coordenadas no persistent data
        boolean patrolAllowed = UniqueAbilitiesUtils.validateAbility(horse, player, "attribute.playerstats.patrol", true);
        helper.assertTrue(patrolAllowed, "Patrol should be allowed");
        CompoundTag data = Services.PLATFORM.getPersistentData(horse);
        helper.assertTrue(data.contains("PatrolX") && data.contains("PatrolY") && data.contains("PatrolZ"),
                "Patrol should store PatrolX/Y/Z in persistent data");

        horse.discard();
        helper.succeed();
    }

    private static ServerPlayer createTestPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(
                level.getServer(),
                level,
                new GameProfile(UUID.randomUUID(), "AbilityTester"),
                ClientInformation.createDefault()
        ) {
            @Override
            public void sendSystemMessage(Component message) {
            }

            @Override
            public void sendSystemMessage(Component message, boolean overlay) {
            }
        };
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    private static void setAttributeLevel(LivingEntity entity, Holder<Attribute> attribute, double targetValue) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            throw new IllegalStateException("Entity is missing attribute: " + attribute.value().getDescriptionId());
        }
        instance.removeModifier(TEST_ABILITY_MODIFIER);
        double delta = targetValue - instance.getBaseValue();
        instance.addTransientModifier(new AttributeModifier(
                TEST_ABILITY_MODIFIER,
                delta,
                AttributeModifier.Operation.ADD_VALUE
        ));
    }
}
