package com.esepibe.dmzgodritualmastered.event;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.server.events.players.StatsEvents;
import com.dragonminez.common.util.GodRitualHelper;
import com.dragonminez.common.util.TransformationsHelper;
import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.command.AddonCommands;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import com.esepibe.dmzgodritualmastered.data.HybridFormHelper;
import com.esepibe.dmzgodritualmastered.sound.AddonSounds;
import com.esepibe.dmzgodritualmastered.data.AdvancementHelper;
import com.esepibe.dmzgodritualmastered.network.AddonNetwork;
import com.esepibe.dmzgodritualmastered.network.AdrenalineBurstS2C;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DmzGodRitualMasteredMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AddonEvents {

    private static final DustParticleOptions CHEST_GOLD_FLAME =
            new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.23f), 0.95f);
    private static final DustParticleOptions CHEST_RED_FLAME =
            new DustParticleOptions(new Vector3f(0.92f, 0.22f, 0.30f), 0.90f);
    private static final Map<UUID, Long> NEAR_MISS_PULSE_MS = new java.util.concurrent.ConcurrentHashMap<>();

    private AddonEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        AddonCommands.register(event.getDispatcher());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player == null) return;

        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, event.player).orElse(null);
        if (data == null) return;

        GodKiRetentionTracker.bindStatsOwner(data, event.player);
        if (event.player instanceof ServerPlayer sp) {
            GodKiRetentionTracker.bindStatsOwner(data, sp);
        }

        if (!(event.player instanceof ServerPlayer serverPlayer)) return;
        UUID playerId = serverPlayer.getUUID();
        if (serverPlayer.tickCount % 5 == 0) {
            GodKiRetentionTracker.syncHud(serverPlayer);
        }

        if (serverPlayer.tickCount % 20 == 0 && serverPlayer.isAlive() && !serverPlayer.isCreative()) {
            int remExhTicks = GodKiRetentionTracker.getAdrenalineExhaustionRemainingTicks(serverPlayer);
            if (remExhTicks > 0) {
                int exhAmp = Math.max(0, AddonConfig.ADRENALINE_EXHAUSTION_AMPLIFIER.get());
                if (!serverPlayer.hasEffect(MobEffects.WEAKNESS)) {
                    serverPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, remExhTicks, exhAmp, false, false, true));
                }
                if (!serverPlayer.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                    serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, remExhTicks, exhAmp, false, false, true));
                }
                if (data.getResources() != null && data.getResources().getPowerRelease() > 50) {
                    data.getResources().setPowerRelease(50);
                    NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(serverPlayer), serverPlayer);
                }
                if (AddonConfig.SUBTLE_PARTICLES.get()
                        && serverPlayer.tickCount % 60 == 0
                        && serverPlayer.level() instanceof ServerLevel exhLevel) {
                    exhLevel.sendParticles(
                            ParticleTypes.CLOUD,
                            serverPlayer.getX(),
                            serverPlayer.getY() + 1.0,
                            serverPlayer.getZ(),
                            2,
                            0.25,
                            0.35,
                            0.25,
                            0.01
                    );
                }
            }
        }

        // 0. Modo Adrenalina (SSJ God por 1m 30s al limite de tus fuerzas)
        GodKiRetentionTracker.AdrenalineState adrenalineState = GodKiRetentionTracker.getAdrenalineState(playerId);
        if (adrenalineState != null) {
            if (!serverPlayer.isAlive()) {
                GodKiRetentionTracker.clearAdrenaline(serverPlayer);
                AddonSounds.stopHeroMusicNearby(serverPlayer);
            } else if (!adrenalineState.flickerShowingBase && !GodRitualHelper.isActiveForm(data)) {
                finishAdrenalineWithBurnout(serverPlayer, data, adrenalineState);
                return;
            } else {
                adrenalineState.remainingTicks--;
                GodKiRetentionTracker.updateAdrenalineBossBar(serverPlayer, adrenalineState);
                if (adrenalineState.remainingTicks <= 200 && adrenalineState.remainingTicks > 0) {
                    int beatInterval = adrenalineState.remainingTicks <= 80 ? 12 : 20;
                    if (adrenalineState.remainingTicks % beatInterval == 0) {
                        serverPlayer.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.36f, adrenalineState.remainingTicks <= 80 ? 1.15f : 0.95f);
                    }
                }
                if (AddonConfig.ADRENALINE_FINAL_FLICKER.get()
                        && adrenalineState.remainingTicks > 0
                        && adrenalineState.remainingTicks <= 200
                        && adrenalineState.remainingTicks % 10 == 0) {
                    GeneralServerConfig.GodRitualConfig ritualCfg = GodRitualHelper.config();
                    if (ritualCfg != null) {
                        boolean showBase = ((adrenalineState.remainingTicks / 10) % 2) == 1;
                        adrenalineState.flickerShowingBase = showBase;
                        if (showBase) {
                            applyFormVisual(serverPlayer, data, "", "");
                        } else {
                            applyFormVisual(serverPlayer, data, ritualCfg.getGroupName(), ritualCfg.getFormName());
                        }
                    }
                }
                if (adrenalineState.remainingTicks > 0 && adrenalineState.remainingTicks % 20 == 0) {
                    GodKiRetentionTracker.saveAdrenalineToNbt(serverPlayer, adrenalineState);
                }
                if (adrenalineState.remainingTicks == 200) {
                    if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
                        serverPlayer.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.adrenaline_ending_soon"), true);
                    }
                    if (AddonConfig.DIVINE_EXPIRE_SOUND.get()) {
                        serverPlayer.level().playSound(
                                null,
                                serverPlayer.getX(),
                                serverPlayer.getY(),
                                serverPlayer.getZ(),
                                SoundEvents.NOTE_BLOCK_CHIME.get(),
                                SoundSource.PLAYERS,
                                0.35f,
                                0.75f
                        );
                    }
                }
                if (AddonConfig.AMBIENT_DIVINE_EMBERS.get()
                        && AddonConfig.SUBTLE_PARTICLES.get()
                        && adrenalineState.remainingTicks > 0
                        && adrenalineState.remainingTicks % 15 == 0) {
                    spawnAdrenalineEmbers(serverPlayer);
                }
                if (AddonConfig.ADRENALINE_MOVEMENT_TRAIL.get()
                        && AddonConfig.SUBTLE_PARTICLES.get()
                        && adrenalineState.remainingTicks > 0
                        && adrenalineState.remainingTicks % 3 == 0
                        && (serverPlayer.isSprinting() || serverPlayer.getAbilities().flying || serverPlayer.getDeltaMovement().horizontalDistanceSqr() > 0.04)) {
                    spawnAdrenalineTrail(serverPlayer);
                }
                if (adrenalineState.remainingTicks <= 0) {
                    finishAdrenalineWithBurnout(serverPlayer, data, adrenalineState);
                }
                return;
            }
        }

        // 1. Post-ritual (en 0s): apagado lento del outline (85%) o fuego en el pecho + encendido del outline divino (15%)
        if (GodKiRetentionTracker.hasEyeFade(playerId)) {
            if (!serverPlayer.isAlive() || !GodKiRetentionTracker.isTargetFormActive(data)) {
                GodKiRetentionTracker.clearEyeFade(playerId);
            } else {
                GodKiRetentionTracker.EyeFadeState fade = GodKiRetentionTracker.getEyeFadeState(playerId);
                if (fade != null) {
                    fade.ticksRemaining--;
                    boolean keepDivineOutline = fade.withDivineOutline && GodKiRetentionTracker.hasAbsorbedGodKi(playerId);

                    if (keepDivineOutline && AddonConfig.SUBTLE_PARTICLES.get() && fade.ticksRemaining % 2 == 0) {
                        spawnChestFireBurst(serverPlayer);
                    }

                    if (fade.ticksRemaining <= 0) {
                        GodKiRetentionTracker.clearEyeFade(playerId);
                        applyFormVisual(
                                serverPlayer,
                                data,
                                AddonConfig.TARGET_FORM_GROUP.get(),
                                HybridFormHelper.settledFormName(keepDivineOutline)
                        );
                    } else {
                        double progress = 1.0 - ((double) fade.ticksRemaining / (double) fade.totalTicks);
                        progress = Math.max(0.0, Math.min(0.9999, progress));
                        int step = (int) Math.floor(progress * HybridFormHelper.EYE_FADE_STEPS);
                        if (step > fade.lastStep) {
                            fade.lastStep = step;
                            applyFormVisual(
                                    serverPlayer,
                                    data,
                                    AddonConfig.TARGET_FORM_GROUP.get(),
                                    HybridFormHelper.eyeFadeFormName(step, keepDivineOutline)
                            );
                        }
                    }
                }
            }
        }

        // 2. Temporizador de 5 minutos (configurable) para el poder divino absorbido + icono en pantalla
        GodKiRetentionTracker.RetainedDivineState divineState = GodKiRetentionTracker.getRetainedDivineState(playerId);
        if (divineState != null) {
            if (!serverPlayer.isAlive() || !GodKiRetentionTracker.isTargetFormActive(data)) {
                GodKiRetentionTracker.clearServer(serverPlayer);
                if (AddonConfig.SEND_CHAT_MESSAGES.get() && serverPlayer.isAlive()) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.faded"), true);
                }
            } else {
                divineState.remainingTicks--;
                if (divineState.remainingTicks > 0 && divineState.remainingTicks % 20 == 0) {
                    GodKiRetentionTracker.addDivineMasterySecond(serverPlayer, divineState);
                }
                int emberIntervalTicks = Math.max(5, (int) Math.round(AddonConfig.AMBIENT_EMBER_INTERVAL_SECONDS.get() * 20.0));
                if (AddonConfig.AMBIENT_DIVINE_EMBERS.get()
                        && AddonConfig.SUBTLE_PARTICLES.get()
                        && !GodKiRetentionTracker.hasEyeFade(playerId)
                        && divineState.remainingTicks > 0
                        && divineState.remainingTicks % emberIntervalTicks == 0) {
                    spawnAmbientDivineEmbers(serverPlayer);
                }
                if (AddonConfig.SHOW_DIVINE_STATUS_ICON.get()
                        && divineState.remainingTicks > 0
                        && !serverPlayer.hasEffect(AddonEffects.DIVINE_POWER.get())) {
                    GodKiRetentionTracker.applyDivineStatusIcon(serverPlayer, divineState.remainingTicks);
                }
                if (divineState.remainingTicks % 100 == 0) {
                    GodKiRetentionTracker.syncNbtTimer(serverPlayer, divineState);
                }
                if (divineState.remainingTicks <= 0) {
                    GodKiRetentionTracker.clearServer(serverPlayer);
                    applyFormVisual(
                            serverPlayer,
                            data,
                            AddonConfig.TARGET_FORM_GROUP.get(),
                            AddonConfig.TARGET_FORM_NAME.get()
                    );
                    if (AddonConfig.DIVINE_EXPIRE_SOUND.get()) {
                        serverPlayer.level().playSound(
                                null,
                                serverPlayer.getX(),
                                serverPlayer.getY(),
                                serverPlayer.getZ(),
                                MainSounds.INSTA_FORM_OFF.get(),
                                SoundSource.PLAYERS,
                                0.22f,
                                0.85f
                        );
                        serverPlayer.level().playSound(
                                null,
                                serverPlayer.getX(),
                                serverPlayer.getY(),
                                serverPlayer.getZ(),
                                SoundEvents.FIRE_EXTINGUISH,
                                SoundSource.PLAYERS,
                                0.18f,
                                1.25f
                        );
                    }
                    if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
                        if (AddonConfig.ENABLE_DIVINE_MASTERY.get() && AddonConfig.SHOW_MASTERY_ON_EXPIRE.get()) {
                            int masteryPct = (int) Math.round(GodKiRetentionTracker.getDivineMastery(serverPlayer));
                            int chancePct = (int) Math.round(GodKiRetentionTracker.getEffectiveAbsorbChance(serverPlayer));
                            serverPlayer.sendSystemMessage(
                                    Component.translatable("message.dmzgodritualmastered.faded_with_mastery", masteryPct, chancePct),
                                    true
                            );
                        } else {
                            serverPlayer.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.faded"), true);
                        }
                    }
                } else if (!GodKiRetentionTracker.hasEyeFade(playerId)) {
                    int configuredFadeTicks = (int) Math.round(AddonConfig.DIVINE_OUTLINE_FADE_SECONDS.get() * 20.0);
                    int maxFadeWindow = Math.max(20, (int) Math.round(divineState.totalTicks * 0.50));
                    int fadeWindowTicks = Math.min(configuredFadeTicks, maxFadeWindow);

                    if (fadeWindowTicks > 0 && divineState.remainingTicks <= fadeWindowTicks) {
                        double fadeProgress = 1.0 - ((double) divineState.remainingTicks / (double) fadeWindowTicks);
                        fadeProgress = Math.max(0.0, Math.min(0.9999, fadeProgress));
                        int step = (int) Math.floor(fadeProgress * HybridFormHelper.DIVINE_OUTLINE_FADE_STEPS);
                        if (step > divineState.lastOutlineFadeStep) {
                            divineState.lastOutlineFadeStep = step;
                            applyFormVisual(
                                    serverPlayer,
                                    data,
                                    AddonConfig.TARGET_FORM_GROUP.get(),
                                    HybridFormHelper.divineOutlineFadeFormName(step)
                            );
                        }
                    }
                }
            }
        }

        // 3. Ultimos 30 segundos: cambios repentinos y naturales entre SSJ God y SSJ hasta acabar en 0
        GeneralServerConfig.GodRitualConfig cfg = GodRitualHelper.config();
        if (cfg == null || !serverPlayer.isAlive()) {
            GodKiRetentionTracker.clearFlicker(playerId);
            return;
        }

        int ticksLeft = data.getStatus().getGodRitualTicks();
        boolean flickering = GodKiRetentionTracker.isFlickering(playerId);

        if (flickering) {
            boolean isRitualGroup = TransformationsHelper.isGodRitualGroup(
                    data.getCharacter().getRaceName(),
                    data.getCharacter().getActiveFormGroup()
            );
            boolean isFlickerForm = HybridFormHelper.isFlickerForm(data.getCharacter().getActiveForm());
            if (!data.getCharacter().hasActiveForm() || (!isRitualGroup && !isFlickerForm) || ticksLeft <= 0) {
                GodKiRetentionTracker.clearFlicker(playerId);
                if (data.getCharacter().hasActiveForm() && isFlickerForm) {
                    applyFormVisual(serverPlayer, data, cfg.getGroupName(), cfg.getFormName());
                }
                return;
            }
        } else if (!GodRitualHelper.isActiveForm(data)) {
            return;
        }

        int configuredWindow = (int) Math.round(AddonConfig.FLICKER_WINDOW_SECONDS.get() * 20.0);
        int totalRitualTicks = Math.max(20, cfg.getDurationTicks());
        int windowTicks = Math.min(configuredWindow, (int) Math.round(totalRitualTicks * 0.90));

        if (windowTicks <= 0 || ticksLeft > windowTicks || ticksLeft <= 1) {
            return;
        }

        String targetGroup = AddonConfig.TARGET_FORM_GROUP.get();
        String targetForm = AddonConfig.TARGET_FORM_NAME.get();
        FormConfig targetGroupCfg = ConfigManager.getFormGroup(GodRitualHelper.RACE, targetGroup);
        if (targetGroupCfg == null || targetGroupCfg.getForm(targetForm) == null) {
            return;
        }

        GodKiRetentionTracker.FlickerState state = GodKiRetentionTracker.getOrCreateFlickerState(
                playerId,
                data,
                cfg.getGroupName(),
                cfg.getFormName()
        );

        double progress = 1.0 - ((double) ticksLeft / (double) windowTicks);
        progress = Math.max(0.0, Math.min(1.0, progress));

        if (state.stepTicksRemaining <= 0) {
            int totalCycle = (HybridFormHelper.FLICKER_INTERMEDIATE_STEPS * 2) + 2; // 18 posiciones: 0=God, 1..8=bajada, 9=SSJ, 10..17=subida
            int ssjPeakIndex = HybridFormHelper.FLICKER_INTERMEDIATE_STEPS + 1;    // 9
            state.waveIndex = (state.waveIndex + 1) % totalCycle;
            var rng = serverPlayer.getRandom();

            if (state.waveIndex == 0) {
                // Mantiene SSJ God de forma pausada (2.2s-2.8s al inicio, 1.3s-1.7s en la segunda mitad)
                state.stepTicksRemaining = progress < 0.50
                        ? 44 + rng.nextInt(13)
                        : 26 + rng.nextInt(9);
            } else if (state.waveIndex == ssjPeakIndex) {
                // Desciende a SSJ con vaiven moderado (0.85s-1.15s al inicio, 1.2s-1.6s en la segunda mitad)
                state.stepTicksRemaining = progress < 0.50
                        ? 17 + rng.nextInt(7)
                        : 24 + rng.nextInt(9);
            } else {
                // 8 micro-pasos fluidos de 2 ticks (100ms) -> 0.80s de transicion continua por bajada/subida
                state.stepTicksRemaining = 2;
            }

            applyWaveIndex(serverPlayer, data, cfg, targetGroup, state, progress);
        }
        state.stepTicksRemaining--;
    }

    public static void triggerBurnoutNow(ServerPlayer serverPlayer, StatsData data) {
        if (serverPlayer == null || data == null) return;
        GodKiRetentionTracker.AdrenalineState current = GodKiRetentionTracker.getAdrenalineState(serverPlayer.getUUID());
        finishAdrenalineWithBurnout(serverPlayer, data, current);
    }

    private static void finishAdrenalineWithBurnout(ServerPlayer serverPlayer, StatsData data, GodKiRetentionTracker.AdrenalineState adrenalineState) {
        if (serverPlayer == null || data == null) return;
        if (adrenalineState != null) {
            adrenalineState.flickerShowingBase = false;
        }
        GodKiRetentionTracker.clearAdrenaline(serverPlayer);
        GodKiRetentionTracker.startAdrenalineCooldown(serverPlayer, AddonConfig.ADRENALINE_COOLDOWN_SECONDS.get());
        AddonSounds.stopHeroMusicNearby(serverPlayer);
        if (AddonConfig.ADRENALINE_FORCE_NATIVE_AURA.get()) {
            data.getStatus().setAuraActive(false);
        }
        serverPlayer.removeEffect(MainEffects.TRANSFORMED.get());
        applyFormVisual(serverPlayer, data, "", "");

        if (!serverPlayer.isCreative()) {
            double hpDrainPct = AddonConfig.ADRENALINE_BURNOUT_HEALTH_DRAIN_PERCENT.get();
            if (hpDrainPct > 0.0) {
                float curHp = serverPlayer.getHealth();
                float targetHp = Math.max(1.0f, curHp * (float) (1.0 - hpDrainPct));
                if (targetHp < curHp) {
                    serverPlayer.setHealth(targetHp);
                }
            }
            double eneDrainPct = AddonConfig.ADRENALINE_BURNOUT_ENERGY_DRAIN_PERCENT.get();
            if (eneDrainPct > 0.0) {
                float curEne = data.getResources().getCurrentEnergy();
                float drainEne = (float) (curEne * eneDrainPct);
                if (drainEne > 0.0f) {
                    data.getResources().removeEnergy(drainEne, false);
                }
            }
            if (data.getResources().getPowerRelease() > 50) {
                data.getResources().setPowerRelease(50);
            }
            double drainPct = AddonConfig.ADRENALINE_BURNOUT_STAMINA_DRAIN_PERCENT.get();
            if (drainPct > 0.0) {
                float curStm = data.getResources().getCurrentStamina();
                float drain = (float) (curStm * drainPct);
                if (drain > 0.0f) {
                    data.getResources().removeStamina(drain);
                }
            }
            NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(serverPlayer), serverPlayer);
        }

        GodKiRetentionTracker.syncHud(serverPlayer);
        serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.75f, 0.72f);
        serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.55f, 0.85f);
        if (AddonConfig.SUBTLE_PARTICLES.get()) {
            spawnAdrenalineEndBurst(serverPlayer);
        }
        AddonNetwork.sendToPlayer(serverPlayer, new AdrenalineBurstS2C(12, 10));
        double exhSec = AddonConfig.ADRENALINE_EXHAUSTION_SECONDS.get();
        if (exhSec > 0.0) {
            GodKiRetentionTracker.startAdrenalineExhaustion(serverPlayer, exhSec);
            int exhTicks = Math.max(20, (int) Math.round(exhSec * 20.0));
            int exhAmp = Math.max(0, AddonConfig.ADRENALINE_EXHAUSTION_AMPLIFIER.get());
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, exhTicks, exhAmp, false, false, true));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, exhTicks, exhAmp, false, false, true));
        }
        if (AddonConfig.DIVINE_EXPIRE_SOUND.get()) {
            serverPlayer.level().playSound(
                    null,
                    serverPlayer.getX(),
                    serverPlayer.getY(),
                    serverPlayer.getZ(),
                    MainSounds.INSTA_FORM_OFF.get(),
                    SoundSource.PLAYERS,
                    0.28f,
                    0.85f
            );
            serverPlayer.level().playSound(
                    null,
                    serverPlayer.getX(),
                    serverPlayer.getY(),
                    serverPlayer.getZ(),
                    SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.PLAYERS,
                    0.22f,
                    1.2f
            );
        }
        if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
            serverPlayer.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.adrenaline_ended"), true);
        }
    }

    private static void spawnChestFireBurst(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        Vec3 look = player.getLookAngle();
        Vec3 horizontalForward = new Vec3(look.x, 0.0, look.z);
        if (horizontalForward.lengthSqr() > 1.0E-4) {
            horizontalForward = horizontalForward.normalize().scale(0.22);
        } else {
            horizontalForward = Vec3.ZERO;
        }

        double cx = player.getX() + horizontalForward.x;
        double cy = player.getY() + 1.12;
        double cz = player.getZ() + horizontalForward.z;

        serverLevel.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 4, 0.14, 0.16, 0.14, 0.015);
        serverLevel.sendParticles(CHEST_GOLD_FLAME, cx, cy, cz, 5, 0.18, 0.20, 0.18, 0.01);
        serverLevel.sendParticles(CHEST_RED_FLAME, cx, cy, cz, 3, 0.16, 0.18, 0.16, 0.01);
    }

    private static void spawnAmbientDivineEmbers(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        double x = player.getX();
        double y = player.getY() + 0.80;
        double z = player.getZ();

        DmzParticleHelper.spawnDivine(serverLevel, x, y, z, 2, 0.42, 0.48, 0.42, 1.0, 0.82, 0.22);
        DmzParticleHelper.spawnDivine(serverLevel, x, y + 0.1, z, 1, 0.38, 0.42, 0.38, 0.96, 0.18, 0.28);
    }

    private static void spawnAdrenalineEndBurst(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        double x = player.getX();
        double y = player.getY() + 1.05;
        double z = player.getZ();
        DmzParticleHelper.spawnDivine(serverLevel, x, y, z, 12, 0.45, 0.55, 0.45, 0.96, 0.16, 0.28);
        DmzParticleHelper.spawnSparks(serverLevel, x, y, z, 8, 0.40, 0.45, 0.40, 1.0, 0.85, 0.23);
        serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 10, 0.35, 0.45, 0.35, 0.02);
    }

    private static void spawnAdrenalineTrail(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        double x = player.getX();
        double y = player.getY() + 0.85;
        double z = player.getZ();
        DmzParticleHelper.spawnDivine(serverLevel, x, y, z, 2, 0.24, 0.32, 0.24, 0.96, 0.16, 0.26);
        DmzParticleHelper.spawnSparks(serverLevel, x, y, z, 1, 0.20, 0.25, 0.20, 1.0, 0.84, 0.24);
    }

    private static void spawnAdrenalineEmbers(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        double x = player.getX();
        double y = player.getY() + 0.85;
        double z = player.getZ();

        DmzParticleHelper.spawnDivine(serverLevel, x, y, z, 3, 0.45, 0.55, 0.45, 0.96, 0.14, 0.25);
        DmzParticleHelper.spawnDivine(serverLevel, x, y + 0.1, z, 1, 0.38, 0.48, 0.38, 1.0, 0.82, 0.22);
        if (serverLevel.random.nextInt(3) == 0) {
            DmzParticleHelper.spawnLightning(serverLevel, x, y + 0.15, z, 1, 0.45, 0.55, 0.45, 0.08);
        }
    }

    public static boolean triggerAdrenalineMode(ServerPlayer player, StatsData data, java.util.Map<String, Double> multipliers, double durationSeconds) {
        GeneralServerConfig.GodRitualConfig cfg = GodRitualHelper.config();
        if (cfg == null || player == null || data == null || data.getStatus().isFused()) return false;

        Map<String, Double> resolvedMultipliers = (multipliers != null && !multipliers.isEmpty())
                ? multipliers
                : GodKiRetentionTracker.captureSsjGodMultipliers(data);

        int durationTicks = Math.max(20, (int) Math.round(durationSeconds * 20.0));
        GodKiRetentionTracker.startAdrenaline(player, resolvedMultipliers, durationTicks);
        if (AddonConfig.ADRENALINE_FORCE_NATIVE_AURA.get()) {
            data.getStatus().setAuraActive(true);
        }
        if (!player.hasEffect(MainEffects.TRANSFORMED.get())) {
            player.addEffect(new MobEffectInstance(MainEffects.TRANSFORMED.get(), -1, 0, false, false, true));
        }
        applyFormVisual(player, data, cfg.getGroupName(), cfg.getFormName());
        if (AddonConfig.ADRENALINE_FULL_RESTORE.get()) {
            restoreFullDmzHealthAndEnergy(player, data);
        }

        // Explosion de poder estilo Goku vs Bills al despertar el SSJ God
        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS,
                0.90f,
                0.75f
        );
        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.PLAYERS,
                0.65f,
                1.25f
        );
        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS,
                0.85f,
                0.95f
        );
        if (AddonConfig.SUBTLE_PARTICLES.get() && player.level() instanceof ServerLevel serverLevel) {
            double px = player.getX();
            double py = player.getY() + 1.0;
            double pz = player.getZ();

            // Destello central + onda expansiva
            serverLevel.sendParticles(ParticleTypes.FLASH, px, py, pz, 2, 0.0, 0.0, 0.0, 0.0);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);

            // Anillo expansivo carmesi y dorado
            int ringPoints = 32;
            for (int i = 0; i < ringPoints; i++) {
                double angle = (2.0 * Math.PI * i) / ringPoints;
                double dx = Math.cos(angle);
                double dz = Math.sin(angle);
                serverLevel.sendParticles(CHEST_RED_FLAME, px + dx * 1.4, py - 0.15, pz + dz * 1.4, 2, 0.12, 0.15, 0.12, 0.04);
                serverLevel.sendParticles(ParticleTypes.FLAME, px + dx * 1.1, py, pz + dz * 1.1, 1, dx * 0.25, 0.08, dz * 0.25, 0.12);
            }

            // Pilar vertical de ki divino carmesi + rayos nativos DMZ
            for (int h = 0; h < 6; h++) {
                double hy = player.getY() + 0.35 + (h * 0.55);
                DmzParticleHelper.spawnDivine(serverLevel, px, hy, pz, 8, 0.55, 0.25, 0.55, 0.96, 0.14, 0.26);
                DmzParticleHelper.spawnSparks(serverLevel, px, hy, pz, 5, 0.48, 0.22, 0.48, 1.0, 0.84, 0.22);
            }
            DmzParticleHelper.spawnLightning(serverLevel, px, py + 0.4, pz, 10, 0.75, 1.10, 0.75, 0.16);
        }
        // Onda expansiva con empuje radial (sin romper bloques ni empujar mascotas/aliados)
        double kbRadius = AddonConfig.ADRENALINE_KNOCKBACK_RADIUS.get();
        double kbStrength = AddonConfig.ADRENALINE_KNOCKBACK_STRENGTH.get();
        if (kbRadius > 0.0 && kbStrength > 0.0) {
            AABB box = player.getBoundingBox().inflate(kbRadius);
            int pushedCount = 0;
            for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                if (entity.isAlliedTo(player)) continue;
                if (entity instanceof TamableAnimal tamable && tamable.isOwnedBy(player)) continue;
                double dx = entity.getX() - player.getX();
                double dz = entity.getZ() - player.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 0.001 && dist <= kbRadius) {
                    double scale = (1.0 - (dist / kbRadius) * 0.45) * kbStrength;
                    entity.push((dx / dist) * scale, 0.35 * Math.min(1.5, kbStrength), (dz / dist) * scale);
                    entity.hurtMarked = true;
                    if (++pushedCount >= 24) break;
                }
            }
        }

        // Breve Resistencia II al explotar para aguantar el impacto inicial
        double resSeconds = AddonConfig.ADRENALINE_RESISTANCE_SECONDS.get();
        if (resSeconds > 0.0) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.DAMAGE_RESISTANCE,
                    Math.max(10, (int) Math.round(resSeconds * 20.0)),
                    1,
                    false,
                    false,
                    true
            ));
        }

        AddonNetwork.sendToPlayer(player, new AdrenalineBurstS2C(18, 16));
        if (player.level() instanceof ServerLevel burstLevel) {
            double shareRadius = Math.max(8.0, AddonConfig.HERO_MUSIC_SHARE_RADIUS.get());
            double shareRadiusSq = shareRadius * shareRadius;
            for (ServerPlayer nearby : burstLevel.players()) {
                if (nearby != player && nearby.distanceToSqr(player) <= shareRadiusSq) {
                    AddonNetwork.sendToPlayer(nearby, new AdrenalineBurstS2C(10, 8));
                }
            }
        }
        if (AddonConfig.PLAY_HERO_MUSIC_ON_ADRENALINE.get()) {
            AddonSounds.playHeroMusic(player);
        }
        if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
            player.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.adrenaline_activated"), true);
        }
        return true;
    }

    private static void applyWaveIndex(
            ServerPlayer player,
            StatsData data,
            GeneralServerConfig.GodRitualConfig cfg,
            String targetGroup,
            GodKiRetentionTracker.FlickerState state,
            double progress
    ) {
        int stage = HybridFormHelper.progressToStage(progress);
        int ssjPeakIndex = HybridFormHelper.FLICKER_INTERMEDIATE_STEPS + 1; // 9
        int totalCycle = ssjPeakIndex * 2;                                   // 18

        String nextGroup;
        String nextForm;
        boolean reachedSsjPeak = false;

        if (state.waveIndex == 0) {
            nextGroup = cfg.getGroupName();
            nextForm = cfg.getFormName();
        } else if (state.waveIndex == ssjPeakIndex) {
            nextGroup = targetGroup;
            nextForm = HybridFormHelper.flickerSsjFormName(stage);
            reachedSsjPeak = true;
        } else {
            int step = state.waveIndex < ssjPeakIndex
                    ? state.waveIndex
                    : (totalCycle - state.waveIndex);
            nextGroup = targetGroup;
            nextForm = HybridFormHelper.flickerStepFormName(step, stage);
        }

        switchFlickerForm(player, data, state, nextGroup, nextForm, reachedSsjPeak, progress);
    }

    private static void switchFlickerForm(
            ServerPlayer player,
            StatsData data,
            GodKiRetentionTracker.FlickerState state,
            String nextGroup,
            String nextForm,
            boolean flashedToSsj,
            double progress
    ) {
        if (nextGroup.equalsIgnoreCase(state.currentGroup) && nextForm.equalsIgnoreCase(state.currentForm)) {
            return;
        }
        state.currentGroup = nextGroup;
        state.currentForm = nextForm;

        applyFormVisual(player, data, nextGroup, nextForm);

        if (AddonConfig.DETRANSFORM_RISING_SOUND.get() && flashedToSsj) {
            double minVol = AddonConfig.MIN_DETRANSFORM_VOLUME.get();
            double maxVol = Math.max(minVol, AddonConfig.MAX_DETRANSFORM_VOLUME.get());
            double curve = Math.pow(progress, 1.35) * 0.78;
            float volume = (float) (minVol + (maxVol - minVol) * curve);
            float pitch = (float) (1.15 - 0.16 * progress);

            player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    MainSounds.INSTA_FORM_OFF.get(),
                    SoundSource.PLAYERS,
                    volume,
                    pitch
            );
        }
    }

    private static void applyFormVisual(ServerPlayer player, StatsData data, String group, String form) {
        float[] resourceSnapshot = data.snapshotMultiplierResources();
        data.getCharacter().clearPreviousFormRecord();
        boolean clearingToBase = (group == null || group.isEmpty() || form == null || form.isEmpty());
        if (clearingToBase) {
            data.getCharacter().clearActiveForm();
        } else {
            data.getCharacter().setActiveForm(group, form);
        }
        data.restoreMultiplierGains(player, resourceSnapshot);
        if (clearingToBase && player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }

        if (clearingToBase || (!HybridFormHelper.isFlickerForm(form) && !HybridFormHelper.isDivineOutlineFadeForm(form))) {
            player.refreshDimensions();
        }
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            StatsData loginData = StatsProvider.get(StatsCapability.INSTANCE, serverPlayer).orElse(null);
            if (loginData != null) {
                GodKiRetentionTracker.bindStatsOwner(loginData, serverPlayer);
            }
            GodKiRetentionTracker.syncDivineMasteryOnLogin(serverPlayer);
            GodKiRetentionTracker.AdrenalineState restoredAdrenaline = GodKiRetentionTracker.loadAdrenalineFromNbt(serverPlayer);
            if (restoredAdrenaline != null) {
                StatsData data = StatsProvider.get(StatsCapability.INSTANCE, serverPlayer).orElse(null);
                GeneralServerConfig.GodRitualConfig cfg = GodRitualHelper.config();
                if (data != null && cfg != null && serverPlayer.isAlive()) {
                    if (AddonConfig.ADRENALINE_FORCE_NATIVE_AURA.get()) {
                        data.getStatus().setAuraActive(true);
                    }
                    if (!serverPlayer.hasEffect(MainEffects.TRANSFORMED.get())) {
                        serverPlayer.addEffect(new MobEffectInstance(MainEffects.TRANSFORMED.get(), -1, 0, false, false, true));
                    }
                    applyFormVisual(serverPlayer, data, cfg.getGroupName(), cfg.getFormName());
                } else {
                    GodKiRetentionTracker.clearAdrenaline(serverPlayer);
                }
                GodKiRetentionTracker.syncHud(serverPlayer);
                return;
            }
            GodKiRetentionTracker.RetainedDivineState restored = GodKiRetentionTracker.loadFromNbt(serverPlayer);
            if (restored != null) {
                StatsData data = StatsProvider.get(StatsCapability.INSTANCE, serverPlayer).orElse(null);
                if (data != null && GodKiRetentionTracker.isTargetFormActive(data)) {
                    int configuredFadeTicks = (int) Math.round(AddonConfig.DIVINE_OUTLINE_FADE_SECONDS.get() * 20.0);
                    int maxFadeWindow = Math.max(20, (int) Math.round(restored.totalTicks * 0.50));
                    int fadeWindowTicks = Math.min(configuredFadeTicks, maxFadeWindow);
                    String initialForm = HybridFormHelper.MASTERED_DIVINE_OUTLINE;
                    if (fadeWindowTicks > 0 && restored.remainingTicks <= fadeWindowTicks) {
                        double fadeProgress = 1.0 - ((double) restored.remainingTicks / (double) fadeWindowTicks);
                        fadeProgress = Math.max(0.0, Math.min(0.9999, fadeProgress));
                        int step = (int) Math.floor(fadeProgress * HybridFormHelper.DIVINE_OUTLINE_FADE_STEPS);
                        restored.lastOutlineFadeStep = step;
                        initialForm = HybridFormHelper.divineOutlineFadeFormName(step);
                    }
                    applyFormVisual(
                            serverPlayer,
                            data,
                            AddonConfig.TARGET_FORM_GROUP.get(),
                            initialForm
                    );
                } else {
                    GodKiRetentionTracker.clearServer(serverPlayer);
                }
            }
            if (!serverPlayer.isCreative() && serverPlayer.isAlive()) {
                int remExhTicks = GodKiRetentionTracker.getAdrenalineExhaustionRemainingTicks(serverPlayer);
                if (remExhTicks > 0) {
                    int exhAmp = Math.max(0, AddonConfig.ADRENALINE_EXHAUSTION_AMPLIFIER.get());
                    serverPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, remExhTicks, exhAmp, false, false, true));
                    serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, remExhTicks, exhAmp, false, false, true));
                }
            }
            GodKiRetentionTracker.syncHud(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            NEAR_MISS_PULSE_MS.remove(serverPlayer.getUUID());
            AddonSounds.stopHeroMusicNearby(serverPlayer);
            GodKiRetentionTracker.unloadPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            StatsData dimData = StatsProvider.get(StatsCapability.INSTANCE, serverPlayer).orElse(null);
            if (dimData != null) {
                GodKiRetentionTracker.bindStatsOwner(dimData, serverPlayer);
            }
            GodKiRetentionTracker.reapplyOnClone(serverPlayer);
            GodKiRetentionTracker.syncHud(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldPlayer && event.getEntity() instanceof ServerPlayer newPlayer) {
            StatsData newData = StatsProvider.get(StatsCapability.INSTANCE, newPlayer).orElse(null);
            if (newData != null) {
                GodKiRetentionTracker.bindStatsOwner(newData, newPlayer);
            }
            GodKiRetentionTracker.copyAdrenalineCooldown(oldPlayer, newPlayer);
            if (!event.isWasDeath() || AddonConfig.KEEP_MASTERY_ON_DEATH.get()) {
                double mastery = GodKiRetentionTracker.getDivineMastery(oldPlayer);
                if (mastery > 0.0) {
                    GodKiRetentionTracker.setDivineMastery(newPlayer, mastery);
                }
            }
            if (event.isWasDeath()) {
                GodKiRetentionTracker.clearPlayerStates(newPlayer);
                GodKiRetentionTracker.clearAdrenalineExhaustion(newPlayer);
                GodKiRetentionTracker.syncHud(newPlayer);
            } else {
                GodKiRetentionTracker.copyAdrenalineExhaustion(oldPlayer, newPlayer);
                GodKiRetentionTracker.reapplyOnClone(newPlayer);
                GodKiRetentionTracker.syncHud(newPlayer);
            }
        }
    }

    private static void restoreFullDmzHealthAndEnergy(ServerPlayer player, StatsData data) {
        if (player == null || data == null) return;
        StatsEvents.applyHealthBonus(player);
        float maxHp = Math.max(player.getMaxHealth(), data.getMaxHealth());
        player.setHealth(maxHp);

        Resources resources = data.getResources();
        if (resources != null) {
            resources.setCurrentEnergy(data.getMaxEnergy());
            resources.setCurrentStamina(data.getMaxStamina());
            resources.setCurrentPoise(data.getMaxPoise());
            int maxRelease = data.getMaxPowerRelease();
            if (resources.getPowerRelease() < maxRelease) {
                resources.setPowerRelease(maxRelease);
            }
        }
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            StatsData tData = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
            if (tData != null) {
                GodKiRetentionTracker.bindStatsOwner(tData, target);
            }
            GodKiRetentionTracker.syncStateToViewer(target, viewer);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.0f) return;

        // 1. Maestria al recibir daño con Poder Divino Absorbido activo + Trigger de Modo Adrenalina (100% maestria)
        if (event.getEntity() instanceof ServerPlayer victim && GodKiRetentionTracker.hasAbsorbedGodKi(victim.getUUID())) {
            StatsData data = StatsProvider.get(StatsCapability.INSTANCE, victim).orElse(null);
            if (data != null && GodKiRetentionTracker.isTargetFormActive(data)) {
                if (AddonConfig.ENABLE_DIVINE_MASTERY.get()) {
                    double gainDamaged = AddonConfig.MASTERY_GAIN_ON_DAMAGED_PERCENT.get();
                    if (gainDamaged > 0.0) {
                        GodKiRetentionTracker.addDivineMasteryAmount(victim, gainDamaged);
                    }
                }

                GodKiRetentionTracker.RetainedDivineState divineState = GodKiRetentionTracker.getRetainedDivineState(victim.getUUID());
                boolean combatOk = !AddonConfig.ADRENALINE_REQUIRE_COMBAT_DAMAGE.get()
                        || (event.getSource() != null
                        && event.getSource().getEntity() instanceof LivingEntity attacker
                        && attacker != victim
                        && !isTrainingDummy(attacker));

                if (combatOk
                        && !data.getStatus().isFused()
                        && AddonConfig.ENABLE_ADRENALINE_MODE.get()
                        && divineState != null
                        && !divineState.adrenalineUsed
                        && !GodKiRetentionTracker.isAdrenalineOnCooldown(victim)
                        && GodKiRetentionTracker.getDivineMastery(victim) >= 100.0) {
                    float projectedHp = victim.getHealth() - event.getAmount();
                    double hpPercent = (projectedHp / Math.max(1.0f, victim.getMaxHealth())) * 100.0;
                    boolean lethalSaveEligible = projectedHp <= 0.0f && AddonConfig.ADRENALINE_SAVE_FROM_DEATH.get();
                    boolean lowHpEligible = projectedHp > 0.0f && hpPercent <= AddonConfig.ADRENALINE_HEALTH_THRESHOLD_PERCENT.get();
                    if (lethalSaveEligible || lowHpEligible) {
                        double chance = AddonConfig.ADRENALINE_CHANCE_PERCENT.get();
                        double roll = victim.getRandom().nextDouble() * 100.0;
                        if (roll < chance) {
                            if (AddonConfig.ADRENALINE_FULL_RESTORE.get()) {
                                event.setCanceled(true);
                            } else if (lethalSaveEligible) {
                                float savedHp = Math.min(victim.getMaxHealth(), (float) AddonConfig.ADRENALINE_SAVED_HEALTH.get().doubleValue());
                                if (victim.getHealth() <= savedHp) {
                                    event.setCanceled(true);
                                    victim.setHealth(savedHp);
                                } else {
                                    event.setAmount(victim.getHealth() - savedHp);
                                }
                            }
                            if (lethalSaveEligible) {
                                victim.clearFire();
                                victim.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, false, false, false));
                                if (AddonConfig.ADRENALINE_SECOND_WIND.get()) {
                                    victim.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 60, 0, false, false, true));
                                    victim.removeEffect(MobEffects.POISON);
                                    victim.removeEffect(MobEffects.WITHER);
                                }
                                GodKiRetentionTracker.recordLethalSave(victim);
                                DivineClashHelper.triggerImpactFrame(victim, 0.85f, 0.08f, 3, true);
                                AdvancementHelper.grant(victim, AdvancementHelper.SURVIVED_LETHAL_ADRENALINE);
                            }
                            divineState.adrenalineUsed = true;
                            GodKiRetentionTracker.syncNbtTimer(victim, divineState);
                            triggerAdrenalineMode(victim, data, divineState.multipliers, AddonConfig.ADRENALINE_DURATION_SECONDS.get());
                        } else if (lowHpEligible && AddonConfig.SUBTLE_PARTICLES.get()) {
                            spawnAdrenalineNearMissPulse(victim);
                        }
                    }
                }
            }
        }

        // 1.3. Registrar golpes de jefes/mobs al jugador para choques de contraataque (Better Combat)
        if (event.getEntity() instanceof ServerPlayer hurtPlayer
                && event.getSource() != null
                && event.getSource().getEntity() instanceof LivingEntity mobAttacker
                && mobAttacker != hurtPlayer) {
            DivineClashHelper.recordEntityHitPlayer(mobAttacker, hurtPlayer);
        }

        // 1.4. Choque de Poderes (Divine Clash) en PvP, Co-op o criticos pesados contra jefes
        if (event.getSource() != null
                && event.getSource().getEntity() instanceof ServerPlayer clashAttacker
                && clashAttacker != event.getEntity()) {
            boolean isCritHit = clashAttacker.fallDistance > 0.0f
                    && !clashAttacker.onGround()
                    && !clashAttacker.onClimbable()
                    && !clashAttacker.isInWater()
                    && !clashAttacker.isPassenger()
                    && !clashAttacker.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
            DivineClashHelper.tryTriggerClash(clashAttacker, event.getEntity(), isCritHit);
        }

        // 1.5. Chispas carmesi/doradas al conectar golpes criticos en SSJ Dios / Adrenalina / SSJ Mastered con Poder Divino
        StatsData critGodData = (event.getSource() != null && event.getSource().getEntity() instanceof ServerPlayer spCrit)
                ? StatsProvider.get(StatsCapability.INSTANCE, spCrit).orElse(null)
                : null;
        boolean godFormCrit = false;
        if (critGodData != null && critGodData.getCharacter().hasActiveForm()) {
            if (GodRitualHelper.isActiveForm(critGodData)) {
                godFormCrit = true;
            } else {
                String g = critGodData.getCharacter().getActiveFormGroup();
                String f = critGodData.getCharacter().getActiveForm();
                String tg = AddonConfig.TARGET_FORM_GROUP.get();
                String tf = AddonConfig.TARGET_FORM_NAME.get();
                boolean mastered = g != null && f != null && g.equalsIgnoreCase(tg)
                        && (f.equalsIgnoreCase(tf) || f.equalsIgnoreCase(HybridFormHelper.MASTERED_DIVINE_OUTLINE)
                        || f.startsWith(HybridFormHelper.EYE_FADE_PLAIN_PREFIX)
                        || f.startsWith(HybridFormHelper.EYE_FADE_DIVINE_PREFIX)
                        || f.startsWith(HybridFormHelper.DIVINE_OUTLINE_FADE_PREFIX));
                godFormCrit = mastered && GodKiRetentionTracker.hasAbsorbedGodKi(critGodData.getPlayer().getUUID());
            }
        }
        if (AddonConfig.SUBTLE_PARTICLES.get()
                && event.getSource() != null
                && event.getSource().getEntity() instanceof ServerPlayer adrAttacker
                && adrAttacker != event.getEntity()
                && (GodKiRetentionTracker.isAdrenalineActive(adrAttacker.getUUID()) || godFormCrit)
                && adrAttacker.fallDistance > 0.0f
                && !adrAttacker.onGround()
                && !adrAttacker.onClimbable()
                && !adrAttacker.isInWater()
                && event.getEntity().level() instanceof ServerLevel hitLevel) {
            LivingEntity target = event.getEntity();
            double ty = target.getY() + target.getBbHeight() * 0.55;
            DmzParticleHelper.spawnSparks(hitLevel, target.getX(), ty, target.getZ(), 8, 0.28, 0.28, 0.28, 0.96, 0.16, 0.28);
            DmzParticleHelper.spawnSparks(hitLevel, target.getX(), ty, target.getZ(), 5, 0.22, 0.22, 0.22, 1.0, 0.85, 0.24);
            DmzParticleHelper.spawnLightning(hitLevel, target.getX(), ty, target.getZ(), 2, 0.25, 0.25, 0.25, 0.12);
        }

        // 2. Maestria al golpear a un objetivo con Poder Divino Absorbido activo
        if (AddonConfig.ENABLE_DIVINE_MASTERY.get()
                && event.getSource() != null && event.getSource().getEntity() instanceof ServerPlayer attacker
                && attacker != event.getEntity()
                && GodKiRetentionTracker.hasAbsorbedGodKi(attacker.getUUID())) {
            double gainHit = AddonConfig.MASTERY_GAIN_ON_HIT_PERCENT.get();
            if (gainHit > 0.0) {
                StatsData data = StatsProvider.get(StatsCapability.INSTANCE, attacker).orElse(null);
                if (data != null && GodKiRetentionTracker.isTargetFormActive(data)) {
                    GodKiRetentionTracker.addDivineMasteryAmount(attacker, gainHit);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            boolean hadAdrOnDeath = GodKiRetentionTracker.isAdrenalineActive(serverPlayer.getUUID());
            GodKiRetentionTracker.clearServer(serverPlayer);
            GodKiRetentionTracker.clearAdrenalineExhaustion(serverPlayer);
            if (hadAdrOnDeath) {
                GodKiRetentionTracker.startAdrenalineCooldown(serverPlayer, AddonConfig.ADRENALINE_COOLDOWN_SECONDS.get());
            }
            GodKiRetentionTracker.syncHud(serverPlayer);
            AddonSounds.stopHeroMusicNearby(serverPlayer);
        }

        ServerPlayer killer = null;
        if (event.getSource() != null) {
            if (event.getSource().getEntity() instanceof ServerPlayer sp) {
                killer = sp;
            } else if (event.getSource().getDirectEntity() instanceof ServerPlayer sp) {
                killer = sp;
            }
        }
        if (killer == null && event.getEntity().getKillCredit() instanceof ServerPlayer sp) {
            killer = sp;
        }
        if (killer == null && event.getEntity().getLastHurtByMob() instanceof ServerPlayer sp) {
            killer = sp;
        }

        if (killer != null
                && killer != event.getEntity()
                && GodKiRetentionTracker.isAdrenalineActive(killer.getUUID())) {
            GodKiRetentionTracker.recordAdrenalineKill(killer);
            int addedTicks = GodKiRetentionTracker.extendAdrenalineDuration(
                    killer,
                    AddonConfig.ADRENALINE_KILL_EXTENSION_SECONDS.get(),
                    AddonConfig.ADRENALINE_MAX_EXTENSION_SECONDS.get()
            );
            if (addedTicks > 0 && AddonConfig.SEND_CHAT_MESSAGES.get()) {
                int addedSec = Math.max(1, addedTicks / 20);
                killer.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.adrenaline_extended", addedSec), true);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            DivineClashHelper.tickShockwaves();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GodKiRetentionTracker.clearAll();
        DivineClashHelper.clearAll();
        AddonSounds.clearAll();
        HybridFormHelper.clearCache();
        NEAR_MISS_PULSE_MS.clear();
    }

    private static void spawnAdrenalineNearMissPulse(ServerPlayer player) {
        if (player == null || !(player.level() instanceof ServerLevel serverLevel)) return;
        long now = System.currentTimeMillis();
        Long last = NEAR_MISS_PULSE_MS.get(player.getUUID());
        if (last != null && (now - last) < 3000L) return;
        NEAR_MISS_PULSE_MS.put(player.getUUID(), now);
        DmzParticleHelper.spawnDivine(serverLevel, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.45, 0.55, 0.45, 0.96, 0.14, 0.26);
    }

    private static boolean isTrainingDummy(LivingEntity entity) {
        if (entity == null) return false;
        String cls = entity.getClass().getName();
        return cls.contains("TargetDummy") || cls.contains("PunchMachineEntity");
    }
}
