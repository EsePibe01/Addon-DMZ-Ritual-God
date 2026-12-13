package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.stats.StatsData;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = com.dragonminez.common.stats.character.Character.class, remap = false)
public abstract class CharacterAuraMixin {

    @Shadow(remap = false)
    private StatsData statsData;

    @Inject(method = "getActiveAuraColor()Ljava/lang/String;", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void dmzRitualMastered$onGetActiveAuraColor(CallbackInfoReturnable<String> cir) {
        if (this.statsData == null) return;
        if (!AddonConfig.ADRENALINE_FORCE_NATIVE_AURA.get()) return;
        Player player = this.statsData.getPlayer();
        if (player == null) return;
        boolean adrenaline = player.hasEffect(AddonEffects.ADRENALINE_MODE.get())
                || GodKiRetentionTracker.isAdrenalineActive(player.getUUID());
        if (adrenaline) {
            cir.setReturnValue("#F52947");
        }
    }
}
