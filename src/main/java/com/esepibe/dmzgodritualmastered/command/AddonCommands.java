package com.esepibe.dmzgodritualmastered.command;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.util.GodRitualHelper;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import com.esepibe.dmzgodritualmastered.data.HybridFormHelper;
import com.esepibe.dmzgodritualmastered.event.AddonEvents;
import com.esepibe.dmzgodritualmastered.sound.AddonSounds;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class AddonCommands {
    private static final String[] FALLBACK_STATS = {"STR", "SKP", "RES", "DEF", "STM", "VIT", "PWR", "ENE", "SPEED"};

    private AddonCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("dmzgod")
                        .then(Commands.literal("status")
                                .executes(ctx -> showStatus(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> showStatus(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("stats")
                                .executes(ctx -> showStats(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> showStats(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("mastery")
                                .executes(ctx -> showStatus(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.literal("set")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .then(Commands.argument("percent", DoubleArgumentType.doubleArg(0.0, 100.0))
                                                        .executes(ctx -> setMastery(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                DoubleArgumentType.getDouble(ctx, "percent")
                                                        )))))
                                .then(Commands.literal("add")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(-100.0, 100.0))
                                                        .executes(ctx -> addMastery(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                DoubleArgumentType.getDouble(ctx, "amount")
                                                        ))))))
                        .then(Commands.literal("music")
                                .then(Commands.literal("play")
                                        .executes(ctx -> playMusic(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .requires(src -> src.hasPermission(2))
                                                .executes(ctx -> playMusic(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                                .then(Commands.literal("stop")
                                        .executes(ctx -> stopMusic(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .requires(src -> src.hasPermission(2))
                                                .executes(ctx -> stopMusic(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                                .then(Commands.literal("mute")
                                        .executes(ctx -> toggleMusicMute(ctx.getSource(), ctx.getSource().getPlayerOrException()))))
                        .then(Commands.literal("cooldown")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("clear")
                                        .executes(ctx -> clearCooldown(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> clearCooldown(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))))
                        .then(Commands.literal("test")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("flicker")
                                        .executes(ctx -> forceFlicker(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> forceFlicker(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                                .then(Commands.literal("divine")
                                        .executes(ctx -> forceDivine(
                                                ctx.getSource(),
                                                ctx.getSource().getPlayerOrException(),
                                                AddonConfig.DIVINE_POWER_DURATION_MINUTES.get()
                                        ))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> forceDivine(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        AddonConfig.DIVINE_POWER_DURATION_MINUTES.get()
                                                ))
                                                .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.1, 120.0))
                                                        .executes(ctx -> forceDivine(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                DoubleArgumentType.getDouble(ctx, "minutes")
                                                        )))))
                                .then(Commands.literal("adrenaline")
                                        .executes(ctx -> forceAdrenaline(
                                                ctx.getSource(),
                                                ctx.getSource().getPlayerOrException(),
                                                AddonConfig.ADRENALINE_DURATION_SECONDS.get()
                                        ))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> forceAdrenaline(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        AddonConfig.ADRENALINE_DURATION_SECONDS.get()
                                                ))
                                                .then(Commands.argument("seconds", DoubleArgumentType.doubleArg(5.0, 600.0))
                                                        .executes(ctx -> forceAdrenaline(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                DoubleArgumentType.getDouble(ctx, "seconds")
                                                        )))))
                                .then(Commands.literal("burnout")
                                        .executes(ctx -> forceBurnout(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> forceBurnout(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                                .then(Commands.literal("clear")
                                        .executes(ctx -> clearDivine(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> clearDivine(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))))
        );
    }

    private static String formatTicks(int ticks) {
        int totalSec = Math.max(0, ticks / 20);
        int min = totalSec / 60;
        int sec = totalSec % 60;
        return String.format(Locale.US, "%02d:%02d", min, sec);
    }

    private static int showStatus(CommandSourceStack source, ServerPlayer target) {
        double mastery = GodKiRetentionTracker.getDivineMastery(target);
        double chance = GodKiRetentionTracker.getEffectiveAbsorbChance(target);
        GodKiRetentionTracker.AdrenalineState adr = GodKiRetentionTracker.getAdrenalineState(target.getUUID());
        GodKiRetentionTracker.RetainedDivineState divine = GodKiRetentionTracker.getRetainedDivineState(target.getUUID());

        Component stateComp;
        if (adr != null) {
            stateComp = Component.translatable("command.dmzgodritualmastered.state.adrenaline", formatTicks(adr.remainingTicks));
        } else if (divine != null) {
            stateComp = Component.translatable("command.dmzgodritualmastered.state.divine", formatTicks(divine.remainingTicks));
        } else {
            stateComp = Component.translatable("command.dmzgodritualmastered.state.none");
        }

        int cdSec = GodKiRetentionTracker.getAdrenalineCooldownRemainingSeconds(target);
        Component readyComp;
        if (cdSec > 0) {
            readyComp = Component.translatable("command.dmzgodritualmastered.adrenaline_cooldown", formatTicks(cdSec * 20));
        } else if (mastery >= 100.0) {
            readyComp = Component.translatable("command.dmzgodritualmastered.adrenaline_ready");
        } else {
            readyComp = Component.empty();
        }

        source.sendSuccess(() -> Component.translatable(
                "command.dmzgodritualmastered.status",
                target.getGameProfile().getName(),
                String.format(Locale.US, "%.1f", mastery),
                String.format(Locale.US, "%.1f", chance),
                stateComp,
                readyComp
        ), false);
        StatsData statusData = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
        if (statusData != null) {
            String detail = String.format(
                    Locale.US,
                    "§7[DMZ] §fHP: §a%.0f/%.0f §8| §fKi: §b%.0f/%.0f §8| §fRelease: §e%d%% §8| §fUmbral: §c%.0f%% §8| §fFullRestore: %s",
                    target.getHealth(),
                    target.getMaxHealth(),
                    statusData.getResources().getCurrentEnergy(),
                    statusData.getMaxEnergy(),
                    statusData.getResources().getPowerRelease(),
                    AddonConfig.ADRENALINE_HEALTH_THRESHOLD_PERCENT.get(),
                    AddonConfig.ADRENALINE_FULL_RESTORE.get() ? "§aON" : "§cOFF"
            );
            int exhTicks = GodKiRetentionTracker.getAdrenalineExhaustionRemainingTicks(target);
            if (exhTicks > 0) {
                detail += " §8| §fAgotamiento: §c" + formatTicks(exhTicks);
            }
            String finalDetail = detail;
            source.sendSuccess(() -> Component.literal(finalDetail), false);
        }
        return 1;
    }

    private static int showStats(CommandSourceStack source, ServerPlayer target) {
        int absorptions = GodKiRetentionTracker.getStatAbsorptions(target);
        int triggers = GodKiRetentionTracker.getStatAdrenalineTriggers(target);
        int saves = GodKiRetentionTracker.getStatLethalSaves(target);
        int kills = GodKiRetentionTracker.getStatAdrenalineKills(target);
        source.sendSuccess(() -> Component.translatable(
                "command.dmzgodritualmastered.stats",
                target.getGameProfile().getName(),
                absorptions,
                triggers,
                saves,
                kills
        ), false);
        return 1;
    }

    private static int playMusic(CommandSourceStack source, ServerPlayer target) {
        if (source.hasPermission(2)) {
            AddonSounds.playHeroMusic(target);
        } else {
            AddonSounds.playHeroMusicSelf(target);
        }
        source.sendSuccess(() -> Component.translatable(
                "command.dmzgodritualmastered.music_play",
                target.getGameProfile().getName()
        ), false);
        return 1;
    }

    private static int stopMusic(CommandSourceStack source, ServerPlayer target) {
        AddonSounds.stopHeroMusic(target);
        source.sendSuccess(() -> Component.translatable(
                "command.dmzgodritualmastered.music_stop",
                target.getGameProfile().getName()
        ), false);
        return 1;
    }

    private static int toggleMusicMute(CommandSourceStack source, ServerPlayer target) {
        boolean muted = AddonSounds.toggleHeroMusicMute(target);
        source.sendSuccess(() -> Component.translatable(
                muted ? "command.dmzgodritualmastered.music_muted" : "command.dmzgodritualmastered.music_unmuted"
        ), false);
        return 1;
    }

    private static int clearCooldown(CommandSourceStack source, ServerPlayer target) {
        GodKiRetentionTracker.clearAdrenalineCooldown(target);
        source.sendSuccess(() -> Component.translatable(
                "command.dmzgodritualmastered.cooldown_cleared",
                target.getGameProfile().getName()
        ), true);
        return 1;
    }

    private static int setMastery(CommandSourceStack source, ServerPlayer target, double percent) {
        GodKiRetentionTracker.setDivineMastery(target, percent);
        double updated = GodKiRetentionTracker.getDivineMastery(target);
        double chance = GodKiRetentionTracker.getEffectiveAbsorbChance(target);
        source.sendSuccess(() -> Component.translatable(
                "command.dmzgodritualmastered.mastery_set",
                target.getGameProfile().getName(),
                String.format(Locale.US, "%.1f", updated),
                String.format(Locale.US, "%.1f", chance)
        ), true);
        return 1;
    }

    private static int addMastery(CommandSourceStack source, ServerPlayer target, double amount) {
        double current = GodKiRetentionTracker.getDivineMastery(target);
        GodKiRetentionTracker.setDivineMastery(target, current + amount);
        double updated = GodKiRetentionTracker.getDivineMastery(target);
        double chance = GodKiRetentionTracker.getEffectiveAbsorbChance(target);
        source.sendSuccess(() -> Component.translatable(
                "command.dmzgodritualmastered.mastery_add",
                target.getGameProfile().getName(),
                String.format(Locale.US, "%.1f", updated),
                String.format(Locale.US, "%.1f", chance)
        ), true);
        return 1;
    }

    private static int forceFlicker(CommandSourceStack source, ServerPlayer target) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
        if (data == null || !GodRitualHelper.isActiveForm(data)) {
            source.sendFailure(Component.literal("El jugador debe tener el ritual de SSJ God activo para forzar los últimos segundos."));
            return 0;
        }
        int flickerTicks = Math.max(40, (int) Math.round(AddonConfig.FLICKER_WINDOW_SECONDS.get() * 20.0));
        data.getStatus().setGodRitualTicks(flickerTicks);
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(target), target);
        source.sendSuccess(
                () -> Component.translatable("command.dmzgodritualmastered.ritual_adjusted", target.getGameProfile().getName(), (flickerTicks / 20)),
                true
        );
        return 1;
    }

    private static int forceDivine(CommandSourceStack source, ServerPlayer target, double minutes) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
        if (data == null) {
            source.sendFailure(Component.literal("No se pudo leer StatsData del jugador."));
            return 0;
        }

        String targetGroup = AddonConfig.TARGET_FORM_GROUP.get();
        String baseTargetForm = AddonConfig.TARGET_FORM_NAME.get();
        FormConfig groupConfig = ConfigManager.getFormGroup(GodRitualHelper.RACE, targetGroup);
        if (groupConfig == null || groupConfig.getForm(baseTargetForm) == null) {
            source.sendFailure(Component.literal("No se encontró la forma destino configurada (" + targetGroup + ":" + baseTargetForm + ")."));
            return 0;
        }

        Map<String, Double> multipliers = GodKiRetentionTracker.captureSsjGodMultipliers(data);
        if (multipliers.isEmpty()) {
            multipliers = new HashMap<>();
            double fallbackVal = AddonConfig.MULTIPLIER_OVERRIDE.get() > 0.0
                    ? AddonConfig.MULTIPLIER_OVERRIDE.get()
                    : 5.0;
            for (String stat : FALLBACK_STATS) {
                multipliers.put(stat, fallbackVal);
            }
        }

        GodKiRetentionTracker.clearFlicker(target.getUUID());
        GodKiRetentionTracker.clearEyeFade(target.getUUID());

        var character = data.getCharacter();
        if (!character.getFormsUsedBefore().getFormGroup(targetGroup).contains(baseTargetForm)) {
            character.getFormsUsedBefore().putForm(targetGroup, baseTargetForm);
        }

        float[] resourceSnapshot = data.snapshotMultiplierResources();
        character.clearPreviousFormRecord();
        character.setActiveForm(targetGroup, HybridFormHelper.MASTERED_DIVINE_OUTLINE);
        data.restoreMultiplierGains(target, resourceSnapshot);

        if (!target.hasEffect(MainEffects.TRANSFORMED.get())) {
            target.addEffect(new MobEffectInstance(MainEffects.TRANSFORMED.get(), -1, 0, false, false, true));
        }

        int durationTicks = Math.max(20, (int) Math.round(minutes * 1200.0));
        GodKiRetentionTracker.bindStatsOwner(data, target);
        GodKiRetentionTracker.activateServer(target, multipliers, durationTicks);
        target.refreshDimensions();
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(target), target);

        String msg = String.format(
                Locale.US,
                "Poder Divino Absorbido activado en %s por %.1f min.",
                target.getGameProfile().getName(),
                minutes
        );
        source.sendSuccess(() -> Component.literal(msg), true);
        return 1;
    }

    private static int forceAdrenaline(CommandSourceStack source, ServerPlayer target, double seconds) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
        if (data == null) {
            source.sendFailure(Component.literal("No se pudo leer StatsData del jugador."));
            return 0;
        }
        Map<String, Double> multipliers = GodKiRetentionTracker.captureSsjGodMultipliers(data);
        if (multipliers.isEmpty()) {
            multipliers = new HashMap<>();
            double fallbackVal = AddonConfig.MULTIPLIER_OVERRIDE.get() > 0.0
                    ? AddonConfig.MULTIPLIER_OVERRIDE.get()
                    : 5.0;
            for (String stat : FALLBACK_STATS) {
                multipliers.put(stat, fallbackVal);
            }
        }
        if (!target.hasEffect(MainEffects.TRANSFORMED.get())) {
            target.addEffect(new MobEffectInstance(MainEffects.TRANSFORMED.get(), -1, 0, false, false, true));
        }
        boolean ok = AddonEvents.triggerAdrenalineMode(target, data, multipliers, seconds);
        if (!ok) {
            source.sendFailure(Component.translatable("command.dmzgodritualmastered.adrenaline_failed"));
            return 0;
        }
        String msg = String.format(
                Locale.US,
                "Modo Adrenalina activado en %s por %.0fs.",
                target.getGameProfile().getName(),
                seconds
        );
        source.sendSuccess(() -> Component.literal(msg), true);
        return 1;
    }

    private static int forceBurnout(CommandSourceStack source, ServerPlayer target) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
        if (data == null) {
            source.sendFailure(Component.literal("No se pudo leer StatsData del jugador."));
            return 0;
        }
        AddonEvents.triggerBurnoutNow(target, data);
        source.sendSuccess(
                () -> Component.translatable("command.dmzgodritualmastered.burnout_applied", target.getGameProfile().getName()),
                true
        );
        return 1;
    }

    private static int clearDivine(CommandSourceStack source, ServerPlayer target) {
        GodKiRetentionTracker.clearServer(target);
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
        if (data != null && GodKiRetentionTracker.isTargetFormActive(data)) {
            data.getCharacter().setActiveForm(AddonConfig.TARGET_FORM_GROUP.get(), AddonConfig.TARGET_FORM_NAME.get());
            target.refreshDimensions();
            NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(target), target);
        }
        source.sendSuccess(
                () -> Component.literal("Estado de Poder Divino limpiado para " + target.getGameProfile().getName() + "."),
                true
        );
        return 1;
    }
}
