package com.esepibe.dmzgodritualmastered.client;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DmzGodRitualMasteredMod.MOD_ID, value = Dist.CLIENT)
public final class ClientAdrenalineEffects {
    private static int shakeTicks = 0;
    private static int maxShakeTicks = 18;
    private static int fovTicks = 0;
    private static int maxFovTicks = 16;

    private ClientAdrenalineEffects() {}

    public static void triggerBurst(int shakeDuration, int fovDuration) {
        if (!AddonConfig.CLIENT_ADRENALINE_CAMERA_FX.get()) return;
        maxShakeTicks = Math.max(1, shakeDuration);
        shakeTicks = maxShakeTicks;
        maxFovTicks = Math.max(1, fovDuration);
        fovTicks = maxFovTicks;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (shakeTicks > 0) shakeTicks--;
        if (fovTicks > 0) fovTicks--;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks <= 0 || !AddonConfig.CLIENT_ADRENALINE_CAMERA_FX.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        float progress = (float) shakeTicks / (float) maxShakeTicks;
        float intensity = progress * progress * 2.4f;
        double time = (mc.level != null ? mc.level.getGameTime() : 0) + event.getPartialTick();
        float yawOffset = (float) (Math.sin(time * 2.9) * intensity);
        float pitchOffset = (float) (Math.cos(time * 3.3) * intensity * 0.85f);
        float rollOffset = (float) (Math.sin(time * 2.3) * intensity * 0.65f);
        event.setYaw(event.getYaw() + yawOffset);
        event.setPitch(event.getPitch() + pitchOffset);
        event.setRoll(event.getRoll() + rollOffset);
    }

    @SubscribeEvent
    public static void onFovModifier(ComputeFovModifierEvent event) {
        if (fovTicks <= 0 || !AddonConfig.CLIENT_ADRENALINE_CAMERA_FX.get()) return;
        float progress = (float) fovTicks / (float) maxFovTicks;
        float punch = (float) Math.sin(progress * Math.PI) * 0.14f;
        event.setNewFovModifier(event.getNewFovModifier() + punch);
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (!AddonConfig.CLIENT_ADRENALINE_VIGNETTE.get()) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;
        MobEffectInstance effect = player.getEffect(AddonEffects.ADRENALINE_MODE.get());
        if (effect == null || effect.getDuration() <= 0) return;

        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        int duration = effect.getDuration();

        float alpha = 0.22f;
        if (duration <= 200) {
            double pulse = 0.5 + 0.5 * Math.sin((player.tickCount + event.getPartialTick()) * 0.45);
            alpha = (float) (0.10 + 0.24 * pulse);
        } else {
            double breathe = 0.5 + 0.5 * Math.sin((player.tickCount + event.getPartialTick()) * 0.12);
            alpha = (float) (0.16 + 0.08 * breathe);
        }

        int a = Math.max(0, Math.min(255, (int) (alpha * 255.0f)));
        int edgeColor = (a << 24) | 0xB81828;
        int clearColor = 0x00B81828;
        int bandH = Math.max(18, height / 7);
        int bandW = Math.max(18, width / 10);

        GuiGraphics gg = event.getGuiGraphics();
        // Top & bottom crimson glow
        gg.fillGradient(0, 0, width, bandH, edgeColor, clearColor);
        gg.fillGradient(0, height - bandH, width, height, clearColor, edgeColor);

        // Subtle side bands
        int sideA = Math.max(0, (int) (a * 0.55f));
        int sideColor = (sideA << 24) | 0xB81828;
        gg.fill(0, 0, bandW / 3, height, sideColor);
        gg.fill(width - (bandW / 3), 0, width, height, sideColor);
    }
}
