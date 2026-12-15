package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.client.render.effects.AuraRenderer;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AuraRenderer.class, remap = false)
public abstract class AuraRendererMixin {

    @Inject(method = "renderFusionFlash", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onRenderFusionFlash(
            Player player,
            float timeSinceStart,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int r,
            int g,
            int b,
            CallbackInfo ci
    ) {
        if (player == null) return;
        try {
            StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
            if (data == null || data.getStatus() == null) return;
            // Keep the flash ONLY for real Fusions; suppress the blinding God Ritual rays
            // that fire when reverting to base/SSJ, flickering, or ending Adrenaline.
            if (!data.getStatus().isFused()) {
                ci.cancel();
            }
        } catch (Throwable ignored) {
        }
    }
}
