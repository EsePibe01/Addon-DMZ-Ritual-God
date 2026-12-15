package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.GodRitualHelper;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(value = GodRitualHelper.class, remap = false)
public abstract class GodRitualHelperMixin {

    @Inject(method = "isActiveForm", at = @At("RETURN"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onIsActiveForm(StatsData data, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || data == null || !data.getCharacter().hasActiveForm()) {
            return;
        }
        UUID owner = GodKiRetentionTracker.getOwner(data);
        if (owner == null) {
            try {
                var p = data.getPlayer();
                if (p != null) {
                    owner = p.getUUID();
                    GodKiRetentionTracker.bindStatsOwner(data, p);
                }
            } catch (Throwable ignored) {}
        }
        if (owner != null && GodKiRetentionTracker.isFlickering(owner)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "shellAlpha", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onShellAlpha(StatsData stats, double time, CallbackInfoReturnable<Float> cir) {
        if (stats == null || stats.getStatus() == null) return;
        try {
            if (!stats.getStatus().isInGodRitual()) {
                cir.setReturnValue(0.0f);
            }
        } catch (Throwable ignored) {
        }
    }
}
