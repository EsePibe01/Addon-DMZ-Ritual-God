package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.client.render.effects.GodRitualShellEffect;
import com.dragonminez.common.stats.StatsData;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GodRitualShellEffect.class, remap = false)
public abstract class GodRitualShellEffectMixin {

    @Inject(method = "wrap", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onWrap(
            Player player,
            StatsData stats,
            MultiBufferSource source,
            float partialTick,
            CallbackInfoReturnable<MultiBufferSource> cir
    ) {
        if (player == null || stats == null || stats.getStatus() == null) return;
        try {
            // Only allow the blinding white ritual shell while actually inside the God Ritual itself;
            // suppress it when reverting from SSJ God, flickering, or in Adrenaline mode.
            if (!stats.getStatus().isInGodRitual()
                    || GodKiRetentionTracker.isAdrenalineActive(player.getUUID())
                    || GodKiRetentionTracker.isFlickering(player.getUUID())) {
                cir.setReturnValue(source);
            }
        } catch (Throwable ignored) {
        }
    }
}
