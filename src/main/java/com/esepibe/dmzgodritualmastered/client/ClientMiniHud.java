package com.esepibe.dmzgodritualmastered.client;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = DmzGodRitualMasteredMod.MOD_ID, value = Dist.CLIENT)
public final class ClientMiniHud {
    private static double masteryPercent = 0.0;
    private static double displayedMastery = 0.0;
    private static int adrenalineRemainingTicks = 0;
    private static int adrenalineTotalTicks = 1800;
    private static int adrenalineCooldownSeconds = 0;
    private static int adrenalineExhaustionSeconds = 0;
    private static boolean hasDivinePower = false;
    private static boolean hudVisible = false;
    private static boolean isSaiyan = false;
    private static long lastUpdateMs = 0L;
    private static int localTickCounter = 0;

    private ClientMiniHud() {}

    public static void updateState(double mastery, int adrTicks, int adrTotalTicks, int cdSeconds, int exhSeconds, boolean divinePower, boolean visible, boolean saiyan) {
        masteryPercent = Math.max(0.0, Math.min(100.0, mastery));
        adrenalineRemainingTicks = Math.max(0, adrTicks);
        int safeTotal = Math.max(20, adrTotalTicks);
        adrenalineTotalTicks = Math.max(safeTotal, adrenalineRemainingTicks);
        adrenalineCooldownSeconds = Math.max(0, cdSeconds);
        adrenalineExhaustionSeconds = Math.max(0, exhSeconds);
        hasDivinePower = divinePower;
        hudVisible = visible;
        isSaiyan = saiyan;
        lastUpdateMs = System.currentTimeMillis();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        masteryPercent = 0.0;
        displayedMastery = 0.0;
        adrenalineRemainingTicks = 0;
        adrenalineTotalTicks = 1800;
        adrenalineCooldownSeconds = 0;
        adrenalineExhaustionSeconds = 0;
        hasDivinePower = false;
        hudVisible = false;
        isSaiyan = false;
        lastUpdateMs = 0L;
        localTickCounter = 0;
        GodKiRetentionTracker.clearClientStates();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.player == null) return;

        // Smooth interpolation for the Ki gauge
        displayedMastery += (masteryPercent - displayedMastery) * 0.20;
        if (Math.abs(masteryPercent - displayedMastery) < 0.05) {
            displayedMastery = masteryPercent;
        }

