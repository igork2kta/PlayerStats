package com.playerstats.client;

import com.playerstats.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class KeyBindings {

    public static void handleClientTick() {
        boolean sameStatsKey = !KeyMappings.OPEN_STATS_KEY.isUnbound()
                && KeyMappings.OPEN_STATS_KEY.same(KeyMappings.OPEN_ENTITY_STATS_KEY);

        if (sameStatsKey) {
            boolean pressed = false;
            while (KeyMappings.OPEN_ENTITY_STATS_KEY.consumeClick()) {
                pressed = true;
            }
            while (KeyMappings.OPEN_STATS_KEY.consumeClick()) {
                pressed = true;
            }

            if (pressed && !tryOpenTargetEntityStats()) {
                Minecraft.getInstance().setScreen(new StatsScreen());
            }
        } else {
            boolean openedEntityStats = false;
            if (KeyMappings.OPEN_ENTITY_STATS_KEY.consumeClick()) {
                openedEntityStats = tryOpenTargetEntityStats();
            }

            if (!openedEntityStats && KeyMappings.OPEN_STATS_KEY.consumeClick()) {
                Minecraft.getInstance().setScreen(new StatsScreen());
            }
        }

        if (KeyMappings.ACTIVATE_ABILITY_MENU_KEY.consumeClick()) {
            Minecraft.getInstance().setScreen(new AbilityRadialScreen());
        }

        // Ritmo acelerado de colocação: se estiver segurando Infinite Ice e segurando o botão direito
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getMainHandItem().is(com.playerstats.items.ModItems.INFINITE_ICE.get())) {
            if (mc.options.keyUse.isDown()) {
                reduceRightClickDelay(mc);
            }
        }
    }

    private static boolean tryOpenTargetEntityStats() {
        Minecraft mc = Minecraft.getInstance();
        HitResult hit = mc.hitResult;

        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity entity) {
            mc.setScreen(new StatsScreen(entity));
            return true;
        }

        Player player = mc.player;
        if (player != null && player.getVehicle() instanceof LivingEntity vehicle) {
            mc.setScreen(new StatsScreen(vehicle));
            return true;
        }

        return false;
    }

    private static java.lang.reflect.Field rightClickDelayField = null;
    private static boolean fieldLookupFailed = false;

    private static void reduceRightClickDelay(Minecraft mc) {
        if (fieldLookupFailed) return;
        try {
            if (rightClickDelayField == null) {
                try {
                    rightClickDelayField = Minecraft.class.getDeclaredField("rightClickDelay");
                } catch (NoSuchFieldException e) {
                    rightClickDelayField = Minecraft.class.getDeclaredField("f_91060_");
                }
                rightClickDelayField.setAccessible(true);
            }
            int currentDelay = rightClickDelayField.getInt(mc);
            if (currentDelay > 1) {
                rightClickDelayField.setInt(mc, 1);
            }
        } catch (Exception e) {
            fieldLookupFailed = true;
        }
    }
}
