package com.playerstats.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.playerstats.Config;
import com.playerstats.event.HomewardCallHandler;
import com.playerstats.event.InfiniteIceHandler;
import com.playerstats.event.ModAbilityEvents;
import com.playerstats.event.PlayerAttributePersistence;
import com.playerstats.event.TauntHandler;
import com.playerstats.util.AttributeSuggestions;
import com.playerstats.util.AttributeUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public class PlayerStatsCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("playerstats")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                // -------------------------------------------------------
                // ADD ATTRIBUTE POINTS
                // -------------------------------------------------------
                .then(Commands.literal("addattributepoints")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                // VersÃ£o padrÃ£o (sem player)
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    int current = PlayerAttributePersistence.getPoints(player);

                                    PlayerAttributePersistence.addPoints(player, amount);
                                    ctx.getSource().sendSuccess(() ->
                                            Component.translatable("gui.playerstats.added_points", current + amount), false);
                                    return 1;
                                })
                                // VersÃ£o com player opcional
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            int current = PlayerAttributePersistence.getPoints(target);

                                            PlayerAttributePersistence.addPoints(target, amount);
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.translatable("gui.playerstats.added_points_target", target.getName(), current + amount), false);
                                            return 1;
                                        })
                                )
                        )
                )
                // -------------------------------------------------------
                // REMOVE ATTRIBUTE POINTS
                // -------------------------------------------------------
                .then(Commands.literal("removeattributepoints")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    int current = PlayerAttributePersistence.getPoints(player);

                                    PlayerAttributePersistence.addPoints(player, -amount);
                                    ctx.getSource().sendSuccess(() ->
                                            Component.translatable("gui.playerstats.removed_points", current - amount), false);
                                    return 1;
                                })
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            int current = PlayerAttributePersistence.getPoints(target);

                                            PlayerAttributePersistence.addPoints(target, -amount);
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.translatable("gui.playerstats.removed_points_target", target.getName(), current - amount), false);
                                            return 1;
                                        })
                                )
                        )
                )
                // -------------------------------------------------------
                // ADD ABILITY POINTS
                // -------------------------------------------------------
                .then(Commands.literal("addabilitypoints")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    int current = PlayerAttributePersistence.getAbilityPoints(player);

                                    PlayerAttributePersistence.addAbilityPoints(player, amount);
                                    ctx.getSource().sendSuccess(() ->
                                            Component.translatable("gui.playerstats.added_points", amount + current), false);
                                    return 1;
                                })
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            int current = PlayerAttributePersistence.getAbilityPoints(target);

                                            PlayerAttributePersistence.addAbilityPoints(target, amount);
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.translatable("gui.playerstats.added_points_target", target.getName(), amount + current), false);
                                            return 1;
                                        })
                                )
                        )
                )
                // -------------------------------------------------------
                // REMOVE ABILITY POINTS
                // -------------------------------------------------------
                .then(Commands.literal("removeabilitypoints")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    int current = PlayerAttributePersistence.getAbilityPoints(player);

                                    PlayerAttributePersistence.addAbilityPoints(player, -amount);
                                    ctx.getSource().sendSuccess(() ->
                                            Component.translatable("gui.playerstats.removed_points", current - amount), false);
                                    return 1;
                                })
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            int current = PlayerAttributePersistence.getAbilityPoints(target);

                                            PlayerAttributePersistence.addAbilityPoints(target, -amount);
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.translatable("gui.playerstats.removed_points_target", target.getName(), current - amount), false);
                                            return 1;
                                        })
                                )
                        )
                )
                // -------------------------------------------------------
                // RELOAD CONFIG
                // -------------------------------------------------------
                .then(Commands.literal("reloadconfig")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(context -> {
                            Config.reloadCustomMobChances();
                            context.getSource().sendSuccess(() ->
                                    Component.translatable("gui.playerstats.reloaded_configs"), true);
                            return 1;
                        })
                )
                // -------------------------------------------------------
                // SET ATTRIBUTE VALUE
                // -------------------------------------------------------
                .then(Commands.literal("set")
                        .then(Commands.argument("attribute_id", IdentifierArgument.id())
                                .suggests(AttributeSuggestions.EDITABLE_ATTRIBUTE_IDS)
                                .then(Commands.argument("value", DoubleArgumentType.doubleArg())
                                        .executes(ctx -> executeSetAttribute(ctx.getSource().getPlayerOrException(), ctx))
                                        .then(Commands.argument("target", EntityArgument.player())
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    return executeSetAttribute(target, ctx);
                                                })
                                        )
                                )
                        )
                )
                // -------------------------------------------------------
                // RESET ABILITY COOLDOWNS
                // -------------------------------------------------------
                .then(Commands.literal("resetcooldowns")
                        .executes(ctx -> executeResetCooldowns(ctx.getSource().getPlayerOrException(), ctx, false))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                    return executeResetCooldowns(target, ctx, true);
                                })
                        )
                )
        );
    }

    private static int executeResetCooldowns(ServerPlayer player, com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, boolean hasTarget) {
        HomewardCallHandler.resetCooldown(player);
        InfiniteIceHandler.resetCooldown(player);
        ModAbilityEvents.resetHowlCooldowns(player);
        TauntHandler.resetCooldowns(player);
        HomewardCallHandler.syncStatus(player);

        if (hasTarget) {
            ctx.getSource().sendSuccess(() ->
                    Component.translatable("command.playerstats.cooldowns_reset_target", player.getName()), true);
        } else {
            ctx.getSource().sendSuccess(() ->
                    Component.translatable("command.playerstats.cooldowns_reset"), true);
        }
        return 1;
    }

    private static int executeSetAttribute(ServerPlayer player, com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx) {
        Identifier id = IdentifierArgument.getId(ctx, "attribute_id");
        Attribute attr = BuiltInRegistries.ATTRIBUTE.getValue(id);
        if (attr == null) {
            ctx.getSource().sendFailure(Component.literal("Atributo nÃ£o encontrado: " + id));
            return 0;
        }

        AttributeInstance instance = AttributeUtils.getAttributeInstance(player, attr);
        String sanitizedPath = AttributeUtils.sanitizeToPath(attr.getDescriptionId());
        AttributeModifier modifier = instance.getModifiers().stream()
                .filter(mod -> mod.id().getNamespace().equals("playerstats")
                        && (mod.id().getPath().equals(attr.getDescriptionId()) || mod.id().getPath().equals(sanitizedPath)))
                .findFirst()
                .orElse(null);

        double modifierValue = (modifier != null) ? modifier.amount() : 0;
        double value = DoubleArgumentType.getDouble(ctx, "value") + modifierValue - instance.getValue();

        PlayerAttributePersistence.applyModifier(instance, attr.getDescriptionId() , value);

        ctx.getSource().sendSuccess(() ->
                Component.translatable("command.playerstats.attribute_set", AttributeUtils.getAttributeName(attr),  player.getName(), DoubleArgumentType.getDouble(ctx, "value")), true);
        return 1;
    }
}