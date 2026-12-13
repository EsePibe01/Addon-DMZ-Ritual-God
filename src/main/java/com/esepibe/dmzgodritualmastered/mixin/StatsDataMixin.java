package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.stats.StatsData;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(value = StatsData.class, remap = false)
public abstract class StatsDataMixin {

    @Inject(method = "getFormMultiplier", at = @At("RETURN"), cancellable = true, remap = false)
    private void dmzRitualMastered$onGetFormMultiplier(String statName, CallbackInfoReturnable<Double> cir) {
        StatsData self = (StatsData) (Object) this;
        UUID owner = GodKiRetentionTracker.getOwner(self);
        if (owner == null) {
            try {
                var p = self.getPlayer();
                if (p != null) {
                    owner = p.getUUID();
                    GodKiRetentionTracker.bindStatsOwner(self, p);
                }
            } catch (Throwable ignored) {}
        }
        if (owner == null) {
            return;
        }
        boolean flickering = GodKiRetentionTracker.isFlickering(owner);
        boolean adrenaline = GodKiRetentionTracker.isAdrenalineActive(owner);
        boolean absorbed = GodKiRetentionTracker.hasAbsorbedGodKi(owner);
        if (!flickering && !adrenaline && !absorbed) {
            return;
        }
        if (!flickering && !adrenaline && !GodKiRetentionTracker.isTargetFormActive(self)) {
            return;
        }
        double current = cir.getReturnValue();
        double retained = GodKiRetentionTracker.getRetainedMultiplier(owner, statName, current);
        if (retained > current) {
            cir.setReturnValue(retained);
        }
    }
}
