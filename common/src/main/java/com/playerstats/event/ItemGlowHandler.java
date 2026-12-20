package com.playerstats.event;

import com.playerstats.ModAttributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Applies a glowing outline to items dropped by a player upon death when Item Glow is active.
 */
public class ItemGlowHandler {

    public static void applyItemGlow(ServerPlayer player, ItemEntity itemEntity) {
        if (player == null || itemEntity == null || player.level().isClientSide()) {
            return;
        }

        if (!player.isDeadOrDying()) {
            return;
        }

        AttributeInstance glowAttr = player.getAttribute(ModAttributes.ITEM_GLOW.get());
        if (glowAttr == null || glowAttr.getValue() < 1.0D) {
            return;
        }

        itemEntity.setGlowingTag(true);
    }
}
