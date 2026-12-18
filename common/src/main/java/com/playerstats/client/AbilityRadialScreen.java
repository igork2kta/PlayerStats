package com.playerstats.client;

import com.playerstats.ModAttributes;
import com.playerstats.event.HomewardCallHandler;
import com.playerstats.items.ModItems;
import com.playerstats.network.ActivateHomewardCallPacket;
import com.playerstats.network.ActivateInfiniteIcePacket;
import com.playerstats.network.PacketHandler;
import com.playerstats.network.RequestEntityUpgradesPacket;
import com.playerstats.util.AttributeUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AbilityRadialScreen extends Screen {

    private static final int INNER_RADIUS = 38;
    private static final int OUTER_RADIUS = 112;

    private final List<RadialEntry> entries = new ArrayList<>();
    private final List<RingSpan> ringSpans = new ArrayList<>();
    private int hoveredIndex = -1;
    private boolean keyWasDownOnOpen = false;

    public AbilityRadialScreen() {
        super(Component.translatable("gui.playerstats.radial.title"));
    }

    @Override
    protected void init() {
        super.init();
        entries.clear();

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            PacketHandler.sendToServer(new RequestEntityUpgradesPacket(mc.player.getId()));
        }

        keyWasDownOnOpen = KeyMappings.ACTIVATE_ABILITY_MENU_KEY.isDown();

        entries.add(new RadialEntry(
                "infinite_ice",
                Component.translatable("attribute.playerstats.infinite_ice"),
                new ItemStack(ModItems.INFINITE_ICE.get()),
                () -> PacketHandler.sendToServer(new ActivateInfiniteIcePacket())
        ));

        entries.add(new RadialEntry(
                "homeward_call",
                Component.translatable("attribute.playerstats.homeward_call"),
                new ItemStack(Items.COMPASS),
                () -> PacketHandler.sendToServer(new ActivateHomewardCallPacket())
        ));

        buildRingSpans();
    }

    @Override
    public void tick() {
        super.tick();
        if (keyWasDownOnOpen && !KeyMappings.ACTIVATE_ABILITY_MENU_KEY.isDown()) {
            activateHoveredAndClose();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Sem desfoque (blur) ao fundo
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        updateHoveredSlice(mouseX, mouseY, centerX, centerY);

        guiGraphics.fill(0, 0, this.width, this.height, 0x55000000);

        int count = entries.size();
        if (count > 0) {
            double sliceAngle = Math.PI * 2.0D / count;
            double startOffset = -Math.PI / 2.0D - sliceAngle / 2.0D;

            drawRadialRing(guiGraphics, centerX, centerY);

            float midRadius = (INNER_RADIUS + OUTER_RADIUS) * 0.5F;
            for (int i = 0; i < count; i++) {
                RadialEntry entry = entries.get(i);
                double midAngle = startOffset + (i + 0.5D) * sliceAngle;
                int ix = (int) Math.round(centerX + Math.cos(midAngle) * midRadius);
                int iy = (int) Math.round(centerY + Math.sin(midAngle) * midRadius);

                guiGraphics.item(entry.icon, ix - 8, iy - 14);

                boolean unlocked = isEntryUnlocked(entry.id);
                int textColor = !unlocked ? 0xFF888888 : (i == hoveredIndex ? 0xFFFFFFFF : 0xFFDDDDDD);
                drawCentered(guiGraphics, entry.name, ix, iy + 6, textColor);
            }
        }

        renderCenterHubText(guiGraphics, centerX, centerY);

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void buildRingSpans() {
        ringSpans.clear();
        int count = entries.size();
        if (count <= 0) return;

        double sliceAngle = Math.PI * 2.0D / count;
        double startOffset = -Math.PI / 2.0D - sliceAngle / 2.0D;

        int innerSq = INNER_RADIUS * INNER_RADIUS;
        int outerSq = OUTER_RADIUS * OUTER_RADIUS;
        int borderSq = (OUTER_RADIUS - 2) * (OUTER_RADIUS - 2);

        for (int dy = -OUTER_RADIUS; dy <= OUTER_RADIUS; dy++) {
            int dySq = dy * dy;
            int maxDx = (int) Math.floor(Math.sqrt(outerSq - dySq));

            int spanStart = -maxDx;
            int currentType = -999; // -2 = inner, >=0 = slice index, <= -100 = border (-100 - sliceIndex)

            for (int dx = -maxDx; dx <= maxDx; dx++) {
                int distSq = dx * dx + dySq;
                int type;
                if (distSq < innerSq) {
                    type = -2;
                } else {
                    double angle = Math.atan2(dy, dx);
                    double normalized = (angle - startOffset) % (Math.PI * 2.0D);
                    if (normalized < 0) normalized += Math.PI * 2.0D;
                    int idx = Math.min(count - 1, (int) (normalized / sliceAngle));
                    type = (distSq >= borderSq) ? (-100 - idx) : idx;
                }

                if (type != currentType) {
                    if (currentType != -999 && dx > spanStart) {
                        ringSpans.add(new RingSpan(dy, spanStart, dx, currentType));
                    }
                    spanStart = dx;
                    currentType = type;
                }
            }
            if (currentType != -999 && maxDx + 1 > spanStart) {
                ringSpans.add(new RingSpan(dy, spanStart, maxDx + 1, currentType));
            }
        }
    }

    private void drawRadialRing(GuiGraphicsExtractor guiGraphics, int cx, int cy) {
        for (RingSpan span : ringSpans) {
            int color;
            if (span.type == -2) {
                color = 0xCC111620;
            } else if (span.type <= -100) {
                int idx = -100 - span.type;
                color = (idx == hoveredIndex) ? 0xFF55DDFF : 0x88445566;
            } else {
                int idx = span.type;
                boolean isHovered = (idx == hoveredIndex);
                boolean unlocked = isEntryUnlocked(entries.get(idx).id);
                if (!unlocked) {
                    color = isHovered ? 0xBB3A2222 : 0x99222228;
                } else if (isHovered) {
                    color = 0xCC2A6B8F;
                } else {
                    color = 0xAA1B2330;
                }
            }
            guiGraphics.fill(cx + span.x0, cy + span.dy, cx + span.x1, cy + span.dy + 1, color);
        }
    }

    private void renderCenterHubText(GuiGraphicsExtractor guiGraphics, int centerX, int centerY) {
        if (hoveredIndex < 0 || hoveredIndex >= entries.size()) {
            drawCentered(guiGraphics, Component.translatable("gui.playerstats.radial.select"), centerX, centerY - 4, 0xFFCCCCCC);
            return;
        }

        RadialEntry entry = entries.get(hoveredIndex);
        boolean unlocked = isEntryUnlocked(entry.id);

        if (!unlocked) {
            drawCentered(guiGraphics, Component.translatable("gui.playerstats.radial.locked"), centerX, centerY - 4, 0xFFFF5555);
            return;
        }

        if ("infinite_ice".equals(entry.id)) {
            ClientAttributeCache.HomewardCallStatus status = ClientAttributeCache.getHomewardCallStatus();
            if (status != null) {
                int active = status.getRemainingIceActiveSeconds();
                if (active > 0) {
                    drawCentered(guiGraphics, Component.translatable("gui.playerstats.radial.active_time", active + "s"), centerX, centerY - 4, 0xFF55FFFF);
                    return;
                }
                int cooldown = status.getRemainingIceCooldownSeconds();
                if (cooldown > 0) {
                    String remText = cooldown >= 60
                            ? String.format(Locale.ROOT, "%dm %02ds", cooldown / 60, cooldown % 60)
                            : cooldown + "s";
                    drawCentered(guiGraphics, Component.literal(remText), centerX, centerY - 4, 0xFFFFAA00);
                    return;
                }
            }
        }

        if ("homeward_call".equals(entry.id)) {
            ClientAttributeCache.HomewardCallStatus status = ClientAttributeCache.getHomewardCallStatus();
            if (status != null) {
                int remaining = status.getRemainingCooldownSeconds();
                if (remaining > 0) {
                    String remText = remaining >= 60
                            ? String.format(Locale.ROOT, "%dm %02ds", remaining / 60, remaining % 60)
                            : remaining + "s";
                    drawCentered(guiGraphics, Component.literal(remText), centerX, centerY - 4, 0xFFFFAA00);
                    return;
                }
                int color = status.hasEnoughXp() && status.inRange() ? 0xFF55FF55 : 0xFFFF5555;
                Component costLabel;
                if (status.isInterdimensional()) {
                    costLabel = Component.translatable("gui.playerstats.radial.cost_levels", status.cost());
                } else {
                    int approxLevels = HomewardCallHandler.getApproximateLevels(status.cost());
                    costLabel = Component.translatable("gui.playerstats.radial.cost_points", status.cost(), approxLevels);
                }
                drawCentered(guiGraphics, costLabel, centerX, centerY - 4, color);
                return;
            }
        }

        drawCentered(guiGraphics, Component.translatable("gui.playerstats.radial.ready"), centerX, centerY - 4, 0xFF55FFFF);
    }

    private void drawCentered(GuiGraphicsExtractor guiGraphics, Component text, int centerX, int y, int color) {
        int width = this.font.width(text);
        guiGraphics.text(this.font, text, centerX - width / 2, y, color, true);
    }

    private void updateHoveredSlice(int mouseX, int mouseY, int centerX, int centerY) {
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        double dist = Math.sqrt(dx * dx + dy * dy);

        if (dist < INNER_RADIUS || dist > OUTER_RADIUS + 24.0D || entries.isEmpty()) {
            hoveredIndex = -1;
            return;
        }

        double angle = Math.atan2(dy, dx);
        double sliceAngle = Math.PI * 2.0D / entries.size();
        double startOffset = -Math.PI / 2.0D - sliceAngle / 2.0D;
        double normalized = (angle - startOffset) % (Math.PI * 2.0D);
        if (normalized < 0) {
            normalized += Math.PI * 2.0D;
        }

        hoveredIndex = Math.min(entries.size() - 1, (int) (normalized / sliceAngle));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == 0) {
            if (hoveredIndex >= 0 && hoveredIndex < entries.size()) {
                activateHoveredAndClose();
                return true;
            }
            this.onClose();
            return true;
        }
        if (event.button() == 1) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    private void activateHoveredAndClose() {
        if (hoveredIndex >= 0 && hoveredIndex < entries.size()) {
            RadialEntry entry = entries.get(hoveredIndex);
            this.onClose();
            entry.onActivate.run();
        } else {
            this.onClose();
        }
    }

    private boolean isEntryUnlocked(String id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        if ("infinite_ice".equals(id)) {
            return AttributeUtils.getAttributeValue(mc.player, ModAttributes.INFINITE_ICE) >= 1.0D;
        }
        if ("homeward_call".equals(id)) {
            return AttributeUtils.getAttributeValue(mc.player, ModAttributes.HOMEWARD_CALL) >= 1.0D;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record RadialEntry(String id, Component name, ItemStack icon, Runnable onActivate) {
    }

    private record RingSpan(int dy, int x0, int x1, int type) {
    }
}
