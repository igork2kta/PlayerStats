package com.playerstats.event;

import com.playerstats.ModAttributes;
import com.playerstats.mixin.ItemEntityAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;

public class ItemRetentionHandler {

    // 5 minutos por nível (5 * 60 * 20 = 6000 ticks)
    public static final int TICKS_PER_LEVEL = 5 * 60 * 20;

    public static void applyItemRetention(ServerPlayer player, ItemEntity itemEntity) {
        if (player == null || itemEntity == null || player.level().isClientSide()) {
            return;
        }

        AttributeInstance retentionAttr = player.getAttribute(ModAttributes.ITEM_RETENTION.get());
        if (retentionAttr == null) {
            return;
        }

        int level = (int) Math.round(retentionAttr.getValue());
        if (level <= 0) {
            return;
        }

        int currentAge = itemEntity.getAge();
        if (currentAge == -32768) {
            return;
        }

        int extraTicks = level * TICKS_PER_LEVEL;
        int newAge = Math.max(-32767, currentAge - extraTicks);
        ((ItemEntityAccessor) itemEntity).playerstats$setAge(newAge);
    }
}
