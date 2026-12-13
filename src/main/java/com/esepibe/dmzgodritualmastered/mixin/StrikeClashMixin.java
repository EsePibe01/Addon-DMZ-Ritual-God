package com.esepibe.dmzgodritualmastered.mixin;

import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = com.dragonminez.common.combat.clash.StrikeClash.class, remap = false)
public abstract class StrikeClashMixin {

    @Inject(method = "power(Lnet/minecraft/world/entity/LivingEntity;)D", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void dmzRitualMastered$onStrikeClashPower(LivingEntity entity, CallbackInfoReturnable<Double> cir) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (!GodKiRetentionTracker.isAdrenalineActive(player.getUUID())) return;
        double bonus = AddonConfig.ADRENALINE_STRIKE_CLASH_BONUS.get();
        if (bonus > 1.0) {
            cir.setReturnValue(cir.getReturnValue() * bonus);
        }
    }
}
