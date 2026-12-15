package com.playerstats.client;

import com.playerstats.Config;
import com.playerstats.platform.Services;
import com.playerstats.util.AttributeUtils;
import com.playerstats.util.UniqueAbilitiesUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Utilitário client-side para construção dos tooltips da {@link StatsScreen}.
 */
public final class StatsTooltipUtils {

    private StatsTooltipUtils() {
    }

    public static List<Component> buildAttributeTooltip(String name, Attribute attr, AttributeInstance instance, ResourceLocation attrLocation, AttributeModifier modifier,
                                                        double displayValue, int syncedUpgrades, boolean isDisabled)
    {
        double increment = AttributeUtils.getIncrement(instance);
        double baseValue = instance.getBaseValue();

        double pointsBonus;
        int pointsInvested;
        if (isDisabled) {
            pointsInvested = syncedUpgrades;
            pointsBonus = syncedUpgrades * increment;
        } else if (syncedUpgrades <= 0 && modifier != null) {
            pointsInvested = 0;
            pointsBonus = 0.0;
        } else {
            pointsBonus = modifier != null ? modifier.amount() : (syncedUpgrades * increment);
            pointsInvested = Math.abs(increment) > 0.0001 && Math.abs(pointsBonus) > 0.0001
                    ? (int) Math.round(pointsBonus / increment) : syncedUpgrades;
        }

        double effectiveValue = isDisabled ? displayValue + pointsBonus : displayValue;
        double nextValue = effectiveValue + increment;

        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.literal(name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        if (pointsInvested > 0) {
            tooltip.add(isDisabled
                    ? Component.translatable("gui.playerstats.attribute_status_inactive").withStyle(s -> s.withColor(0xFF5555))
                    : Component.translatable("gui.playerstats.attribute_status_active").withStyle(s -> s.withColor(0x55FF55)));
        }

        boolean isMaxed = AttributeUtils.isMaxed(instance, effectiveValue);
        Double limitValue = AttributeUtils.getAttributeLimit(instance);

        if (isMaxed) {
            tooltip.add(Component.translatable("gui.playerstats.tooltip.max_reached")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        } else {
            String incFormatted = formatSigned(increment);
            tooltip.add(Component.translatable("gui.playerstats.tooltip.increment", incFormatted)
                    .withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.translatable("gui.playerstats.tooltip.next_value",
                    formatDecimal(nextValue), incFormatted)
                    .withStyle(ChatFormatting.AQUA));
        }

        tooltip.add(Component.translatable("gui.playerstats.tooltip.base_value", formatDecimal(baseValue))
                .withStyle(ChatFormatting.GRAY));

        if (limitValue != null) {
            String limitKey = increment < 0 ? "gui.playerstats.tooltip.min_value" : "gui.playerstats.tooltip.max_value";
            tooltip.add(Component.translatable(limitKey, formatDecimal(limitValue))
                    .withStyle(ChatFormatting.GOLD));
        }

        if (pointsInvested > 0 || Math.abs(pointsBonus) > 0.0001) {
            tooltip.add(Component.translatable("gui.playerstats.tooltip.points_bonus",
                    formatSigned(pointsBonus), pointsInvested)
                    .withStyle(isDisabled ? ChatFormatting.GRAY : ChatFormatting.DARK_GREEN));
        }

        ClientBoostCache.BoostInfo boost = ClientBoostCache.activeBoosts.get(attr);
        if (boost != null) {
            tooltip.add(Component.translatable("gui.playerstats.tooltip.boost",
                    formatDecimal(boost.amount), boost.secondsRemaining)
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        tooltip.add(Component.translatable("gui.playerstats.tooltip.current_value", formatDecimal(displayValue))
                .withStyle(ChatFormatting.WHITE));

        if (pointsInvested > 0) {
            tooltip.add(Component.translatable("gui.playerstats.ability_toggle_hint")
                    .withStyle(s -> s.withItalic(true).withColor(0xAAAAAA)));
        }

        tooltip.add(Component.translatable("gui.playerstats.tooltip.attribute_id", attr.getDescriptionId())
                .withStyle(ChatFormatting.DARK_GRAY));

        String modNamespace = attrLocation != null ? attrLocation.getNamespace() : "minecraft";
        String modName = Services.PLATFORM.getModName(modNamespace);
        tooltip.add(Component.literal(modName).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));

        return tooltip;
    }

    public static List<Component> buildAbilityTooltip(String descId, int currentVal, int cachedLvl, int activeLvl, int maxLvl, boolean isAcquired, boolean isClientActive, boolean canToggle)
    {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.translatable(descId).withStyle(s -> s.withBold(true).withColor(0xFFFFFF)));

        if (!isAcquired) {
            tooltip.add(Component.translatable("gui.playerstats.ability_acquired_no")
                    .withStyle(s -> s.withColor(0xAAAAAA)));
        } else {
            tooltip.add(Component.translatable("gui.playerstats.ability_acquired_yes")
                    .withStyle(s -> s.withColor(0x55FF55)));
            tooltip.add(isClientActive
                    ? Component.translatable("gui.playerstats.ability_status_active").withStyle(s -> s.withColor(0x55FF55))
                    : Component.translatable("gui.playerstats.ability_status_inactive").withStyle(s -> s.withColor(0xFF5555)));

            if (UniqueAbilitiesUtils.isLeveledAbility(descId) && activeLvl >= maxLvl) {
                tooltip.add(Component.translatable("gui.playerstats.tooltip.max_reached")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }

        int displayLvl = Math.max(Math.max(1, currentVal), cachedLvl);
        tooltip.add(buildAbilityDescription(descId, displayLvl, maxLvl));

        if (isAcquired && canToggle) {
            tooltip.add(Component.translatable("gui.playerstats.ability_toggle_hint")
                    .withStyle(s -> s.withItalic(true).withColor(0xAAAAAA)));
        }

        if (Config.DEBUG_MODE.get()) {
            tooltip.add(Component.literal("ID: " + descId).withStyle(s -> s.withColor(0x888888)));
        }

        return tooltip;
    }

    private static Component buildAbilityDescription(String descId, int displayLvl, int maxLvl) {
        if (descId.contains("vampirism")) {
            int procChance = 30 + (displayLvl - 1) * 5;
            int healPercent = 10 + (displayLvl - 1) * 2;
            return Component.translatable("gui.playerstats.ability.vampirism_desc", procChance, healPercent, displayLvl, maxLvl);
        }
        if (descId.contains("milky_aura")) {
            int radius = 1 + (displayLvl * 2);
            return Component.translatable("gui.playerstats.ability.milky_aura_desc", radius, displayLvl, maxLvl);
        }
        if (descId.contains("howl_buff")) {
            int radius = 4 + (displayLvl * 4);
            int duration = 15 + (displayLvl * 15);
            int cooldown = Math.max(60, 240 - displayLvl * 60);
            return Component.translatable("gui.playerstats.ability.howl_buff_desc", radius, duration, cooldown, displayLvl, maxLvl);
        }
        if (descId.contains("scout_vision")) {
            int radius = 16 + ((displayLvl - 1) * 8);
            return Component.translatable("gui.playerstats.ability.scout_vision_desc", radius, displayLvl, maxLvl);
        }
        if (descId.contains("item_retention")) {
            int extraMinutes = displayLvl * 5;
            int totalMinutes = 5 + extraMinutes;
            return Component.translatable("gui.playerstats.ability.item_retention_desc", extraMinutes, totalMinutes, displayLvl, maxLvl);
        }

        String shortKey = descId.replace("attribute.playerstats.", "");
        String descKey = "gui.playerstats.ability." + shortKey + "_desc";
        return Component.translatable(descKey).withStyle(s -> s.withColor(0xDDDDDD));
    }

    private static String formatDecimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String formatSigned(double value) {
        return (value > 0 ? "+" : "") + formatDecimal(value);
    }
}
