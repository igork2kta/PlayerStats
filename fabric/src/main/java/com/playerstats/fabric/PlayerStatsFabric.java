package com.playerstats.fabric;

import com.playerstats.Config;
import com.playerstats.ModAttributes;
import com.playerstats.PlayerStats;
import com.playerstats.command.PlayerStatsCommands;
import com.playerstats.event.*;
import com.playerstats.fabric.config.FabricConfig;
import com.playerstats.fabric.network.SyncConfigPacket;
import com.playerstats.items.AttributeBoostScrollItem;
import com.playerstats.items.ModItems;
import com.playerstats.network.*;
import com.playerstats.sounds.ModSounds;
import com.playerstats.util.ModDataComponents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;

public class PlayerStatsFabric implements ModInitializer {

    private static MinecraftServer activeServer;

    @Override
    public void onInitialize() {
        // Inicializa a ponte de configuração
        Config.setInstance(FabricConfig.load());

        // Carrega registros e inicialização comum
        ModItems.init();
        ModDataComponents.init();
        ModAttributes.init();
        ModSounds.init();
        PlayerStats.init();

        // Registra tipos de payloads
        registerPayloadTypes();

        // Registra receivers no servidor
        registerServerReceivers();

        // Comandos
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                PlayerStatsCommands.register(dispatcher));

        // Itens criativos
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(content -> {
            content.accept(ModItems.UPGRADE_RUNE.get());
            content.accept(ModItems.ATTRIBUTE_BOOST_SCROLL.get());
            content.accept(ModItems.ABILITY_CRYSTAL.get());
            content.accept(ModItems.SOUL_FRAGMENT.get());
            content.accept(ModItems.SOUL_STONE.get());
        });

        // Loot tables
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) ->
                PlayerStats.modifyLootTable(key.identifier(), tableBuilder::withPool));

        // Ciclo de vida do servidor (para re-sincronizar config em /playerstats reloadconfig)
        ServerLifecycleEvents.SERVER_STARTED.register(server -> activeServer = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> activeServer = null);

        // Eventos do jogador e conexões
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            FabricConfig config = FabricConfig.getInstance();
            if (config != null) {
                ServerPlayNetworking.send(handler.player, new SyncConfigPacket(config.serializeLocalConfig()));
            }
            PlayerAttributePersistence.handleLogin(handler.player);
            AttributeBoostScrollItem.handlePlayerLoggedIn(handler.player);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                AttributeBoostScrollItem.handlePlayerLoggedOut(handler.player));

        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            PlayerAttributePersistence.handleClone(oldPlayer, newPlayer, !alive);
            InfiniteIceHandler.handlePlayerClone(newPlayer);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                PlayerAttributePersistence.handleRespawn(newPlayer));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            PlayerPointHandler.handleMobKilled(entity, damageSource);
            if (entity instanceof ServerPlayer player) {
                AttributeBoostScrollItem.handlePlayerDeath(player);
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            VampirismHandler.handleLivingDamage(entity, source, amount);
            ModAbilityEvents.handleWolfDamage(entity, source);
            return true;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                ScoutVisionHandler.handleLevelTick(level);
                SoulReviveHandler.handleLevelTick(level);
                InfiniteIceHandler.handleLevelTick(level);

                for (ServerPlayer player : level.players()) {
                    AttributeBoostScrollItem.handlePlayerTick(player);
                    InfiniteIceHandler.handlePlayerTick(player);
                    HomewardCallHandler.handlePlayerTick(player);
                }
            }
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) ->
                ModAbilityEvents.handleEntityJoin(entity, world));

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
                !InfiniteIceHandler.handleBlockBreak(world, pos, state));
    }

    private void registerPayloadTypes() {
        // C2S
        PayloadTypeRegistry.serverboundPlay().register(ModifyAttributePacket.TYPE, ModifyAttributePacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RequestEntityUpgradesPacket.TYPE, RequestEntityUpgradesPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ResetAttributesPacket.TYPE, ResetAttributesPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ActivateInfiniteIcePacket.TYPE, ActivateInfiniteIcePacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ActivateHomewardCallPacket.TYPE, ActivateHomewardCallPacket.CODEC);

        // S2C
        PayloadTypeRegistry.clientboundPlay().register(UpdatePointsPacket.TYPE, UpdatePointsPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(UpdateUpgradeCountPacket.TYPE, UpdateUpgradeCountPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncAbilityLevelPacket.TYPE, SyncAbilityLevelPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncEntityUpgradesPacket.TYPE, SyncEntityUpgradesPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BoostsSyncPacket.TYPE, BoostsSyncPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncHomewardCallStatusPacket.TYPE, SyncHomewardCallStatusPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncConfigPacket.TYPE, SyncConfigPacket.CODEC);
    }

    public static void syncConfigToAllPlayers() {
        MinecraftServer server = activeServer;
        FabricConfig config = FabricConfig.getInstance();
        if (server == null || config == null) return;

        SyncConfigPacket pkt = new SyncConfigPacket(config.serializeLocalConfig());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, pkt);
        }
    }

    private void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(ModifyAttributePacket.TYPE,
                (pkt, context) -> context.server().execute(() -> PacketHandler.handleModifyAttribute(pkt, context.player())));

        ServerPlayNetworking.registerGlobalReceiver(RequestEntityUpgradesPacket.TYPE,
                (pkt, context) -> context.server().execute(() -> PacketHandler.handleRequestEntityUpgrades(pkt, context.player())));

        ServerPlayNetworking.registerGlobalReceiver(ResetAttributesPacket.TYPE,
                (pkt, context) -> context.server().execute(() -> PacketHandler.handleResetAttributes(pkt, context.player())));

        ServerPlayNetworking.registerGlobalReceiver(ActivateInfiniteIcePacket.TYPE,
                (pkt, context) -> context.server().execute(() -> PacketHandler.handleActivateInfiniteIce(pkt, context.player())));

        ServerPlayNetworking.registerGlobalReceiver(ActivateHomewardCallPacket.TYPE,
                (pkt, context) -> context.server().execute(() -> PacketHandler.handleActivateHomewardCall(pkt, context.player())));
    }
}
