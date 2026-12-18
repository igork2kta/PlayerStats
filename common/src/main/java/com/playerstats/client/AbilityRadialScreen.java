package com.playerstats.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.playerstats.ModAttributes;
import com.playerstats.event.HomewardCallHandler;
import com.playerstats.items.ModItems;
import com.playerstats.network.ActivateHomewardCallPacket;
import com.playerstats.network.ActivateInfiniteIcePacket;
import com.playerstats.network.PacketHandler;
import com.playerstats.network.RequestEntityUpgradesPacket;
import com.playerstats.util.AttributeUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AbilityRadialScreen extends Screen {

    private static final float INNER_RADIUS = 38.0F;
    private static final float OUTER_RADIUS = 112.0F;
    private static final int ARC_SEGMENTS = 36;

    private final List<RadialEntry> entries = new ArrayList<>();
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
    }

    @Override
    public void tick() {
        super.tick();
        if (keyWasDownOnOpen && !KeyMappings.ACTIVATE_ABILITY_MENU_KEY.isDown()) {
            activateHoveredAndClose();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        updateHoveredSlice(mouseX, mouseY, centerX, centerY);

        // Fundo sutil
        guiGraphics.fill(0, 0, this.width, this.height, 0x55000000);

        int count = entries.size();
        if (count > 0) {
            float sliceAngle = (float) (Math.PI * 2.0D / count);
            float startOffset = (float) (-Math.PI / 2.0D - sliceAngle / 2.0D);

            for (int i = 0; i < count; i++) {
                float a0 = startOffset + i * sliceAngle;
                float a1 = a0 + sliceAngle;
                boolean isHovered = (i == hoveredIndex);
                boolean unlocked = isEntryUnlocked(entries.get(i).id);

                int fillColor;
                if (!unlocked) {
                    fillColor = isHovered ? 0xBB3A2222 : 0x99222228;
                } else if (isHovered) {
                    fillColor = 0xCC2A6B8F;
                } else {
                    fillColor = 0xAA1B2330;
                }

                drawRingSector(guiGraphics.pose().last().pose(), centerX, centerY, INNER_RADIUS, OUTER_RADIUS, a0, a1, fillColor);
                drawRingSector(guiGraphics.pose().last().pose(), centerX, centerY, OUTER_RADIUS - 2.0F, OUTER_RADIUS, a0, a1,
                        isHovered ? 0xFF55DDFF : 0x88445566);
            }

            // Hub central
            drawFilledCircle(guiGraphics.pose().last().pose(), centerX, centerY, INNER_RADIUS - 2.0F, 0xCC111620);

            // Icones e nomes nas fatias
            float midRadius = (INNER_RADIUS + OUTER_RADIUS) * 0.5F;
            for (int i = 0; i < count; i++) {
                RadialEntry entry = entries.get(i);
                float midAngle = startOffset + (i + 0.5F) * sliceAngle;
                int ix = Math.round(centerX + (float) Math.cos(midAngle) * midRadius);
                int iy = Math.round(centerY + (float) Math.sin(midAngle) * midRadius);

                guiGraphics.renderItem(entry.icon, ix - 8, iy - 14);

                boolean unlocked = isEntryUnlocked(entry.id);
                int textColor = !unlocked ? 0x888888 : (i == hoveredIndex ? 0xFFFFFF : 0xDDDDDD);
                guiGraphics.drawCenteredString(this.font, entry.name, ix, iy + 6, textColor);
            }
        }

        // Texto informativo no centro
        renderCenterHubText(guiGraphics, centerX, centerY);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderCenterHubText(GuiGraphics guiGraphics, int centerX, int centerY) {
        if (hoveredIndex < 0 || hoveredIndex >= entries.size()) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("gui.playerstats.radial.select"), centerX, centerY - 4, 0xCCCCCC);
            return;
        }

        RadialEntry entry = entries.get(hoveredIndex);
        boolean unlocked = isEntryUnlocked(entry.id);

        if (!unlocked) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("gui.playerstats.radial.locked"), centerX, centerY - 4, 0xFF5555);
            return;
        }

        if ("infinite_ice".equals(entry.id)) {
            ClientAttributeCache.HomewardCallStatus status = ClientAttributeCache.getHomewardCallStatus();
            if (status != null) {
                int active = status.getRemainingIceActiveSeconds();
                if (active > 0) {
                    guiGraphics.drawCenteredString(this.font, Component.translatable("gui.playerstats.radial.active_time", active + "s"), centerX, centerY - 4, 0x55FFFF);
                    return;
                }
                int cooldown = status.getRemainingIceCooldownSeconds();
                if (cooldown > 0) {
                    String remText = cooldown >= 60
                            ? String.format(Locale.ROOT, "%dm %02ds", cooldown / 60, cooldown % 60)
                            : cooldown + "s";
                    guiGraphics.drawCenteredString(this.font, Component.literal(remText), centerX, centerY - 4, 0xFFAA00);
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
                    guiGraphics.drawCenteredString(this.font, Component.literal(remText), centerX, centerY - 4, 0xFFAA00);
                    return;
                }
                int color = status.hasEnoughXp() && status.inRange() ? 0x55FF55 : 0xFF5555;
                Component costLabel;
                if (status.isInterdimensional()) {
                    costLabel = Component.translatable("gui.playerstats.radial.cost_levels", status.cost());
                } else {
                    int approxLevels = HomewardCallHandler.getApproximateLevels(status.cost());
                    costLabel = Component.translatable("gui.playerstats.radial.cost_points", status.cost(), approxLevels);
                }
                guiGraphics.drawCenteredString(this.font, costLabel, centerX, centerY - 4, color);
                return;
            }
        }

        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.playerstats.radial.ready"), centerX, centerY - 4, 0x55FFFF);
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (hoveredIndex >= 0 && hoveredIndex < entries.size()) {
                activateHoveredAndClose();
                return true;
            }
            this.onClose();
            return true;
        }
        if (button == 1) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Mantem o fundo nitido sem o efeito de desfoque (blur) padrao de telas no 1.21.1
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void drawRingSector(Matrix4f pose, float cx, float cy, float innerR, float outerR, float startAngle, float endAngle, int argb) {
        float a = ((argb >> 24) & 0xFF) / 255.0F;
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= ARC_SEGMENTS; i++) {
            float t = (float) i / ARC_SEGMENTS;
            float angle = startAngle + t * (endAngle - startAngle);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);

            buffer.addVertex(pose, cx + cos * outerR, cy + sin * outerR, 0.0F).setColor(r, g, b, a);
            buffer.addVertex(pose, cx + cos * innerR, cy + sin * innerR, 0.0F).setColor(r, g, b, a);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static void drawFilledCircle(Matrix4f pose, float cx, float cy, float radius, int argb) {
        float a = ((argb >> 24) & 0xFF) / 255.0F;
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(pose, cx, cy, 0.0F).setColor(r, g, b, a);
        for (int i = 0; i <= ARC_SEGMENTS; i++) {
            float angle = (float) (i * Math.PI * 2.0D / ARC_SEGMENTS);
            buffer.addVertex(pose, cx + (float) Math.cos(angle) * radius, cy + (float) Math.sin(angle) * radius, 0.0F).setColor(r, g, b, a);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private record RadialEntry(String id, Component name, ItemStack icon, Runnable onActivate) {
    }
}
