package com.esepibe.dmzgodritualmastered.data;

import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import com.esepibe.dmzgodritualmastered.network.AddonNetwork;
import com.esepibe.dmzgodritualmastered.network.SyncAbsorbedGodKiS2C;
import com.esepibe.dmzgodritualmastered.network.SyncHudStateS2C;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class GodKiRetentionTracker {
    private static final String NBT_ROOT = "dmz_absorbed_god_ki";
    private static final String NBT_STATS = "stats";
    private static final String NBT_TICKS_LEFT = "ticks_left";
    private static final String NBT_DIVINE_MASTERY = "dmz_divine_mastery_percent";
    private static final String NBT_ADRENALINE_ROOT = "dmz_adrenaline_mode";
    private static final String NBT_ADRENALINE_COOLDOWN_UNTIL = "dmz_adrenaline_cooldown_until";
    private static final String NBT_ADRENALINE_EXHAUSTION_UNTIL = "dmz_adrenaline_exhaustion_until";
    private static final String NBT_STAT_ABSORPTIONS = "dmz_stat_absorptions";
    private static final String NBT_STAT_ADRENALINE_TRIGGERS = "dmz_stat_adrenaline_triggers";
    private static final String NBT_STAT_LETHAL_SAVES = "dmz_stat_lethal_saves";
    private static final String NBT_STAT_ADRENALINE_KILLS = "dmz_stat_adrenaline_kills";
    private static final String[] TRACKED_STATS = {"STR", "SKP", "RES", "DEF", "STM", "VIT", "PWR", "ENE", "SPEED"};

    public static final class RetainedDivineState {
        public final Map<String, Double> multipliers;
        public final int totalTicks;
        public int remainingTicks;
        public int lastOutlineFadeStep;
        public boolean adrenalineUsed;

        public RetainedDivineState(Map<String, Double> multipliers, int remainingTicks) {
            this(multipliers, remainingTicks, remainingTicks);
        }

        public RetainedDivineState(Map<String, Double> multipliers, int totalTicks, int remainingTicks) {
            this.multipliers = multipliers;
            this.totalTicks = Math.max(20, totalTicks);
            this.remainingTicks = remainingTicks;
            this.lastOutlineFadeStep = -1;
        }
    }

    public static final class FlickerState {
        public final Map<String, Double> cachedRitualMultipliers;
        // 0 = SSJ God, 1..4 = Bajada gradual con outline apagándose, 5 = SSJ rubio (ojos rojos), 6..9 = Subida gradual a God
        public int waveIndex;
        public int stepTicksRemaining;
        public boolean settlingDown;
        public String currentGroup;
        public String currentForm;

        public FlickerState(Map<String, Double> cachedRitualMultipliers, String godGroup, String godForm) {
            this.cachedRitualMultipliers = cachedRitualMultipliers;
            this.waveIndex = 0;
            this.stepTicksRemaining = 24; // Breve retencion inicial en SSJ God (~1.2s) antes del primer descenso suave
            this.settlingDown = false;
            this.currentGroup = godGroup;
            this.currentForm = godForm;
        }
    }

    public static final class EyeFadeState {
        public final int totalTicks;
        public final boolean withDivineOutline;
        public int ticksRemaining;
        public int lastStep;

        public EyeFadeState(int totalTicks, boolean withDivineOutline) {
            this.totalTicks = totalTicks;
            this.withDivineOutline = withDivineOutline;
            this.ticksRemaining = totalTicks;
            this.lastStep = 0;
        }
    }

    public static final class AdrenalineState {
        public final Map<String, Double> multipliers;
        public int totalTicks;
        public int remainingTicks;
        public int extendedTicks = 0;
        public boolean flickerShowingBase = false;

        public AdrenalineState(Map<String, Double> multipliers, int totalTicks) {
            this.multipliers = multipliers;
            this.totalTicks = Math.max(20, totalTicks);
            this.remainingTicks = this.totalTicks;
        }
    }

    private static final UUID ADRENALINE_ATK_SPEED_UUID = UUID.fromString("c4e7f2b1-8c3a-4b9e-9a1d-7e2f4b8c1a01");
    private static final UUID ADRENALINE_MOVE_SPEED_UUID = UUID.fromString("c4e7f2b1-8c3a-4b9e-9a1d-7e2f4b8c1a02");

    private static final Map<UUID, RetainedDivineState> ACTIVE_DIVINE = new ConcurrentHashMap<>();
    private static final Map<UUID, AdrenalineState> ACTIVE_ADRENALINE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ADRENALINE_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ADRENALINE_EXHAUSTION_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, ServerBossEvent> ADRENALINE_BOSS_BARS = new ConcurrentHashMap<>();
    private static final Map<UUID, FlickerState> FLICKER_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, EyeFadeState> EYE_FADE_STATES = new ConcurrentHashMap<>();
    private static final Map<StatsData, UUID> STATS_OWNER_CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private GodKiRetentionTracker() {}

    public static void bindStatsOwner(StatsData data, Player player) {
        if (data != null && player != null) {
            STATS_OWNER_CACHE.put(data, player.getUUID());
        }
    }

    @Nullable
    public static UUID getOwner(StatsData data) {
        return data != null ? STATS_OWNER_CACHE.get(data) : null;
    }

    public static boolean hasAbsorbedGodKi(UUID playerId) {
        return playerId != null && ACTIVE_DIVINE.containsKey(playerId);
    }

    @Nullable
    public static RetainedDivineState getRetainedDivineState(UUID playerId) {
        return playerId != null ? ACTIVE_DIVINE.get(playerId) : null;
    }

    public static boolean isFlickering(UUID playerId) {
        return playerId != null && FLICKER_STATES.containsKey(playerId);
    }

    @Nullable
    public static FlickerState getFlickerState(UUID playerId) {
        return playerId != null ? FLICKER_STATES.get(playerId) : null;
    }

    public static FlickerState getOrCreateFlickerState(
            UUID playerId,
            StatsData data,
            String godGroup,
            String godForm
    ) {
        return FLICKER_STATES.computeIfAbsent(
                playerId,
                id -> {
                    Map<String, Double> mults = captureSsjGodMultipliers(data);
                    if (mults.isEmpty()) {
                        mults = captureRitualMultipliers(data);
                    }
                    return new FlickerState(mults, godGroup, godForm);
                }
        );
    }

    public static void clearFlicker(UUID playerId) {
        if (playerId != null) {
            FLICKER_STATES.remove(playerId);
        }
    }

    public static void startEyeFade(UUID playerId, int totalTicks, boolean withDivineOutline) {
        if (playerId != null && totalTicks > 0) {
            EYE_FADE_STATES.put(playerId, new EyeFadeState(totalTicks, withDivineOutline));
        }
    }

    public static boolean hasEyeFade(UUID playerId) {
        return playerId != null && EYE_FADE_STATES.containsKey(playerId);
    }

    @Nullable
    public static EyeFadeState getEyeFadeState(UUID playerId) {
        return playerId != null ? EYE_FADE_STATES.get(playerId) : null;
    }

    public static void clearEyeFade(UUID playerId) {
        if (playerId != null) {
            EYE_FADE_STATES.remove(playerId);
        }
    }

    public static Map<String, Double> captureRitualMultipliers(StatsData data) {
        Map<String, Double> map = new HashMap<>();
        double override = AddonConfig.MULTIPLIER_OVERRIDE.get();
        for (String stat : TRACKED_STATS) {
            double val = override > 0.0 ? override : data.getFormMultiplier(stat);
            if (val > 1.0) {
                map.put(stat, val);
            }
        }
        return map;
    }

    public static Map<String, Double> captureSsjGodMultipliers(StatsData data) {
        Map<String, Double> map = new HashMap<>();
        if (data == null) return map;
        double override = AddonConfig.MULTIPLIER_OVERRIDE.get();
        if (override > 0.0) {
            for (String stat : TRACKED_STATS) {
                map.put(stat, override);
            }
            return map;
        }
        com.dragonminez.common.config.GeneralServerConfig.GodRitualConfig ritualCfg =
                com.dragonminez.common.util.GodRitualHelper.config();
        String godGroup = ritualCfg != null ? ritualCfg.getGroupName() : "godritual";
        String godForm = ritualCfg != null ? ritualCfg.getFormName() : "supersaiyangodritual";
        var character = data.getCharacter();
        if (character != null && godGroup != null && godForm != null && !godGroup.isEmpty() && !godForm.isEmpty()) {
            String prevGroup = character.getActiveFormGroup();
            String prevForm = character.getActiveForm();
            boolean hadPrev = character.hasActiveForm();
            try {
                character.setActiveForm(godGroup, godForm);
                for (String stat : TRACKED_STATS) {
                    double val = data.getFormMultiplier(stat);
                    if (val > 1.0) {
                        map.put(stat, val);
                    }
                }
            } finally {
                if (hadPrev) {
                    character.setActiveForm(prevGroup, prevForm);
                } else {
                    character.clearActiveForm();
                }
            }
        }
        if (map.isEmpty()) {
            try {
                com.dragonminez.common.config.FormConfig groupCfg =
                        com.dragonminez.common.config.ConfigManager.getFormGroup(
                                com.dragonminez.common.util.GodRitualHelper.RACE, godGroup);
                if (groupCfg != null) {
                    com.dragonminez.common.config.FormConfig.FormData formData = groupCfg.getForm(godForm);
                    if (formData != null) {
                        for (String stat : TRACKED_STATS) {
                            double val = readFormDataMultiplier(formData, stat);
                            if (val > 1.0) {
                                map.put(stat, val);
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }
        if (map.isEmpty()) {
            map.putAll(captureRitualMultipliers(data));
        }
        return map;
    }

    private static double readFormDataMultiplier(Object formData, String stat) {
        if (formData == null || stat == null) return 1.0;
        String getter = "get" + stat.substring(0, 1).toUpperCase(Locale.ROOT) + stat.substring(1).toLowerCase(Locale.ROOT) + "Multiplier";
        for (String methodName : new String[]{getter, "getMultiplier"}) {
            try {
                Method m = methodName.equals("getMultiplier")
                        ? formData.getClass().getMethod(methodName, String.class)
                        : formData.getClass().getMethod(methodName);
                Object res = methodName.equals("getMultiplier") ? m.invoke(formData, stat) : m.invoke(formData);
                if (res instanceof Number num) {
                    return num.doubleValue();
                }
            } catch (Throwable ignored) {}
        }
        return 1.0;
    }

    public static void activateServer(ServerPlayer player, Map<String, Double> multipliers, int durationTicks) {
        if (player == null || multipliers == null || multipliers.isEmpty() || durationTicks <= 0) return;
        Map<String, Double> copy = new HashMap<>(multipliers);
        RetainedDivineState state = new RetainedDivineState(copy, durationTicks);
        ACTIVE_DIVINE.put(player.getUUID(), state);
        saveToNbt(player, state);
        applyDivineStatusIcon(player, durationTicks);
        AdvancementHelper.grant(player, AdvancementHelper.ABSORBED_DIVINE_POWER);
        incrementStat(player, NBT_STAT_ABSORPTIONS);
        syncHud(player);
        AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), copy));
    }

    public static void applyDivineStatusIcon(ServerPlayer player, int remainingTicks) {
        if (player == null || remainingTicks <= 0) return;
        if (AddonConfig.SHOW_DIVINE_STATUS_ICON.get()) {
            player.removeEffect(AddonEffects.DIVINE_POWER.get());
            player.addEffect(new MobEffectInstance(
                    AddonEffects.DIVINE_POWER.get(),
                    remainingTicks,
                    0,
                    false,
                    false,
                    true
            ));
        } else {
            player.removeEffect(AddonEffects.DIVINE_POWER.get());
        }
    }

    public static void syncNbtTimer(ServerPlayer player, RetainedDivineState state) {
        if (player != null && state != null) {
            saveToNbt(player, state);
        }
    }

    public static void clearServer(ServerPlayer player) {
        if (player == null) return;
        clearFlicker(player.getUUID());
        clearEyeFade(player.getUUID());
        clearAdrenaline(player);
        player.removeEffect(AddonEffects.DIVINE_POWER.get());
        if (ACTIVE_DIVINE.remove(player.getUUID()) != null) {
            player.getPersistentData().remove(NBT_ROOT);
            AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), Collections.emptyMap()));
        }
    }

    public static void setClientState(UUID playerId, Map<String, Double> multipliers) {
        if (playerId == null) return;
        if (multipliers == null || multipliers.isEmpty()) {
            ACTIVE_DIVINE.remove(playerId);
        } else {
            ACTIVE_DIVINE.put(playerId, new RetainedDivineState(new HashMap<>(multipliers), 6000));
        }
    }

    public static void clearClientStates() {
        ACTIVE_DIVINE.clear();
        ACTIVE_ADRENALINE.clear();
        FLICKER_STATES.clear();
        EYE_FADE_STATES.clear();
        STATS_OWNER_CACHE.clear();
    }

    @Nullable
    public static RetainedDivineState loadFromNbt(ServerPlayer player) {
        if (player == null) return null;
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(NBT_ROOT)) return null;

        CompoundTag root = persistent.getCompound(NBT_ROOT);
        int ticksLeft = root.contains(NBT_TICKS_LEFT)
                ? root.getInt(NBT_TICKS_LEFT)
                : (int) Math.round(AddonConfig.DIVINE_POWER_DURATION_MINUTES.get() * 1200.0);

        if (ticksLeft <= 0) {
            persistent.remove(NBT_ROOT);
            return null;
        }

        CompoundTag statsTag = root.contains(NBT_STATS) ? root.getCompound(NBT_STATS) : root;
        Map<String, Double> restored = new HashMap<>();
        for (String key : statsTag.getAllKeys()) {
            if (NBT_TICKS_LEFT.equals(key)) continue;
            restored.put(key.toUpperCase(Locale.ROOT), statsTag.getDouble(key));
        }

        if (!restored.isEmpty()) {
            int configuredFullTicks = Math.max(20, (int) Math.round(AddonConfig.DIVINE_POWER_DURATION_MINUTES.get() * 1200.0));
            RetainedDivineState state = new RetainedDivineState(restored, Math.max(configuredFullTicks, ticksLeft), ticksLeft);
            state.adrenalineUsed = root.getBoolean("adrenaline_used");
            ACTIVE_DIVINE.put(player.getUUID(), state);
            applyDivineStatusIcon(player, ticksLeft);
            AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), restored));
            return state;
        }
        return null;
    }

    private static void saveToNbt(ServerPlayer player, RetainedDivineState state) {
        CompoundTag root = new CompoundTag();
        root.putInt(NBT_TICKS_LEFT, state.remainingTicks);
        root.putBoolean("adrenaline_used", state.adrenalineUsed);
        CompoundTag statsTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : state.multipliers.entrySet()) {
            statsTag.putDouble(entry.getKey(), entry.getValue());
        }
        root.put(NBT_STATS, statsTag);
        player.getPersistentData().put(NBT_ROOT, root);
    }

    public static boolean isTargetFormActive(StatsData data) {
        if (data == null || !data.getCharacter().hasActiveForm()) return false;
        String group = data.getCharacter().getActiveFormGroup();
        String form = data.getCharacter().getActiveForm();
        if (!AddonConfig.TARGET_FORM_GROUP.get().equalsIgnoreCase(group)) {
            return false;
        }
        return AddonConfig.TARGET_FORM_NAME.get().equalsIgnoreCase(form)
                || HybridFormHelper.MASTERED_DIVINE_OUTLINE.equalsIgnoreCase(form)
                || HybridFormHelper.isDivineOutlineFadeForm(form)
                || HybridFormHelper.isEyeFadeForm(form);
    }

    public static double getRetainedMultiplier(UUID playerId, String statName, double fallback) {
        if (playerId == null || statName == null) return fallback;
        String key = statName.toUpperCase(Locale.ROOT);

        FlickerState flicker = FLICKER_STATES.get(playerId);
        if (flicker != null) {
            Double cached = flicker.cachedRitualMultipliers.get(key);
            if (cached != null) {
                return Math.max(fallback, cached);
            }
        }

        AdrenalineState adrenaline = ACTIVE_ADRENALINE.get(playerId);
        if (adrenaline != null) {
            Double adrVal = adrenaline.multipliers.get(key);
            if (adrVal != null) {
                return Math.max(fallback, adrVal);
            }
        }

        RetainedDivineState divine = ACTIVE_DIVINE.get(playerId);
        if (divine == null) return fallback;
        Double retained = divine.multipliers.get(key);
        return retained != null ? Math.max(fallback, retained) : fallback;
    }

    public static double getDivineMastery(ServerPlayer player) {
        if (player == null) return 0.0;
        double nbtVal = Math.max(0.0, Math.min(100.0, player.getPersistentData().getDouble(NBT_DIVINE_MASTERY)));
        double dmzVal = readDmzNativeMastery(player);
        if (dmzVal > nbtVal) {
            double clamped = Math.max(0.0, Math.min(100.0, dmzVal));
            player.getPersistentData().putDouble(NBT_DIVINE_MASTERY, clamped);
            if (clamped >= 100.0) {
                AdvancementHelper.grant(player, AdvancementHelper.DIVINE_MASTERY_100);
            }
            return clamped;
        }
        return nbtVal;
    }

    public static void setDivineMastery(ServerPlayer player, double percent) {
        if (player == null) return;
        double clamped = Math.max(0.0, Math.min(100.0, percent));
        player.getPersistentData().putDouble(NBT_DIVINE_MASTERY, clamped);
        writeDmzNativeMastery(player, clamped);
        syncHud(player);
        if (clamped >= 100.0) {
            AdvancementHelper.grant(player, AdvancementHelper.DIVINE_MASTERY_100);
        }
    }

    public static void syncDivineMasteryOnLogin(ServerPlayer player) {
        if (player == null) return;
        double nbtVal = Math.max(0.0, Math.min(100.0, player.getPersistentData().getDouble(NBT_DIVINE_MASTERY)));
        double dmzVal = readDmzNativeMastery(player);
        double merged = Math.max(nbtVal, dmzVal);
        if (merged > 0.0) {
            player.getPersistentData().putDouble(NBT_DIVINE_MASTERY, merged);
            if (Math.abs(merged - dmzVal) > 0.01) {
                writeDmzNativeMastery(player, merged);
            }
        }
    }

    private static final Map<Class<?>, List<Method>> CACHED_SUB_GETTERS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> CACHED_READ_METHOD = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> CACHED_SET_METHOD = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> CACHED_ADD_METHOD = new ConcurrentHashMap<>();
    private static final Method NO_METHOD_SENTINEL;
    static {
        Method sentinel = null;
        try {
            sentinel = Object.class.getMethod("toString");
        } catch (NoSuchMethodException ignored) {}
        NO_METHOD_SENTINEL = sentinel;
    }

    private static List<Object> getDmzMasteryTargets(StatsData data) {
        List<Object> targets = new ArrayList<>();
        if (data == null) return targets;

        List<Object> roots = new ArrayList<>();
        roots.add(data);
        if (data.getCharacter() != null) {
            roots.add(data.getCharacter());
        }

        for (Object root : roots) {
            List<Method> getters = CACHED_SUB_GETTERS.computeIfAbsent(root.getClass(), cls -> {
                List<Method> found = new ArrayList<>();
                for (Method m : cls.getMethods()) {
                    if (m.getParameterCount() == 0 && m.getReturnType() != void.class && !m.getReturnType().isPrimitive() && m.getReturnType() != String.class) {
                        String lower = m.getName().toLowerCase(Locale.ROOT);
                        if (lower.contains("mastery") || lower.contains("masteries")) {
                            found.add(m);
                        }
                    }
                }
                return found;
            });
            for (Method m : getters) {
                try {
                    Object res = m.invoke(root);
                    if (res != null && !targets.contains(res)) {
                        targets.add(res);
                    }
                } catch (Throwable ignored) {}
            }
        }
        for (Object root : roots) {
            if (!targets.contains(root)) {
                targets.add(root);
            }
        }
        return targets;
    }

    private static boolean isDecimalType(Class<?> c) {
        return c == double.class || c == float.class || c == Double.class || c == Float.class;
    }

    private static Object toDecimalArg(Class<?> c, double val) {
        return (c == float.class || c == Float.class) ? (float) val : val;
    }

    @Nullable
    private static Method findCachedReadMethod(Class<?> cls) {
        Method cached = CACHED_READ_METHOD.computeIfAbsent(cls, c -> {
            Method best = null;
            for (Method m : c.getMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 2 && params[0] == String.class && params[1] == String.class) {
                    Class<?> ret = m.getReturnType();
                    if (ret == double.class || ret == float.class || Number.class.isAssignableFrom(ret)) {
                        String lower = m.getName().toLowerCase(Locale.ROOT);
                        if (lower.startsWith("get") && lower.contains("mastery")) {
                            best = m;
                            break;
                        }
                        if (best == null && lower.startsWith("get")) {
                            best = m;
                        }
                    }
                }
            }
            return best != null ? best : NO_METHOD_SENTINEL;
        });
        return cached == NO_METHOD_SENTINEL ? null : cached;
    }

    @Nullable
    private static Method findCachedWriteMethod(Class<?> cls, String prefix, Map<Class<?>, Method> cache) {
        Method cached = cache.computeIfAbsent(cls, c -> {
            Method best3 = null;
            Method best4 = null;
            for (Method m : c.getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                String lower = m.getName().toLowerCase(Locale.ROOT);
                if (!lower.startsWith(prefix)) continue;

                if (p.length == 3 && p[0] == String.class && p[1] == String.class && isDecimalType(p[2])) {
                    if (lower.contains("mastery")) {
                        best3 = m;
                        break;
                    }
                    if (best3 == null) best3 = m;
                } else if (p.length == 4 && p[0] == String.class && p[1] == String.class && isDecimalType(p[2]) && isDecimalType(p[3])) {
                    if (lower.contains("mastery")) {
                        best4 = m;
                    } else if (best4 == null) {
                        best4 = m;
                    }
                }
            }
            Method chosen = best3 != null ? best3 : best4;
            return chosen != null ? chosen : NO_METHOD_SENTINEL;
        });
        return cached == NO_METHOD_SENTINEL ? null : cached;
    }

    private static double readDmzNativeMastery(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || data.getCharacter() == null) return 0.0;

        String group = AddonConfig.TARGET_FORM_GROUP.get();
        String form = HybridFormHelper.MASTERED_DIVINE_OUTLINE;
        double val = data.getCharacter().getFormMasteries().getMastery(group, form);
        return Math.max(0.0, Math.min(100.0, val));
    }

    private static void writeDmzNativeMastery(ServerPlayer player, double percent) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || data.getCharacter() == null) return;

        String group = AddonConfig.TARGET_FORM_GROUP.get();
        String form = HybridFormHelper.MASTERED_DIVINE_OUTLINE;
        double currentNative = data.getCharacter().getFormMasteries().getMastery(group, form);
        if (percent >= currentNative) {
            double delta = percent - currentNative;
            if (delta > 0.0001) {
                data.getCharacter().getFormMasteries().addMastery(group, form, delta, 100.0);
                NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
            }
            return;
        }

        List<Object> targets = getDmzMasteryTargets(data);
        if (targets.isEmpty()) return;

        for (Object target : targets) {
            Method m = findCachedWriteMethod(target.getClass(), "set", CACHED_SET_METHOD);
            if (m != null) {
                try {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 3) {
                        m.invoke(target, group, form, toDecimalArg(p[2], percent));
                    } else {
                        m.invoke(target, group, form, toDecimalArg(p[2], percent), toDecimalArg(p[3], 100.0));
                    }
                    NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
                    return;
                } catch (Throwable ignored) {}
            }
        }

        double current = readDmzNativeMastery(player);
        double delta = percent - current;
        if (Math.abs(delta) < 0.001) return;

        for (Object target : targets) {
            Method m = findCachedWriteMethod(target.getClass(), "add", CACHED_ADD_METHOD);
            if (m != null) {
                try {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 3) {
                        m.invoke(target, group, form, toDecimalArg(p[2], delta));
                    } else {
                        m.invoke(target, group, form, toDecimalArg(p[2], delta), toDecimalArg(p[3], 100.0));
                    }
                    NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
                    return;
                } catch (Throwable ignored) {}
            }
        }
    }

    public static double getEffectiveAbsorbChance(ServerPlayer player) {
        double base = AddonConfig.ABSORB_CHANCE_PERCENT.get();
        if (!AddonConfig.ENABLE_DIVINE_MASTERY.get()) {
            return base;
        }
        double max = Math.max(base, AddonConfig.MAX_ABSORB_CHANCE_PERCENT.get());
        double mastery = getDivineMastery(player);
        return base + (max - base) * (mastery / 100.0);
    }

    public static void addDivineMasteryAmount(ServerPlayer player, double amountPercent) {
        if (player == null || amountPercent <= 0.0 || !AddonConfig.ENABLE_DIVINE_MASTERY.get()) return;

        double before = getDivineMastery(player);
        if (before >= 100.0) return;

        double after = Math.min(100.0, before + amountPercent);
        setDivineMastery(player, after);

        if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
            int beforeMilestone = (int) Math.floor(before / 25.0);
            int afterMilestone = (int) Math.floor(after / 25.0);
            if (afterMilestone > beforeMilestone && afterMilestone >= 1 && afterMilestone <= 4) {
                int milestonePercent = afterMilestone * 25;
                player.sendSystemMessage(
                        Component.translatable("message.dmzgodritualmastered.mastery_milestone", milestonePercent),
                        true
                );
            }
        }
    }

    public static void addDivineMasterySecond(ServerPlayer player, RetainedDivineState state) {
        if (player == null || state == null || !AddonConfig.ENABLE_DIVINE_MASTERY.get()) return;
        double gainPerFullBuff = AddonConfig.MASTERY_GAIN_PER_FULL_BUFF_PERCENT.get();
        if (gainPerFullBuff <= 0.0) return;

        double totalSeconds = Math.max(1.0, state.totalTicks / 20.0);
        addDivineMasteryAmount(player, gainPerFullBuff / totalSeconds);
    }

    public static long getAdrenalineCooldownUntil(ServerPlayer player) {
        if (player == null) return 0L;
        long now = System.currentTimeMillis();
        Long mem = ADRENALINE_COOLDOWN_UNTIL.get(player.getUUID());
        if (mem != null) {
            if (mem > now) return mem;
            ADRENALINE_COOLDOWN_UNTIL.remove(player.getUUID());
        }
        long nbtVal = player.getPersistentData().getLong(NBT_ADRENALINE_COOLDOWN_UNTIL);
        if (nbtVal > now) {
            ADRENALINE_COOLDOWN_UNTIL.put(player.getUUID(), nbtVal);
            return nbtVal;
        }
        if (nbtVal > 0L) {
            player.getPersistentData().remove(NBT_ADRENALINE_COOLDOWN_UNTIL);
        }
        return 0L;
    }

    public static boolean isAdrenalineOnCooldown(ServerPlayer player) {
        return getAdrenalineCooldownUntil(player) > System.currentTimeMillis();
    }

    public static int getAdrenalineCooldownRemainingSeconds(ServerPlayer player) {
        long remMs = getAdrenalineCooldownUntil(player) - System.currentTimeMillis();
        return remMs > 0L ? (int) Math.ceil(remMs / 1000.0) : 0;
    }

    public static void startAdrenalineCooldown(ServerPlayer player, double cooldownSeconds) {
        if (player == null || cooldownSeconds <= 0.0) return;
        long until = System.currentTimeMillis() + Math.round(cooldownSeconds * 1000.0);
        ADRENALINE_COOLDOWN_UNTIL.put(player.getUUID(), until);
        player.getPersistentData().putLong(NBT_ADRENALINE_COOLDOWN_UNTIL, until);
        syncHud(player);
    }

    public static void copyAdrenalineCooldown(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        if (oldPlayer == null || newPlayer == null) return;
        long until = getAdrenalineCooldownUntil(oldPlayer);
        if (until > System.currentTimeMillis()) {
            ADRENALINE_COOLDOWN_UNTIL.put(newPlayer.getUUID(), until);
            newPlayer.getPersistentData().putLong(NBT_ADRENALINE_COOLDOWN_UNTIL, until);
        }
    }

    public static void copyAdrenalineExhaustion(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        if (oldPlayer == null || newPlayer == null) return;
        int remTicks = getAdrenalineExhaustionRemainingTicks(oldPlayer);
        if (remTicks > 0) {
            long until = System.currentTimeMillis() + (remTicks * 50L);
            ADRENALINE_EXHAUSTION_UNTIL.put(newPlayer.getUUID(), until);
            newPlayer.getPersistentData().putLong(NBT_ADRENALINE_EXHAUSTION_UNTIL, until);
        }
    }

    public static void clearAdrenalineCooldown(ServerPlayer player) {
        if (player == null) return;
        ADRENALINE_COOLDOWN_UNTIL.remove(player.getUUID());
        player.getPersistentData().remove(NBT_ADRENALINE_COOLDOWN_UNTIL);
        clearAdrenalineExhaustion(player);
        syncHud(player);
    }

    public static void startAdrenalineExhaustion(ServerPlayer player, double seconds) {
        if (player == null) return;
        if (seconds <= 0.0) {
            clearAdrenalineExhaustion(player);
            return;
        }
        long until = System.currentTimeMillis() + Math.round(seconds * 1000.0);
        ADRENALINE_EXHAUSTION_UNTIL.put(player.getUUID(), until);
        player.getPersistentData().putLong(NBT_ADRENALINE_EXHAUSTION_UNTIL, until);
    }

    public static int getAdrenalineExhaustionRemainingTicks(ServerPlayer player) {
        if (player == null) return 0;
        Long mem = ADRENALINE_EXHAUSTION_UNTIL.get(player.getUUID());
        long nbtVal = player.getPersistentData().getLong(NBT_ADRENALINE_EXHAUSTION_UNTIL);
        long until = Math.max(mem != null ? mem : 0L, nbtVal);
        if (until > 0L && (mem == null || until > mem)) {
            ADRENALINE_EXHAUSTION_UNTIL.put(player.getUUID(), until);
        }
        long remMs = until - System.currentTimeMillis();
        if (remMs <= 0L) {
            ADRENALINE_EXHAUSTION_UNTIL.remove(player.getUUID());
            if (nbtVal > 0L) {
                player.getPersistentData().remove(NBT_ADRENALINE_EXHAUSTION_UNTIL);
            }
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, (remMs + 49L) / 50L);
    }

    public static void clearAdrenalineExhaustion(ServerPlayer player) {
        if (player == null) return;
        ADRENALINE_EXHAUSTION_UNTIL.remove(player.getUUID());
        player.getPersistentData().remove(NBT_ADRENALINE_EXHAUSTION_UNTIL);
        player.removeEffect(net.minecraft.world.effect.MobEffects.WEAKNESS);
        player.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
    }

    public static void updateAdrenalineBossBar(ServerPlayer player, @Nullable AdrenalineState state) {
        if (player == null) return;
        if (state == null || !AddonConfig.SHOW_ADRENALINE_BOSS_BAR.get()) {
            removeAdrenalineBossBar(player.getUUID());
        syncHud(player);
            return;
        }
        ServerBossEvent bar = ADRENALINE_BOSS_BARS.computeIfAbsent(player.getUUID(), id ->
                new ServerBossEvent(
                        Component.translatable("bossbar.dmzgodritualmastered.adrenaline"),
                        BossEvent.BossBarColor.RED,
                        BossEvent.BossBarOverlay.NOTCHED_10
                )
        );
        if (!bar.getPlayers().contains(player)) {
            bar.addPlayer(player);
        }
        float progress = Math.max(0.0f, Math.min(1.0f, (float) state.remainingTicks / Math.max(1.0f, (float) state.totalTicks)));
        bar.setProgress(progress);
    }

    public static void removeAdrenalineBossBar(UUID playerId) {
        if (playerId == null) return;
        ServerBossEvent bar = ADRENALINE_BOSS_BARS.remove(playerId);
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    public static int extendAdrenalineDuration(ServerPlayer player, double addSeconds, double maxExtensionSeconds) {
        if (player == null || addSeconds <= 0.0 || maxExtensionSeconds <= 0.0) return 0;
        AdrenalineState state = ACTIVE_ADRENALINE.get(player.getUUID());
        if (state == null) return 0;
        int maxExtTicks = (int) Math.round(maxExtensionSeconds * 20.0);
        int remainingCap = maxExtTicks - state.extendedTicks;
        if (remainingCap <= 0) return 0;
        int addTicks = Math.min(remainingCap, (int) Math.round(addSeconds * 20.0));
        if (addTicks <= 0) return 0;
        state.remainingTicks += addTicks;
        state.extendedTicks += addTicks;
        if (state.remainingTicks > state.totalTicks) {
            state.totalTicks = state.remainingTicks;
        }
        applyAdrenalineStatusIcon(player, state.remainingTicks);
        updateAdrenalineBossBar(player, state);
        saveAdrenalineToNbt(player, state);
        syncHud(player);
        if (state.extendedTicks >= maxExtTicks) {
            AdvancementHelper.grant(player, AdvancementHelper.ADRENALINE_MAX_EXTENSION);
        }
        return addTicks;
    }

    public static boolean isAdrenalineActive(UUID playerId) {
        return playerId != null && ACTIVE_ADRENALINE.containsKey(playerId);
    }

    @Nullable
    public static AdrenalineState getAdrenalineState(UUID playerId) {
        return playerId != null ? ACTIVE_ADRENALINE.get(playerId) : null;
    }

    public static void startAdrenaline(ServerPlayer player, Map<String, Double> multipliers, int durationTicks) {
        if (player == null || durationTicks <= 0) return;
        clearAdrenalineExhaustion(player);
        Map<String, Double> copy = multipliers != null ? new HashMap<>(multipliers) : new HashMap<>();
        ACTIVE_ADRENALINE.put(player.getUUID(), new AdrenalineState(copy, durationTicks));

        ACTIVE_DIVINE.remove(player.getUUID());
        player.getPersistentData().remove(NBT_ROOT);
        player.removeEffect(AddonEffects.DIVINE_POWER.get());
        AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), copy));

        saveAdrenalineToNbt(player, ACTIVE_ADRENALINE.get(player.getUUID()));
        applyAdrenalineAttributes(player);
        applyAdrenalineStatusIcon(player, durationTicks);
        updateAdrenalineBossBar(player, ACTIVE_ADRENALINE.get(player.getUUID()));
        AdvancementHelper.grant(player, AdvancementHelper.ADRENALINE_MODE);
        incrementStat(player, NBT_STAT_ADRENALINE_TRIGGERS);
        syncHud(player);
    }

    public static void saveAdrenalineToNbt(ServerPlayer player, @Nullable AdrenalineState state) {
        if (player == null) return;
        if (state == null || state.remainingTicks <= 0) {
            player.getPersistentData().remove(NBT_ADRENALINE_ROOT);
            return;
        }
        CompoundTag root = new CompoundTag();
        root.putInt(NBT_TICKS_LEFT, state.remainingTicks);
        root.putInt("total_ticks", state.totalTicks);
        root.putInt("extended_ticks", state.extendedTicks);
        CompoundTag statsTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : state.multipliers.entrySet()) {
            statsTag.putDouble(entry.getKey(), entry.getValue());
        }
        root.put(NBT_STATS, statsTag);
        player.getPersistentData().put(NBT_ADRENALINE_ROOT, root);
    }

    @Nullable
    public static AdrenalineState loadAdrenalineFromNbt(ServerPlayer player) {
        if (player == null) return null;
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(NBT_ADRENALINE_ROOT)) return null;

        CompoundTag root = persistent.getCompound(NBT_ADRENALINE_ROOT);
        int ticksLeft = root.getInt(NBT_TICKS_LEFT);
        if (ticksLeft <= 0) {
            persistent.remove(NBT_ADRENALINE_ROOT);
            return null;
        }
        Map<String, Double> multipliers = new HashMap<>();
        CompoundTag statsTag = root.getCompound(NBT_STATS);
        for (String key : statsTag.getAllKeys()) {
            multipliers.put(key, statsTag.getDouble(key));
        }
        int savedTotal = root.contains("total_ticks") ? root.getInt("total_ticks") : ticksLeft;
        AdrenalineState state = new AdrenalineState(multipliers, Math.max(ticksLeft, savedTotal));
        state.remainingTicks = ticksLeft;
        state.extendedTicks = Math.max(0, root.getInt("extended_ticks"));
        ACTIVE_ADRENALINE.put(player.getUUID(), state);
        applyAdrenalineAttributes(player);
        applyAdrenalineStatusIcon(player, ticksLeft);
        updateAdrenalineBossBar(player, state);
        AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), multipliers));
        return state;
    }

    public static void clearAdrenaline(ServerPlayer player) {
        if (player == null) return;
        player.getPersistentData().remove(NBT_ADRENALINE_ROOT);
        removeAdrenalineBossBar(player.getUUID());
        if (ACTIVE_ADRENALINE.remove(player.getUUID()) != null) {
            removeAdrenalineAttributes(player);
            player.removeEffect(AddonEffects.ADRENALINE_MODE.get());
            AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), Collections.emptyMap()));
        } else {
            removeAdrenalineAttributes(player);
            player.removeEffect(AddonEffects.ADRENALINE_MODE.get());
        }
    }
    private static void applyAdrenalineAttributes(ServerPlayer player) {
        removeAdrenalineAttributes(player);
        double atkBonus = AddonConfig.ADRENALINE_ATTACK_SPEED_BONUS.get();
        if (atkBonus > 0.0) {
            AttributeInstance atk = player.getAttribute(Attributes.ATTACK_SPEED);
            if (atk != null) {
                atk.addTransientModifier(new AttributeModifier(
                        ADRENALINE_ATK_SPEED_UUID,
                        "dmz_adrenaline_attack_speed",
                        atkBonus,
                        AttributeModifier.Operation.MULTIPLY_TOTAL
                ));
            }
        }
        double moveBonus = AddonConfig.ADRENALINE_MOVEMENT_SPEED_BONUS.get();
        if (moveBonus > 0.0) {
            AttributeInstance move = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (move != null) {
                move.addTransientModifier(new AttributeModifier(
                        ADRENALINE_MOVE_SPEED_UUID,
                        "dmz_adrenaline_movement_speed",
                        moveBonus,
                        AttributeModifier.Operation.MULTIPLY_TOTAL
                ));
            }
        }
    }

    private static void removeAdrenalineAttributes(ServerPlayer player) {
        AttributeInstance atk = player.getAttribute(Attributes.ATTACK_SPEED);
        if (atk != null && atk.getModifier(ADRENALINE_ATK_SPEED_UUID) != null) {
            atk.removeModifier(ADRENALINE_ATK_SPEED_UUID);
        }
        AttributeInstance move = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (move != null && move.getModifier(ADRENALINE_MOVE_SPEED_UUID) != null) {
            move.removeModifier(ADRENALINE_MOVE_SPEED_UUID);
        }
    }

    private static void applyAdrenalineStatusIcon(ServerPlayer player, int durationTicks) {
        if (player == null || durationTicks <= 0) return;
        player.addEffect(new MobEffectInstance(
                AddonEffects.ADRENALINE_MODE.get(),
                durationTicks,
                0,
                false,
                false,
                true
        ));
    }

    public static void unloadPlayer(ServerPlayer player) {
        if (player == null) return;
        UUID id = player.getUUID();
        LAST_HUD_SNAPSHOT.remove(id);
        ADRENALINE_COOLDOWN_UNTIL.remove(id);
        ADRENALINE_EXHAUSTION_UNTIL.remove(id);
        clearFlicker(id);
        clearEyeFade(id);

        RetainedDivineState divine = ACTIVE_DIVINE.remove(id);
        if (divine != null) {
            syncNbtTimer(player, divine);
        }

        removeAdrenalineBossBar(id);
        AdrenalineState adr = ACTIVE_ADRENALINE.remove(id);
        if (adr != null) {
            saveAdrenalineToNbt(player, adr);
        }
    }

    public static void reapplyOnClone(ServerPlayer newPlayer) {
        if (newPlayer == null) return;
        UUID id = newPlayer.getUUID();
        AdrenalineState adr = ACTIVE_ADRENALINE.get(id);
        if (adr != null) {
            applyAdrenalineAttributes(newPlayer);
            applyAdrenalineStatusIcon(newPlayer, adr.remainingTicks);
            updateAdrenalineBossBar(newPlayer, adr);
            AddonNetwork.sendToPlayerAndTracking(newPlayer, new SyncAbsorbedGodKiS2C(id, adr.multipliers));
            return;
        }
        RetainedDivineState divine = ACTIVE_DIVINE.get(id);
        if (divine != null) {
            applyDivineStatusIcon(newPlayer, divine.remainingTicks);
            AddonNetwork.sendToPlayerAndTracking(newPlayer, new SyncAbsorbedGodKiS2C(id, divine.multipliers));
        }
    }

    public static void syncStateToViewer(ServerPlayer target, ServerPlayer viewer) {
        if (target == null || viewer == null) return;
        UUID id = target.getUUID();
        AdrenalineState adr = ACTIVE_ADRENALINE.get(id);
        if (adr != null) {
            AddonNetwork.sendToPlayer(viewer, new SyncAbsorbedGodKiS2C(id, adr.multipliers));
            return;
        }
        RetainedDivineState divine = ACTIVE_DIVINE.get(id);
        if (divine != null) {
            AddonNetwork.sendToPlayer(viewer, new SyncAbsorbedGodKiS2C(id, divine.multipliers));
        }
    }

    private static void incrementStat(ServerPlayer player, String key) {
        if (player == null) return;
        CompoundTag data = player.getPersistentData();
        data.putInt(key, data.getInt(key) + 1);
    }

    public static void recordLethalSave(ServerPlayer player) {
        incrementStat(player, NBT_STAT_LETHAL_SAVES);
    }

    public static void recordAdrenalineKill(ServerPlayer player) {
        incrementStat(player, NBT_STAT_ADRENALINE_KILLS);
    }

    public static int getStatAbsorptions(ServerPlayer player) {
        return player != null ? player.getPersistentData().getInt(NBT_STAT_ABSORPTIONS) : 0;
    }

    public static int getStatAdrenalineTriggers(ServerPlayer player) {
        return player != null ? player.getPersistentData().getInt(NBT_STAT_ADRENALINE_TRIGGERS) : 0;
    }

    public static int getStatLethalSaves(ServerPlayer player) {
        return player != null ? player.getPersistentData().getInt(NBT_STAT_LETHAL_SAVES) : 0;
    }

    public static int getStatAdrenalineKills(ServerPlayer player) {
        return player != null ? player.getPersistentData().getInt(NBT_STAT_ADRENALINE_KILLS) : 0;
    }

    public static void clearPlayerStates(ServerPlayer player) {
        if (player == null) return;
        UUID id = player.getUUID();
        ACTIVE_DIVINE.remove(id);
        FLICKER_STATES.remove(id);
        EYE_FADE_STATES.remove(id);
        player.getPersistentData().remove(NBT_ROOT);
        player.getPersistentData().remove(NBT_ADRENALINE_ROOT);
        player.removeEffect(AddonEffects.DIVINE_POWER.get());
        clearAdrenaline(player);
        AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(id, Collections.emptyMap()));
    }

    private static final java.util.Set<UUID> SYNCING_HUD = java.util.Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Map<UUID, String> LAST_HUD_SNAPSHOT = new ConcurrentHashMap<>();

    public static void syncHud(ServerPlayer player) {
        if (player == null || player.connection == null) return;
        UUID id = player.getUUID();
        if (!SYNCING_HUD.add(id)) return;
        try {
            StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
            String raceName = (data != null && data.getCharacter() != null) ? data.getCharacter().getRaceName() : null;
            boolean hasCreatedCharacter = raceName != null && !raceName.isEmpty() && !"none".equalsIgnoreCase(raceName);
            if (!hasCreatedCharacter) {
                String emptySnap = "0.0|0|1800|0|0|false|false|false";
                if (!emptySnap.equals(LAST_HUD_SNAPSHOT.put(id, emptySnap))) {
                    AddonNetwork.sendToPlayer(player, new SyncHudStateS2C(0.0, 0, 1800, 0, 0, false, false, false));
                }
                return;
            }
            boolean isSaiyan = "saiyan".equalsIgnoreCase(raceName);
            if (!isSaiyan) {
                clearPlayerStates(player);
            }

            double mastery = getDivineMastery(player);
            AdrenalineState adr = ACTIVE_ADRENALINE.get(id);
            int adrTicks = adr != null ? adr.remainingTicks : 0;
            int defaultAdrTotal = Math.max(20, (int) Math.round(AddonConfig.ADRENALINE_DURATION_SECONDS.get() * 20.0));
            int adrTotalTicks = adr != null ? Math.max(20, adr.totalTicks) : defaultAdrTotal;
            int cdSec = getAdrenalineCooldownRemainingSeconds(player);
            int exhSec = (getAdrenalineExhaustionRemainingTicks(player) + 19) / 20;
            boolean divinePower = ACTIVE_DIVINE.containsKey(id);

            boolean visible = isSaiyan && adrTicks > 0;
            String snap = String.format(Locale.ROOT, "%.1f|%d|%d|%d|%d|%b|%b|%b", mastery, adrTicks, adrTotalTicks, cdSec, exhSec, divinePower, visible, isSaiyan);
            if (!snap.equals(LAST_HUD_SNAPSHOT.put(id, snap))) {
                AddonNetwork.sendToPlayer(player, new SyncHudStateS2C(mastery, adrTicks, adrTotalTicks, cdSec, exhSec, divinePower, visible, isSaiyan));
            }
        } finally {
            SYNCING_HUD.remove(id);
        }
    }

    private static boolean isSsjMasteredWithDivinePower(@Nullable StatsData data, boolean hasDivinePower) {
        if (!hasDivinePower || data == null || data.getCharacter() == null) return false;
        if (!data.getCharacter().hasActiveForm()) return false;
        String group = data.getCharacter().getActiveFormGroup();
        String form = data.getCharacter().getActiveForm();
        if (!AddonConfig.TARGET_FORM_GROUP.get().equalsIgnoreCase(group)) {
            return false;
        }
        if (form == null) return false;
        return AddonConfig.TARGET_FORM_NAME.get().equalsIgnoreCase(form)
                || HybridFormHelper.MASTERED_DIVINE_OUTLINE.equalsIgnoreCase(form)
                || HybridFormHelper.isDivineOutlineFadeForm(form)
                || form.startsWith(HybridFormHelper.EYE_FADE_DIVINE_PREFIX);
    }

    public static void clearAll() {
        ACTIVE_ADRENALINE.clear();
        ADRENALINE_COOLDOWN_UNTIL.clear();
        ADRENALINE_EXHAUSTION_UNTIL.clear();
        for (ServerBossEvent bar : ADRENALINE_BOSS_BARS.values()) { bar.removeAllPlayers(); }
        ADRENALINE_BOSS_BARS.clear();
        ACTIVE_DIVINE.clear();
        FLICKER_STATES.clear();
        EYE_FADE_STATES.clear();
        STATS_OWNER_CACHE.clear();
        SYNCING_HUD.clear();
        LAST_HUD_SNAPSHOT.clear();
    }
}