        if (adrenalineRemainingTicks > 0) {
            adrenalineRemainingTicks--;
        }
        localTickCounter++;
        if (localTickCounter >= 20) {
            localTickCounter = 0;
            if (adrenalineCooldownSeconds > 0) {
                adrenalineCooldownSeconds--;
            }
            if (adrenalineExhaustionSeconds > 0) {
                adrenalineExhaustionSeconds--;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        if (!AddonConfig.CLIENT_MINI_HUD_ENABLED.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;

        boolean alwaysShow = AddonConfig.CLIENT_MINI_HUD_ALWAYS_SHOW.get();
        if (!isSaiyan || (!alwaysShow && (!hudVisible || adrenalineRemainingTicks <= 0))) return;

        int screenW = event.getWindow().getGuiScaledWidth();
        int screenH = event.getWindow().getGuiScaledHeight();
        int boxW = 148;
        int boxH = 38;
        int margin = 8;

        String corner = AddonConfig.CLIENT_MINI_HUD_CORNER.get();
        int x;
        int y;
        if ("TOP_RIGHT".equalsIgnoreCase(corner)) {
            x = screenW - boxW - margin;
            y = margin;
        } else if ("TOP_LEFT".equalsIgnoreCase(corner)) {
            x = margin;
            y = margin;
        } else if ("BOTTOM_RIGHT".equalsIgnoreCase(corner)) {
            x = screenW - boxW - margin;
            y = screenH - boxH - margin;
        } else {
            x = margin;
            y = screenH - boxH - margin;
        }

        GuiGraphics gg = event.getGuiGraphics();
        Font font = mc.font;
        double animTime = mc.player.tickCount + event.getPartialTick();
        boolean adrenalineActive = adrenalineRemainingTicks > 0;
        boolean adrenalineUrgent = adrenalineActive && adrenalineRemainingTicks <= 200;
        boolean ready = !adrenalineActive && adrenalineCooldownSeconds <= 0 && masteryPercent >= 100.0;

        float pulse = (float) (0.5 + 0.5 * Math.sin(animTime * (adrenalineUrgent ? 0.55 : (adrenalineActive ? 0.28 : 0.14))));

        // 1. Outer DBZ aura glow when Adrenaline or Divine Power is active
        if (adrenalineActive || hasDivinePower || ready) {
            int glowAlpha = (int) ((adrenalineActive ? (55 + 55 * pulse) : (28 + 24 * pulse)));
            int glowRgb = adrenalineActive ? 0xE81E38 : (hasDivinePower ? 0xFFB820 : 0xD94058);
            int glowColor = (Math.max(0, Math.min(255, glowAlpha)) << 24) | glowRgb;
            gg.fill(x - 1, y - 1, x + boxW + 1, y + boxH + 1, glowColor);
        }

        // 2. Beveled metallic DBZ frame (chamfered corners)
        int bgTop = adrenalineActive ? 0xDD1F0810 : 0xDD120B16;
        int bgBottom = adrenalineActive ? 0xEE0D0408 : 0xEE08050C;
        gg.fillGradient(x + 2, y, x + boxW - 2, y + boxH, bgTop, bgBottom);
        gg.fill(x, y + 2, x + 2, y + boxH - 2, bgTop);
        gg.fill(x + boxW - 2, y + 2, x + boxW, y + boxH - 2, bgBottom);

        // Metallic trim (crimson-gold in Adrenaline, gold in Divine Power, steel-crimson otherwise)
        int trimPrimary = adrenalineActive ? 0xFFFF3850 : (hasDivinePower ? 0xFFFFD640 : 0xFFC85A68);
        int trimSecondary = adrenalineActive ? 0xFFFFC845 : (hasDivinePower ? 0xFFE86A38 : 0xFF6E2A38);
        gg.fill(x + 2, y, x + boxW - 2, y + 1, trimPrimary);
        gg.fill(x + 2, y + boxH - 1, x + boxW - 2, y + boxH, trimSecondary);
        gg.fill(x, y + 2, x + 1, y + boxH - 2, trimPrimary);
        gg.fill(x + boxW - 1, y + 2, x + boxW, y + boxH - 2, trimSecondary);
        // Corner bevel pixels
        gg.fill(x + 1, y + 1, x + 2, y + 2, trimPrimary);
        gg.fill(x + boxW - 2, y + 1, x + boxW - 1, y + 2, trimPrimary);
        gg.fill(x + 1, y + boxH - 2, x + 2, y + boxH - 1, trimSecondary);
        gg.fill(x + boxW - 2, y + boxH - 2, x + boxW - 1, y + boxH - 1, trimSecondary);

        // 3. Left Divine Ki Orb Emblem
        int orbCx = x + 14;
        int orbCy = y + boxH / 2;
        int orbOuter = adrenalineActive ? 0xFFFF2A45 : (hasDivinePower ? 0xFFFFC830 : (ready ? 0xFFE84860 : 0xFF5A4050));
        int orbMid = adrenalineActive ? 0xFFFF8840 : (hasDivinePower ? 0xFFFFF080 : (ready ? 0xFFFFAA50 : 0xFF8A6878));
        int orbCore = (adrenalineActive || hasDivinePower || ready) ? 0xFFFFFFFF : 0xFFCCBBCC;

        // Pulsing ring
        int ringExpand = (adrenalineActive || ready) && pulse > 0.6f ? 1 : 0;
        gg.fill(orbCx - 7 - ringExpand, orbCy - 5, orbCx + 7 + ringExpand, orbCy + 5, (0x66 << 24) | (orbOuter & 0x00FFFFFF));
        gg.fill(orbCx - 5, orbCy - 7 - ringExpand, orbCx + 5, orbCy + 7 + ringExpand, (0x66 << 24) | (orbOuter & 0x00FFFFFF));
        // Orb body
        gg.fill(orbCx - 5, orbCy - 5, orbCx + 5, orbCy + 5, orbOuter);
        gg.fill(orbCx - 3, orbCy - 3, orbCx + 3, orbCy + 3, orbMid);
        gg.fill(orbCx - 1, orbCy - 1, orbCx + 1, orbCy + 1, orbCore);

        // 4. Right side content (Header + Glossy Segmented Ki Gauge + Status)
        int contentX = x + 27;
        int contentW = boxW - 33;

        String headerText = Component.translatable(
                "hud.dmzgodritualmastered.mastery",
                String.format(Locale.US, "%.1f", displayedMastery)
        ).getString();
        int headerColor = adrenalineActive ? 0xFFFFD860 : 0xFFFFE680;
        gg.drawString(font, headerText, contentX, y + 5, headerColor, true);

        // Energy bar frame
        int barX = contentX;
        int barY = y + 16;
        int barW = contentW;
        int barH = 7;
        gg.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xFF09040A);
        gg.fill(barX, barY, barX + barW, barY + barH, 0xFF23131D);

        double ratio = adrenalineActive
                ? Math.max(0.0, Math.min(1.0, (double) adrenalineRemainingTicks / Math.max(1.0, (double) adrenalineTotalTicks)))
                : Math.max(0.0, Math.min(1.0, displayedMastery / 100.0));
        int fillW = (int) Math.round(ratio * barW);

        if (fillW > 0) {
            int barTop = adrenalineActive ? 0xFFFF5A36 : (displayedMastery >= 100.0 ? 0xFFFF4258 : 0xFFFFDF50);
            int barBot = adrenalineActive ? 0xFFB80E28 : (displayedMastery >= 100.0 ? 0xFFB81830 : 0xFFE66B18);
            gg.fillGradient(barX, barY, barX + fillW, barY + barH, barTop, barBot);
            // Glossy anime top highlight
            gg.fill(barX, barY, barX + fillW, barY + 2, 0x66FFFFFF);

            // Animated Ki shimmer sweeping across the bar when full or in Adrenaline
            if (adrenalineActive || displayedMastery >= 99.5) {
                int sweepPos = (int) ((animTime * 3.5) % (barW + 24)) - 12;
                int sStart = Math.max(barX, barX + sweepPos);
                int sEnd = Math.min(barX + fillW, barX + sweepPos + 10);
                if (sEnd > sStart) {
                    gg.fill(sStart, barY, sEnd, barY + barH, 0x77FFF4B0);
                }
            }

            // Fiery leading edge tip during Adrenaline
            if (adrenalineActive && fillW >= 2) {
                gg.fill(barX + fillW - 2, barY, barX + fillW, barY + barH, 0xFFFFF8D0);
            }
        }

        // DBZ 5-segment gauge notches (every 20%)
        for (int seg = 1; seg <= 4; seg++) {
            int notchX = barX + (barW * seg) / 5;
            gg.fill(notchX, barY, notchX + 1, barY + barH, 0x88000000);
        }

        // Bottom status line
        String statusText;
        int statusColor;
        if (adrenalineActive) {
            statusText = Component.translatable("hud.dmzgodritualmastered.adrenaline_active", formatSeconds(adrenalineRemainingTicks / 20)).getString();
            statusColor = adrenalineUrgent && pulse > 0.5f ? 0xFFFFFFFF : 0xFFFF6070;
        } else if (adrenalineExhaustionSeconds > 0) {
            statusText = Component.translatable("hud.dmzgodritualmastered.adrenaline_exhausted", formatSeconds(adrenalineExhaustionSeconds)).getString();
            statusColor = 0xFF7FA6C9;
        } else if (adrenalineCooldownSeconds > 0) {
            statusText = Component.translatable("hud.dmzgodritualmastered.adrenaline_cd", formatSeconds(adrenalineCooldownSeconds)).getString();
            statusColor = 0xFFB0A8B8;
        } else if (masteryPercent >= 100.0) {
            statusText = Component.translatable("hud.dmzgodritualmastered.adrenaline_ready").getString();
            statusColor = 0xFF66FF99;
        } else {
            statusText = Component.translatable("hud.dmzgodritualmastered.adrenaline_locked").getString();
            statusColor = 0xFF8E8294;
        }
        gg.drawString(font, statusText, contentX, y + 26, statusColor, true);
    }

    private static String formatSeconds(int totalSec) {
        int s = Math.max(0, totalSec);
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }
}
