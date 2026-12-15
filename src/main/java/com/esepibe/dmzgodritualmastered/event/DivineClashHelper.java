package com.esepibe.dmzgodritualmastered.event;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.util.GodRitualHelper;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import com.esepibe.dmzgodritualmastered.data.HybridFormHelper;
import com.esepibe.dmzgodritualmastered.network.AddonNetwork;
import com.esepibe.dmzgodritualmastered.network.AdrenalineBurstS2C;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class DivineClashHelper {
    private static final long CLASH_WINDOW_MS = 800L;
    private static final long NORMAL_HIT_GUARD_MS = 220L;
    private static final long CRIT_MIN_COOLDOWN_MS = 2000L;

    private static final int COLOR_CRIMSON = 0xF52947;
    private static final int COLOR_GOLD = 0xFFDB3D;

    private static final DustParticleOptions CLASH_CRIMSON =
            new DustParticleOptions(new Vector3f(0.96f, 0.16f, 0.28f), 1.55f);
    private static final DustParticleOptions CLASH_GOLD =
            new DustParticleOptions(new Vector3f(1.0f, 0.86f, 0.24f), 1.45f);

    private static boolean dmzBridgeInit = false;
    private static Constructor<?> dmzImpactBurstCtor;
    private static Constructor<?> dmzShockwaveCtor;
    private static Method dmzSendToTracking;
    private static Constructor<?> dmzImpactFrameCtor;
    private static Method dmzKnockbackApply;
    private static Method dmzRegisterCollisionImpact;
    private static Object dmzCollisionWall;
    private static Object dmzCollisionGround;
    private static SoundEvent dmzCritSound;
    private static SoundEvent dmzExplosionSound;

    private static final class RecentHit {
        final UUID attackerId;
        final UUID targetId;
        final long timeMs;

        RecentHit(UUID attackerId, UUID targetId, long timeMs) {
            this.attackerId = attackerId;
            this.targetId = targetId;
            this.timeMs = timeMs;
        }
    }

    private static final class ActiveShockwave {
        final ServerLevel level;
        final double mx;
        final double my;
        final double mz;
        final double groundY;
        final boolean cataclysmic;
        int tick = 0;

        ActiveShockwave(ServerLevel level, double mx, double my, double mz, double groundY, boolean cataclysmic) {
            this.level = level;
            this.mx = mx;
            this.my = my;
            this.mz = mz;
            this.groundY = groundY;
            this.cataclysmic = cataclysmic;
        }
    }

    private static final Map<UUID, RecentHit> LAST_HIT_BY_ATTACKER = new ConcurrentHashMap<>();
    private static final Map<UUID, RecentHit> LAST_HIT_ON_TARGET = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_NORMAL_CLASH_MS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CLASH_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> TARGET_COOP_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static volatile long lastPruneMs = 0L;
    private static final List<ActiveShockwave> ACTIVE_SHOCKWAVES = new CopyOnWriteArrayList<>();

    private DivineClashHelper() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void initDmzBridge() {
        if (dmzBridgeInit) return;
        dmzBridgeInit = true;
        try {
            Class<?> netClass = Class.forName("com.dragonminez.common.network.NetworkHandler");
            dmzSendToTracking = netClass.getMethod("sendToTrackingEntityAndSelf", Object.class, Entity.class);
        } catch (Throwable ignored) {}
        try {
            Class<?> impactClass = Class.forName("com.dragonminez.common.network.S2C.ImpactBurstVfxS2C");
            dmzImpactBurstCtor = impactClass.getConstructor(Vec3.class, Vec3.class, float.class, int.class, int.class, boolean.class, int.class);
        } catch (Throwable ignored) {}
        try {
            Class<?> shockClass = Class.forName("com.dragonminez.common.network.S2C.ShockwaveVfxS2C");
            dmzShockwaveCtor = shockClass.getConstructor(double.class, double.class, double.class, float.class, int.class, int.class);
        } catch (Throwable ignored) {}
        try {
            Class<?> frameClass = Class.forName("com.dragonminez.common.network.S2C.TriggerImpactFrameS2C");
            dmzImpactFrameCtor = frameClass.getConstructor(float.class, float.class, int.class, boolean.class);
        } catch (Throwable ignored) {}
        try {
            Class<?> kbClass = Class.forName("com.dragonminez.server.events.players.combat.KnockbackHelper");
            dmzKnockbackApply = kbClass.getMethod("apply", LivingEntity.class, Vec3.class);
        } catch (Throwable ignored) {}
        try {
            Class<?> momClass = Class.forName("com.dragonminez.server.events.players.combat.MomentumImpactHandler");
            Class<?> typeEnum = Class.forName("com.dragonminez.server.events.players.combat.MomentumImpactHandler$CollisionImpactType");
            dmzCollisionWall = Enum.valueOf((Class<Enum>) typeEnum, "WALL");
            dmzCollisionGround = Enum.valueOf((Class<Enum>) typeEnum, "GROUND");
            dmzRegisterCollisionImpact = momClass.getMethod(
                    "registerCollisionImpact",
                    LivingEntity.class, typeEnum, float.class, Vec3.class, int.class, int.class, float.class
            );
        } catch (Throwable ignored) {}
        try {
            Class<?> soundsClass = Class.forName("com.dragonminez.common.init.MainSounds");
            Field critField = soundsClass.getField("CRITICO2");
            Object critObj = critField.get(null);
            if (critObj instanceof RegistryObject<?> reg && reg.isPresent() && reg.get() instanceof SoundEvent se) {
                dmzCritSound = se;
            }
            Field expField = soundsClass.getField("KI_EXPLOSION_IMPACT");
            Object expObj = expField.get(null);
            if (expObj instanceof RegistryObject<?> reg && reg.isPresent() && reg.get() instanceof SoundEvent se) {
                dmzExplosionSound = se;
            }
        } catch (Throwable ignored) {}
    }

    public static void triggerImpactFrame(LivingEntity anchor, float intensity, float duration, int ticks, boolean flash) {
        if (anchor == null) return;
        initDmzBridge();
        if (dmzSendToTracking == null || dmzImpactFrameCtor == null) return;
        try {
            Object pkt = dmzImpactFrameCtor.newInstance(intensity, duration, ticks, flash);
            dmzSendToTracking.invoke(null, pkt, anchor);
        } catch (Throwable ignored) {}
    }

    private static int resolveAuraColor(LivingEntity entity, int fallback) {
        if (entity instanceof ServerPlayer player) {
            if (GodKiRetentionTracker.isAdrenalineActive(player.getUUID())) {
                return COLOR_CRIMSON;
            }
            StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
            if (data != null && data.getCharacter() != null) {
                float[] rgb = data.getCharacter().getActiveRgbAuraColor();
                if (rgb != null && rgb.length >= 3) {
                    int r = Math.max(0, Math.min(255, Math.round(rgb[0] * 255.0f)));
                    int g = Math.max(0, Math.min(255, Math.round(rgb[1] * 255.0f)));
                    int b = Math.max(0, Math.min(255, Math.round(rgb[2] * 255.0f)));
                    return (r << 16) | (g << 8) | b;
                }
            }
        }
        return fallback;
    }

    private static void sendCircularShockwaveRings(ServerPlayer anchor, Vec3 point, float shockScale, int shockTicks, int color1, int color2, boolean doubleRing) {
        initDmzBridge();
        if (dmzSendToTracking == null || dmzShockwaveCtor == null) return;
        try {
            Object pkt = dmzShockwaveCtor.newInstance(point.x, point.y, point.z, shockScale, color1, shockTicks);
            dmzSendToTracking.invoke(null, pkt, anchor);
            if (doubleRing) {
                Object pkt2 = dmzShockwaveCtor.newInstance(point.x, point.y, point.z, shockScale * 0.72F, color2, Math.max(7, shockTicks - 3));
                dmzSendToTracking.invoke(null, pkt2, anchor);
            }
        } catch (Throwable ignored) {}
    }

    private static void sendDmzNativeVfx(ServerPlayer anchor, Vec3 point, Vec3 axis, float burstScale, int burstTicks, float shockScale, int shockTicks, int color1, int color2, boolean doubleRing) {
        initDmzBridge();
        if (dmzSendToTracking == null) return;
        try {
            if (dmzImpactBurstCtor != null) {
                Object pkt = dmzImpactBurstCtor.newInstance(point, axis, burstScale, color1, color2, true, burstTicks);
                dmzSendToTracking.invoke(null, pkt, anchor);
            }
            if (dmzShockwaveCtor != null) {
                Object pkt = dmzShockwaveCtor.newInstance(point.x, point.y, point.z, shockScale, color1, shockTicks);
                dmzSendToTracking.invoke(null, pkt, anchor);
                if (doubleRing) {
                    Object pkt2 = dmzShockwaveCtor.newInstance(point.x, point.y, point.z, shockScale * 0.72F, color2, Math.max(8, shockTicks - 4));
                    dmzSendToTracking.invoke(null, pkt2, anchor);
                }
            }
        } catch (Throwable ignored) {}
    }
    private static void applyNativeLaunchAndCollision(LivingEntity target, Vec3 launchDir, double horizontalPower, double lift, float burstScale, int color1, int color2) {
        initDmzBridge();
        Vec3 launchVel = new Vec3(launchDir.x * horizontalPower, lift, launchDir.z * horizontalPower);
        boolean appliedKb = false;
        if (dmzKnockbackApply != null) {
            try {
                dmzKnockbackApply.invoke(null, target, launchVel);
                appliedKb = true;
            } catch (Throwable ignored) {}
        }
        if (!appliedKb) {
            target.push(launchVel.x * 0.6, launchVel.y, launchVel.z * 0.6);
            target.hurtMarked = true;
        }
        if (dmzRegisterCollisionImpact != null && dmzCollisionWall != null && dmzCollisionGround != null) {
            try {
                Object impactType = (target.onGround() || launchDir.y < -0.4) ? dmzCollisionGround : dmzCollisionWall;
                dmzRegisterCollisionImpact.invoke(null, target, impactType, 0.0F, launchDir, color1, color2, burstScale);
            } catch (Throwable ignored) {}
        }
    }

    private static boolean hasDivineClashEligibility(ServerPlayer player) {
        if (player == null) return false;
        UUID id = player.getUUID();
        if (GodKiRetentionTracker.isAdrenalineActive(id)) {
            return true;
        }
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || data.getCharacter() == null) {
            return false;
        }
        String race = data.getCharacter().getRaceName();
        if (race != null && race.equalsIgnoreCase("glind")) {
            return true;
        }
        if (!data.getCharacter().hasActiveForm()) {
            return false;
        }
        if (GodRitualHelper.isActiveForm(data)) {
            return true;
        }
        String targetGroup = AddonConfig.TARGET_FORM_GROUP.get();
        String baseTargetForm = AddonConfig.TARGET_FORM_NAME.get();
        String activeGroup = data.getCharacter().getActiveFormGroup();
        String activeForm = data.getCharacter().getActiveForm();
        boolean isMasteredTarget = activeGroup != null
                && activeForm != null
                && activeGroup.equalsIgnoreCase(targetGroup)
                && (activeForm.equalsIgnoreCase(baseTargetForm)
                || activeForm.equalsIgnoreCase(HybridFormHelper.MASTERED_DIVINE_OUTLINE)
                || activeForm.startsWith(HybridFormHelper.EYE_FADE_PLAIN_PREFIX)
                || activeForm.startsWith(HybridFormHelper.EYE_FADE_DIVINE_PREFIX)
                || activeForm.startsWith(HybridFormHelper.DIVINE_OUTLINE_FADE_PREFIX));
        return isMasteredTarget && GodKiRetentionTracker.hasAbsorbedGodKi(id);
    }

    public static void recordEntityHitPlayer(LivingEntity attacker, ServerPlayer victim) {
        if (attacker == null || victim == null || attacker == victim) return;
        if (!AddonConfig.ENABLE_DIVINE_CLASH.get()) return;
        recordHit(attacker.getUUID(), victim.getUUID(), System.currentTimeMillis());
    }

    public static void tryTriggerClash(ServerPlayer attacker, LivingEntity target, boolean isCrit) {
        if (attacker == null || target == null || attacker == target) return;
        if (target instanceof ServerPlayer allyTarget && attacker.isAlliedTo(allyTarget)) return;
        if (!AddonConfig.ENABLE_DIVINE_CLASH.get()) return;
        if ("com.dragonminez.common.init.entities.PunchMachineEntity".equals(target.getClass().getName())) return;
        if (!(attacker.level() instanceof ServerLevel serverLevel)) return;

        UUID attackerId = attacker.getUUID();
        if (!hasDivineClashEligibility(attacker)) return;

        long now = System.currentTimeMillis();
        ServerPlayer partnerPlayer = null;
        boolean mutualClash = false;

        pruneStaleEntries(now);

        // 1. PvP mutual divine clash (skip if teammates/allies to avoid accidental friendly-fire clash)
        if (target instanceof ServerPlayer defender && !attacker.isAlliedTo(defender)) {
            UUID defId = defender.getUUID();
            RecentHit defLast = LAST_HIT_BY_ATTACKER.get(defId);
            if (hasDivineClashEligibility(defender) && defLast != null && attackerId.equals(defLast.targetId) && (now - defLast.timeMs) <= CLASH_WINDOW_MS) {
                mutualClash = true;
                partnerPlayer = defender;
            }
        }

        // 2. Co-op divine clash
        if (!mutualClash) {
            RecentHit prevOnTarget = LAST_HIT_ON_TARGET.get(target.getUUID());
            if (prevOnTarget != null && !attackerId.equals(prevOnTarget.attackerId) && (now - prevOnTarget.timeMs) <= CLASH_WINDOW_MS) {
                ServerPlayer ally = serverLevel.getServer().getPlayerList().getPlayer(prevOnTarget.attackerId);
                if (ally != null && hasDivineClashEligibility(ally)) {
                    mutualClash = true;
                    partnerPlayer = ally;
                }
            }
        }

        recordHit(attackerId, target.getUUID(), now);

        // 3. Critical hit -> CATACLYSMIC Divine Clash (rare in Better Combat, so always huge!)
        if (isCrit) {
            Long cdUntil = CLASH_COOLDOWN_UNTIL.get(attackerId);
            if (cdUntil == null || now >= cdUntil) {
                CLASH_COOLDOWN_UNTIL.put(attackerId, now + CRIT_MIN_COOLDOWN_MS);
                if (partnerPlayer != null) {
                    CLASH_COOLDOWN_UNTIL.put(partnerPlayer.getUUID(), now + CRIT_MIN_COOLDOWN_MS);
                }
                executeCataclysmicClash(serverLevel, attacker, target, partnerPlayer);
                return;
            }
        }

        // 4. PvP / Co-op mutual clash -> Heavy Divine Clash
        if (mutualClash) {
            boolean isCoopClash = !(target instanceof ServerPlayer) && partnerPlayer != null;
            Long cdUntil = CLASH_COOLDOWN_UNTIL.get(attackerId);
            Long targetCdUntil = isCoopClash ? TARGET_COOP_COOLDOWN_UNTIL.get(target.getUUID()) : null;
            if ((cdUntil == null || now >= cdUntil) && (targetCdUntil == null || now >= targetCdUntil)) {
                double cdSec = isCoopClash
                        ? AddonConfig.COOP_CLASH_COOLDOWN_SECONDS.get()
                        : AddonConfig.DIVINE_CLASH_COOLDOWN_SECONDS.get();
                long nextCd = now + Math.round(cdSec * 1000.0);
                CLASH_COOLDOWN_UNTIL.put(attackerId, nextCd);
                if (partnerPlayer != null) {
                    CLASH_COOLDOWN_UNTIL.put(partnerPlayer.getUUID(), nextCd);
                }
                if (isCoopClash) {
                    TARGET_COOP_COOLDOWN_UNTIL.put(target.getUUID(), nextCd);
                }
                executeCataclysmicClash(serverLevel, attacker, target, partnerPlayer);
                return;
            }
        }

        // 5. Normal melee hit -> Always gives a snappy Divine Clash impact!
        Long lastNormal = LAST_NORMAL_CLASH_MS.get(attackerId);
        if (lastNormal == null || (now - lastNormal) >= NORMAL_HIT_GUARD_MS) {
            LAST_NORMAL_CLASH_MS.put(attackerId, now);
            executeNormalClash(serverLevel, attacker, target);
        }
    }

    private static void recordHit(UUID attackerId, UUID targetId, long now) {
        RecentHit hit = new RecentHit(attackerId, targetId, now);
        LAST_HIT_BY_ATTACKER.put(attackerId, hit);
        LAST_HIT_ON_TARGET.put(targetId, hit);
    }

    /**
     * Normal Better Combat melee hit: snappy, crisp DBZ shockwave & sparks on every punch
     * without knocking the enemy out of combo range.
     */
    private static void executeNormalClash(ServerLevel level, ServerPlayer attacker, LivingEntity target) {
        initDmzBridge();
        double mx = attacker.getX() * 0.35 + target.getX() * 0.65;
        double my = target.getY() + target.getBbHeight() * 0.58;
        double mz = attacker.getZ() * 0.35 + target.getZ() * 0.65;

        int c1 = resolveAuraColor(attacker, COLOR_CRIMSON);
        int c2 = (target instanceof ServerPlayer) ? resolveAuraColor(target, COLOR_GOLD) : COLOR_GOLD;
        double r1 = ((c1 >> 16) & 0xFF) / 255.0, g1 = ((c1 >> 8) & 0xFF) / 255.0, b1 = (c1 & 0xFF) / 255.0;
        double r2 = ((c2 >> 16) & 0xFF) / 255.0, g2 = ((c2 >> 8) & 0xFF) / 255.0, b2 = (c2 & 0xFF) / 255.0;

        Vec3 point = new Vec3(mx, my, mz);
        Vec3 axis = new Vec3(target.getX() - attacker.getX(), 0.0, target.getZ() - attacker.getZ());
        axis = axis.lengthSqr() < 1.0E-6 ? attacker.getLookAngle() : axis.normalize();

        boolean isPvp = target instanceof ServerPlayer;

        boolean pvpBoost = isPvp && AddonConfig.PVP_ENHANCED_CLASH.get();
        float normVol = AddonConfig.NORMAL_CLASH_SOUND_VOLUME.get().floatValue();

        if (pvpBoost) {
            if (dmzCritSound != null) {
                level.playSound(null, mx, my, mz, dmzCritSound, SoundSource.PLAYERS, 1.50F, 0.95F + level.random.nextFloat() * 0.12F);
            } else {
                level.playSound(null, mx, my, mz, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.15F, 1.05F);
            }
            if (dmzExplosionSound != null) {
                level.playSound(null, mx, my, mz, dmzExplosionSound, SoundSource.PLAYERS, 0.85F, 1.20F);
            }
            triggerImpactFrame(target, 0.55f, 0.03f, 1, false);
        } else if (normVol > 0.001F) {
            if (dmzCritSound != null) {
                level.playSound(null, mx, my, mz, dmzCritSound, SoundSource.PLAYERS, normVol, 1.15F + level.random.nextFloat() * 0.12F);
            } else {
                level.playSound(null, mx, my, mz, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, Math.min(1.5F, normVol * 0.9F), 1.05F);
            }
        }

        if (AddonConfig.SUBTLE_PARTICLES.get()) {
            if (pvpBoost) {
                // Big, clean circular shockwave rings in PvP (no weird SPARKS/dust blobs)
                sendCircularShockwaveRings(attacker, point, 4.4F, 11, c1, c2, true);
                level.sendParticles(ParticleTypes.CRIT, mx, my, mz, 3, 0.18, 0.18, 0.18, 0.12);
                DmzParticleHelper.spawnDivine(level, mx, my, mz, 2, 0.28, 0.28, 0.28, r1, g1, b1);
            } else {
                // Big, clean circular shockwave ring in PvE with minimal crisp contact glint
                sendCircularShockwaveRings(attacker, point, 3.0F, 9, c1, c2, false);
                level.sendParticles(ParticleTypes.CRIT, mx, my, mz, 2, 0.14, 0.14, 0.14, 0.10);
                DmzParticleHelper.spawnDivine(level, mx, my, mz, 1, 0.22, 0.22, 0.22, r1, g1, b1);
            }
        }
    }

    /**
     * Critical hit (or PvP/Co-op clash): CATACLYSMIC DBZ Divine Clash!
     */
    private static void executeCataclysmicClash(ServerLevel level, ServerPlayer attacker, LivingEntity target, ServerPlayer partner) {
        initDmzBridge();
        double mx = attacker.getX() * 0.35 + target.getX() * 0.65;
        double my = (attacker.getY() + target.getY()) * 0.5 + 1.05;
        double mz = attacker.getZ() * 0.35 + target.getZ() * 0.65;
        double groundY = Math.min(attacker.getY(), target.getY()) + 0.15;

        int c1 = resolveAuraColor(attacker, COLOR_CRIMSON);
        int c2 = (partner != null) ? resolveAuraColor(partner, COLOR_GOLD)
                : ((target instanceof ServerPlayer) ? resolveAuraColor(target, COLOR_GOLD) : COLOR_GOLD);
        double r1 = ((c1 >> 16) & 0xFF) / 255.0, g1 = ((c1 >> 8) & 0xFF) / 255.0, b1 = (c1 & 0xFF) / 255.0;
        double r2 = ((c2 >> 16) & 0xFF) / 255.0, g2 = ((c2 >> 8) & 0xFF) / 255.0, b2 = (c2 & 0xFF) / 255.0;

        Vec3 point = new Vec3(mx, my, mz);
        Vec3 axis = new Vec3(target.getX() - attacker.getX(), 0.0, target.getZ() - attacker.getZ());
        axis = axis.lengthSqr() < 1.0E-6 ? attacker.getLookAngle() : axis.normalize();

        // 1. Massive layered DBZ audio
        if (dmzCritSound != null) {
            level.playSound(null, mx, my, mz, dmzCritSound, SoundSource.PLAYERS, 2.8F, 0.72F);
        }
        if (dmzExplosionSound != null) {
            level.playSound(null, mx, my, mz, dmzExplosionSound, SoundSource.PLAYERS, 2.0F, 0.90F);
        } else {
            level.playSound(null, mx, my, mz, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.55F);
        }
        level.playSound(null, mx, my, mz, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.15F, 0.85F);

        boolean isPvpClash = AddonConfig.PVP_ENHANCED_CLASH.get() && ((target instanceof ServerPlayer) || (partner != null));

        // 2. Heavy Anime Impact Frame + Double Native 3D Shockwave + Particle Storm
        triggerImpactFrame(attacker, isPvpClash ? 1.0f : 0.95f, isPvpClash ? 0.11f : 0.09f, isPvpClash ? 5 : 4, true);
        if (AddonConfig.SUBTLE_PARTICLES.get()) {
            sendDmzNativeVfx(attacker, point, axis, isPvpClash ? 9.0F : 7.5F, isPvpClash ? 26 : 22, isPvpClash ? 10.5F : 8.5F, isPvpClash ? 22 : 18, c1, c2, true);
            level.sendParticles(ParticleTypes.FLASH, mx, my, mz, isPvpClash ? 6 : 4, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, mx, my, mz, 1, 0.0, 0.0, 0.0, 0.0);
            DmzParticleHelper.spawnSparks(level, mx, my, mz, isPvpClash ? 32 : 24, 0.75, 0.75, 0.75, r1, g1, b1);
            DmzParticleHelper.spawnSparks(level, mx, my, mz, isPvpClash ? 26 : 18, 0.75, 0.75, 0.75, r2, g2, b2);
            DmzParticleHelper.spawnDivine(level, mx, my, mz, isPvpClash ? 22 : 16, 0.80, 0.80, 0.80, r1, g1, b1);
            DmzParticleHelper.spawnLightning(level, mx, my, mz, isPvpClash ? 24 : 16, 1.15, 1.15, 1.15, 0.34);
            spawnShockwaveRing(level, mx, my, mz, groundY, 1.8, 32);
            while (ACTIVE_SHOCKWAVES.size() >= 12) {
                ACTIVE_SHOCKWAVES.remove(0);
            }
            ACTIVE_SHOCKWAVES.add(new ActiveShockwave(level, mx, my, mz, groundY, true));
        }

        // 3. Brutal launch + native DMZ wall/ground crater collision
        applyNativeLaunchAndCollision(target, axis, isPvpClash ? 2.75 : 2.40, isPvpClash ? 0.65 : 0.55, isPvpClash ? 7.2F : 6.0F, c1, c2);

        // 4. Wide radial shockwave push (8.5 blocks; skips allies, co-op players in PvE, and tamed pets; capped to 16 entities for TPS)
        boolean targetIsPlayer = target instanceof ServerPlayer;
        AABB box = new AABB(mx - 8.5, my - 5.0, mz - 8.5, mx + 8.5, my + 5.0, mz + 8.5);
        int pushedCount = 0;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (entity == target || entity == partner) continue;
            if (entity != attacker && entity.isAlliedTo(attacker)) continue;
            if (entity != attacker && !targetIsPlayer && entity instanceof ServerPlayer) continue;
            if (entity instanceof TamableAnimal tamable && (tamable.isOwnedBy(attacker) || (partner != null && tamable.isOwnedBy(partner)))) {
                continue;
            }
            double dx = entity.getX() - mx;
            double dz = entity.getZ() - mz;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 0.001 && dist <= 8.5) {
                double strength = (entity == attacker) ? 0.45 : (isPvpClash ? 1.75 : 1.45);
                double scale = (1.0 - (dist / 8.5) * 0.4) * strength;
                entity.push((dx / dist) * scale, 0.38, (dz / dist) * scale);
                entity.hurtMarked = true;
                if (++pushedCount >= 16) break;
            }
        }

        // 5. Full camera shake for participants; gentle subtle rumble only for nearby bystanders (<= 12 blocks) so coop isn't disrupted
        double bystanderRadiusSq = 12.0 * 12.0;
        for (ServerPlayer viewer : level.players()) {
            boolean isParticipant = (viewer == attacker || viewer == target || viewer == partner);
            if (isParticipant) {
                AddonNetwork.sendToPlayer(viewer, new AdrenalineBurstS2C(18, 14));
            } else if (viewer.distanceToSqr(mx, my, mz) <= bystanderRadiusSq) {
                AddonNetwork.sendToPlayer(viewer, new AdrenalineBurstS2C(6, 4));
            }
        }

        if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
            Component msg = Component.translatable("message.dmzgodritualmastered.divine_clash");
            attacker.sendSystemMessage(msg, true);
            if (partner != null && partner != attacker) {
                partner.sendSystemMessage(msg, true);
            }
        }
    }

    public static void tickShockwaves() {
        if (ACTIVE_SHOCKWAVES.isEmpty()) return;
        Iterator<ActiveShockwave> it = ACTIVE_SHOCKWAVES.iterator();
        while (it.hasNext()) {
            ActiveShockwave wave = it.next();
            if (wave.level == null || wave.level.getServer() == null) {
                ACTIVE_SHOCKWAVES.remove(wave);
                continue;
            }
            wave.tick++;
            if (wave.tick == 2) {
                spawnShockwaveRing(wave.level, wave.mx, wave.my, wave.mz, wave.groundY, 3.0, 36);
                spawnEnergyRays(wave.level, wave.mx, wave.my, wave.mz, wave.cataclysmic);
            } else if (wave.tick == 5) {
                spawnShockwaveRing(wave.level, wave.mx, wave.my, wave.mz, wave.groundY, 4.6, 44);
                if (wave.cataclysmic) {
                    DmzParticleHelper.spawnLightning(wave.level, wave.mx, wave.my, wave.mz, 10, 2.2, 1.5, 2.2, 0.25);
                }
            } else if (wave.tick == 8 && wave.cataclysmic) {
                spawnShockwaveRing(wave.level, wave.mx, wave.my, wave.mz, wave.groundY, 6.4, 52);
                ACTIVE_SHOCKWAVES.remove(wave);
            } else if (wave.tick > 8 || (!wave.cataclysmic && wave.tick >= 6)) {
                ACTIVE_SHOCKWAVES.remove(wave);
            }
        }
    }

    private static void spawnShockwaveRing(ServerLevel level, double mx, double my, double mz, double groundY, double radius, int pts) {
        for (int i = 0; i < pts; i++) {
            double a = (2.0 * Math.PI * i) / pts;
            double cos = Math.cos(a) * radius;
            double sin = Math.sin(a) * radius;
            level.sendParticles(CLASH_CRIMSON, mx + cos, my + sin * 0.7, mz + sin * 0.7, 2, 0.08, 0.08, 0.08, 0.04);
            level.sendParticles(CLASH_GOLD, mx + cos, my - sin * 0.7, mz + sin * 0.7, 2, 0.08, 0.08, 0.08, 0.04);
            level.sendParticles(ParticleTypes.CLOUD, mx + cos * 1.1, groundY, mz + sin * 1.1, 1, cos * 0.04, 0.02, sin * 0.04, 0.03);
        }
    }

    private static void spawnEnergyRays(ServerLevel level, double mx, double my, double mz, boolean cataclysmic) {
        double[][] dirs = cataclysmic ? new double[][]{
                {1, 0.6, 0}, {-1, 0.6, 0}, {0, 0.6, 1}, {0, 0.6, -1},
                {0.7, -0.4, 0.7}, {-0.7, -0.4, -0.7}, {0.7, -0.4, -0.7}, {-0.7, -0.4, 0.7},
                {0.7, 0.7, 0.7}, {-0.7, 0.7, -0.7}, {0, 1.0, 0}, {0, -0.6, 0}
        } : new double[][]{
                {1, 0.6, 0}, {-1, 0.6, 0}, {0, 0.6, 1}, {0, 0.6, -1},
                {0.7, -0.4, 0.7}, {-0.7, -0.4, -0.7}
        };
        int steps = cataclysmic ? 8 : 6;
        for (int d = 0; d < dirs.length; d++) {
            DustParticleOptions rayColor = (d % 2 == 0) ? CLASH_CRIMSON : CLASH_GOLD;
            for (int step = 1; step <= steps; step++) {
                double dist = step * 0.65;
                level.sendParticles(rayColor, mx + dirs[d][0] * dist, my + dirs[d][1] * dist, mz + dirs[d][2] * dist, 2, 0.05, 0.05, 0.05, 0.02);
            }
        }
    }

    private static void pruneStaleEntries(long now) {
        if (now - lastPruneMs < 60_000L) return;
        lastPruneMs = now;
        long hitCutoff = now - 60_000L;
        LAST_HIT_BY_ATTACKER.entrySet().removeIf(e -> e.getValue().timeMs < hitCutoff);
        LAST_HIT_ON_TARGET.entrySet().removeIf(e -> e.getValue().timeMs < hitCutoff);
        LAST_NORMAL_CLASH_MS.entrySet().removeIf(e -> e.getValue() < hitCutoff);
        CLASH_COOLDOWN_UNTIL.entrySet().removeIf(e -> e.getValue() < now);
        TARGET_COOP_COOLDOWN_UNTIL.entrySet().removeIf(e -> e.getValue() < now);
    }

    public static void clearAll() {
        LAST_HIT_BY_ATTACKER.clear();
        LAST_HIT_ON_TARGET.clear();
        LAST_NORMAL_CLASH_MS.clear();
        CLASH_COOLDOWN_UNTIL.clear();
        TARGET_COOP_COOLDOWN_UNTIL.clear();
        ACTIVE_SHOCKWAVES.clear();
    }
}
