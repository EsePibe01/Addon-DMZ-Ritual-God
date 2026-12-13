package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.TransformationsHelper;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(value = TransformationsHelper.class, remap = false)
public abstract class TransformationsHelperMixin {

    @Inject(method = "hasGodKi", at = @At("RETURN"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onHasGodKi(StatsData statsData, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || statsData == null) return;
        UUID owner = GodKiRetentionTracker.getOwner(statsData);
        if (owner == null && statsData.getPlayer() != null) {
            owner = statsData.getPlayer().getUUID();
            GodKiRetentionTracker.bindStatsOwner(statsData, statsData.getPlayer());
        }
        if (owner == null) return;
        if (GodKiRetentionTracker.isAdrenalineActive(owner)
                || GodKiRetentionTracker.isFlickering(owner)
                || (GodKiRetentionTracker.hasAbsorbedGodKi(owner) && GodKiRetentionTracker.isTargetFormActive(statsData))) {
            cir.setReturnValue(true);
        }
    }
}
