package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Cooldowns;
import com.dragonminez.common.stats.character.Status;
import com.esepibe.dmzgodritualmastered.event.DmzParticleHelper;
import org.spongepowered.asm.mixin.injection.Coerce;
import com.dragonminez.common.util.GodRitualHelper;
import com.dragonminez.server.events.players.GodRitualService;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import com.esepibe.dmzgodritualmastered.data.HybridFormHelper;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Mixin(value = GodRitualService.class, remap = false)
public abstract class GodRitualServiceMixin {

    private static final DustParticleOptions GOLD_KI_SPARK =
            new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.23f), 0.95f);
    private static final DustParticleOptions CRIMSON_KI_SPARK =
            new DustParticleOptions(new Vector3f(0.92f, 0.22f, 0.30f), 0.90f);

    @Inject(method = "evaluate", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onEvaluate(MinecraftServer server, ServerPlayer recipient, CallbackInfo ci) {
        if (recipient == null) return;
        int exhTicks = GodKiRetentionTracker.getAdrenalineExhaustionRemainingTicks(recipient);
        if (exhTicks > 0) {
            int remSec = (exhTicks + 19) / 20;
            recipient.displayClientMessage(
                    Component.translatable("message.dmzgodritualmastered.ritual_blocked_exhausted", (remSec / 60) + ":" + String.format(Locale.ROOT, "%02d", remSec % 60)),
                    true
            );
            ci.cancel();
        }
    }

    @Inject(method = "complete", at = @At("HEAD"), remap = false)
    private static void dmzRitualMastered$onComplete(
            MinecraftServer server,
            @Coerce Object ritual,
            ServerPlayer recipient,
            StatsData data,
            GeneralServerConfig.GodRitualConfig cfg,
            CallbackInfo ci
    ) {
        if (server == null || recipient == null || !AddonConfig.ENABLE_DIVINE_MASTERY.get()) return;
        UUID recipientId = recipient.getUUID();
        double bonus = Math.max(1.0, AddonConfig.MASTERY_GAIN_ON_DAMAGED_PERCENT.get() * 0.5);
        String bonusText = String.format(Locale.ROOT, "%.1f", bonus);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player == null || player == recipient || player.level() != recipient.level()) continue;
            StatsData donorData = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
            if (donorData == null) continue;
            Status st = donorData.getStatus();
            if (st.getGodRitualRole() == Status.GOD_RITUAL_DONOR && recipientId.equals(st.getGodRitualAnchor())) {
                GodKiRetentionTracker.addDivineMasteryAmount(player, bonus);
                if (AddonConfig.SUBTLE_PARTICLES.get() && player.level() instanceof ServerLevel sl) {
                    DmzParticleHelper.spawnDivine(sl, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.5, 0.4, 1.0, 0.85, 0.25);
                }
                if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
                    player.displayClientMessage(
                            Component.translatable("message.dmzgodritualmastered.ritual_donor_bonus", bonusText),
                            true
                    );
                }
            }
        }
    }

    @Inject(method = "endForm", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onEndForm(
            ServerPlayer player,
            StatsData data,
            GeneralServerConfig.GodRitualConfig cfg,
            @Nullable String messageKey,
            CallbackInfo ci
    ) {
        if (messageKey == null || player == null || data == null || cfg == null) return;
        if (!GodRitualHelper.isSaiyan(data)) return;

        UUID playerId = player.getUUID();
        if (GodKiRetentionTracker.isAdrenalineActive(playerId)) {
            ci.cancel();
            return;
        }
        boolean wasFlickering = GodKiRetentionTracker.isFlickering(playerId);
        if (!GodRitualHelper.isActiveForm(data) && !wasFlickering) {
            return;
        }

        String targetGroup = AddonConfig.TARGET_FORM_GROUP.get();
        String baseTargetForm = AddonConfig.TARGET_FORM_NAME.get();
        FormConfig groupConfig = ConfigManager.getFormGroup(GodRitualHelper.RACE, targetGroup);
        if (groupConfig == null || groupConfig.getForm(baseTargetForm) == null) {
            GodKiRetentionTracker.clearFlicker(playerId);
            return;
        }

        GodKiRetentionTracker.FlickerState state = GodKiRetentionTracker.getFlickerState(playerId);
        Map<String, Double> ritualMultipliers;
        if (state != null && !state.cachedRitualMultipliers.isEmpty()) {
            ritualMultipliers = state.cachedRitualMultipliers;
        } else {
            ritualMultipliers = GodKiRetentionTracker.captureSsjGodMultipliers(data);
            if (ritualMultipliers.isEmpty()) {
                ritualMultipliers = GodKiRetentionTracker.captureRitualMultipliers(data);
            }
        }

        GodKiRetentionTracker.clearFlicker(playerId);
        ci.cancel();

        double chance = GodKiRetentionTracker.getEffectiveAbsorbChance(player);
        boolean absorbedDivinePower = !ritualMultipliers.isEmpty()
                && chance > 0.0
                && (player.getRandom().nextDouble() * 100.0 < chance);

        int transitionTicks = (int) Math.round(AddonConfig.EYE_FADE_DURATION_SECONDS.get() * 20.0);
        String initialMasteredForm = transitionTicks > 0
                ? HybridFormHelper.eyeFadeFormName(0, absorbedDivinePower)
                : HybridFormHelper.settledFormName(absorbedDivinePower);

        var character = data.getCharacter();
        if (!character.getFormsUsedBefore().getFormGroup(targetGroup).contains(baseTargetForm)) {
            character.getFormsUsedBefore().putForm(targetGroup, baseTargetForm);
        }

        float[] resourceSnapshot = data.snapshotMultiplierResources();
        character.clearPreviousFormRecord();
        character.setActiveForm(targetGroup, initialMasteredForm);
        data.restoreMultiplierGains(player, resourceSnapshot);

        data.getStatus().setGodRitualTicks(0);
        data.getStatus().setGodRitualGlowStart(0L);

        int cooldownTicks = cfg.getCooldownTicks();
        if (cooldownTicks > 0) {
            Cooldowns cooldowns = data.getCooldowns();
            if (cooldowns.getCooldown(Cooldowns.GOD_RITUAL) < cooldownTicks) {
                cooldowns.setCooldown(Cooldowns.GOD_RITUAL, cooldownTicks);
            }
        }

        if (!player.hasEffect(MainEffects.TRANSFORMED.get())) {
            player.addEffect(new MobEffectInstance(MainEffects.TRANSFORMED.get(), -1, 0, false, false, true));
        }

        GodKiRetentionTracker.bindStatsOwner(data, player);

        if (absorbedDivinePower) {
            int divineDurationTicks = Math.max(20, (int) Math.round(AddonConfig.DIVINE_POWER_DURATION_MINUTES.get() * 1200.0));
            GodKiRetentionTracker.activateServer(player, ritualMultipliers, divineDurationTicks);
            if (transitionTicks > 0) {
                GodKiRetentionTracker.startEyeFade(playerId, transitionTicks, true);
            } else {
                GodKiRetentionTracker.clearEyeFade(playerId);
            }
            if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
                player.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.absorbed"), true);
            }
        } else {
            GodKiRetentionTracker.clearServer(player);
            if (transitionTicks > 0) {
                GodKiRetentionTracker.startEyeFade(playerId, transitionTicks, false);
            } else {
                GodKiRetentionTracker.clearEyeFade(playerId);
            }
            if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
                player.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.reverted_mastered"), true);
            }
        }

        if (AddonConfig.DETRANSFORM_RISING_SOUND.get()) {
            float finalVolume = AddonConfig.MAX_DETRANSFORM_VOLUME.get().floatValue();
            player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    MainSounds.INSTA_FORM_OFF.get(),
                    SoundSource.PLAYERS,
                    finalVolume,
                    absorbedDivinePower ? 1.02f : 0.94f
            );
            player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    absorbedDivinePower ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.PLAYERS,
                    absorbedDivinePower ? 0.32f : 0.16f,
                    absorbedDivinePower ? 1.25f : 1.35f
            );
        }

        if (AddonConfig.SUBTLE_PARTICLES.get() && player.level() instanceof ServerLevel serverLevel) {
            Vec3 look = player.getLookAngle();
            Vec3 forward = new Vec3(look.x, 0.0, look.z);
            forward = forward.lengthSqr() > 1.0E-4 ? forward.normalize().scale(0.22) : Vec3.ZERO;

            double cx = player.getX() + forward.x;
            double cy = player.getY() + 1.12;
            double cz = player.getZ() + forward.z;

            if (absorbedDivinePower) {
                serverLevel.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 16, 0.18, 0.22, 0.18, 0.025);
                serverLevel.sendParticles(GOLD_KI_SPARK, cx, cy, cz, 14, 0.24, 0.28, 0.24, 0.02);
                serverLevel.sendParticles(CRIMSON_KI_SPARK, cx, cy, cz, 10, 0.22, 0.26, 0.22, 0.02);
                serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 6, 0.20, 0.25, 0.20, 0.02);
            } else {
                serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.32, 0.44, 0.32, 0.025);
                serverLevel.sendParticles(CRIMSON_KI_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.28, 0.38, 0.28, 0.015);
            }
        }

        player.refreshDimensions();
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
    }
}
