package com.esepibe.dmzgodritualmastered.client;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DmzGodRitualMasteredMod.MOD_ID, value = Dist.CLIENT)
public final class ClientAdrenalineEffects {
    private static final ResourceLocation ADRENALINE_VIGNETTE =
            new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "textures/misc/adrenaline_vignette.png");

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
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        shakeTicks = 0;
        fovTicks = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (shakeTicks > 0) shakeTicks--;
        if (fovTicks > 0) fovTicks--;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks <= 0 || !AddonConfig.CLIENT_ADRENALINE_CAMERA_FX.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        float progress = (float) shakeTicks / (float) maxShakeTicks;
        float intensity = progress * progress * 2.4f;
        double time = (mc.level != null ? mc.level.getGameTime() : 0) + event.getPartialTick();

        boolean thirdPerson = !mc.options.getCameraType().isFirstPerson();
        float aimScale = thirdPerson ? 0.35f : 1.0f;
        float rollScale = thirdPerson ? 0.95f : 0.65f;

        float yawOffset = (float) (Math.sin(time * 2.9) * intensity * aimScale);
        float pitchOffset = (float) (Math.cos(time * 3.3) * intensity * 0.85f * aimScale);
        float rollOffset = (float) (Math.sin(time * 2.3) * intensity * rollScale);
        event.setYaw(event.getYaw() + yawOffset);
        event.setPitch(event.getPitch() + pitchOffset);
        event.setRoll(event.getRoll() + rollOffset);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFovModifier(ComputeFovModifierEvent event) {
        if (fovTicks <= 0 || !AddonConfig.CLIENT_ADRENALINE_CAMERA_FX.get()) return;
        Minecraft mc = Minecraft.getInstance();
        boolean thirdPerson = !mc.options.getCameraType().isFirstPerson();
        float progress = (float) fovTicks / (float) maxFovTicks;
        float maxPunch = thirdPerson ? 0.08f : 0.14f;
        float punch = (float) Math.sin(progress * Math.PI) * maxPunch;
        event.setNewFovModifier(event.getNewFovModifier() + punch);
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.VIGNETTE.type()) return;
        if (!AddonConfig.CLIENT_ADRENALINE_VIGNETTE.get()) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;
        MobEffectInstance effect = player.getEffect(AddonEffects.ADRENALINE_MODE.get());
        if (effect == null || effect.getDuration() <= 0) return;

        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        int duration = effect.getDuration();

        float alpha;
        if (duration <= 200) {
            double pulse = 0.5 + 0.5 * Math.sin((player.tickCount + event.getPartialTick()) * 0.38);
            alpha = (float) (0.42 + 0.26 * pulse);
        } else {
            double breathe = 0.5 + 0.5 * Math.sin((player.tickCount + event.getPartialTick()) * 0.10);
            alpha = (float) (0.38 + 0.12 * breathe);
        }

        GuiGraphics gg = event.getGuiGraphics();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        gg.setColor(1.0f, 1.0f, 1.0f, alpha);
        gg.blit(ADRENALINE_VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);

        gg.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
