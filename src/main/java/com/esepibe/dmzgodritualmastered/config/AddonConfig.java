package com.esepibe.dmzgodritualmastered.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AddonConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLE_DIVINE_MASTERY;
    public static final ForgeConfigSpec.BooleanValue KEEP_MASTERY_ON_DEATH;
    public static final ForgeConfigSpec.BooleanValue SHOW_MASTERY_ON_EXPIRE;
    public static final ForgeConfigSpec.DoubleValue ABSORB_CHANCE_PERCENT;
    public static final ForgeConfigSpec.DoubleValue MAX_ABSORB_CHANCE_PERCENT;
    public static final ForgeConfigSpec.DoubleValue MASTERY_GAIN_PER_FULL_BUFF_PERCENT;
    public static final ForgeConfigSpec.DoubleValue MASTERY_GAIN_ON_HIT_PERCENT;
    public static final ForgeConfigSpec.DoubleValue MASTERY_GAIN_ON_DAMAGED_PERCENT;
    public static final ForgeConfigSpec.DoubleValue DIVINE_POWER_DURATION_MINUTES;
    public static final ForgeConfigSpec.DoubleValue DIVINE_OUTLINE_FADE_SECONDS;
    public static final ForgeConfigSpec.DoubleValue FLICKER_WINDOW_SECONDS;
    public static final ForgeConfigSpec.DoubleValue EYE_FADE_DURATION_SECONDS;
    public static final ForgeConfigSpec.BooleanValue SUBTLE_PARTICLES;
    public static final ForgeConfigSpec.BooleanValue AMBIENT_DIVINE_EMBERS;
    public static final ForgeConfigSpec.DoubleValue AMBIENT_EMBER_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.BooleanValue SHOW_DIVINE_STATUS_ICON;
    public static final ForgeConfigSpec.BooleanValue DETRANSFORM_RISING_SOUND;
    public static final ForgeConfigSpec.BooleanValue DIVINE_EXPIRE_SOUND;
    public static final ForgeConfigSpec.DoubleValue MIN_DETRANSFORM_VOLUME;
    public static final ForgeConfigSpec.DoubleValue MAX_DETRANSFORM_VOLUME;
    public static final ForgeConfigSpec.ConfigValue<String> DIVINE_OUTLINE_PRIMARY_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> DIVINE_OUTLINE_SECONDARY_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> TARGET_FORM_GROUP;
    public static final ForgeConfigSpec.ConfigValue<String> TARGET_FORM_NAME;
    public static final ForgeConfigSpec.DoubleValue MULTIPLIER_OVERRIDE;
    public static final ForgeConfigSpec.BooleanValue SEND_CHAT_MESSAGES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_ADRENALINE_MODE;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_CHANCE_PERCENT;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_HEALTH_THRESHOLD_PERCENT;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_DURATION_SECONDS;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_ATTACK_SPEED_BONUS;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_MOVEMENT_SPEED_BONUS;
    public static final ForgeConfigSpec.BooleanValue PLAY_HERO_MUSIC_ON_ADVANCEMENT;
    public static final ForgeConfigSpec.BooleanValue PLAY_HERO_MUSIC_ON_ADRENALINE;
    public static final ForgeConfigSpec.BooleanValue ADRENALINE_REQUIRE_COMBAT_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_KNOCKBACK_RADIUS;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_KNOCKBACK_STRENGTH;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_RESISTANCE_SECONDS;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.BooleanValue SHARE_HERO_MUSIC_NEARBY;
    public static final ForgeConfigSpec.DoubleValue HERO_MUSIC_SHARE_RADIUS;
    public static final ForgeConfigSpec.BooleanValue ADRENALINE_SAVE_FROM_DEATH;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_SAVED_HEALTH;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_KILL_EXTENSION_SECONDS;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_MAX_EXTENSION_SECONDS;
    public static final ForgeConfigSpec.BooleanValue SHOW_ADRENALINE_BOSS_BAR;
    public static final ForgeConfigSpec.BooleanValue ADRENALINE_FINAL_FLICKER;
    public static final ForgeConfigSpec.DoubleValue ADRENALINE_EXHAUSTION_SECONDS;
    public static final ForgeConfigSpec.BooleanValue ADRENALINE_SECOND_WIND;
    public static final ForgeConfigSpec.BooleanValue ADRENALINE_MOVEMENT_TRAIL;
    public static final ForgeConfigSpec.BooleanValue CLIENT_ADRENALINE_VIGNETTE;
    public static final ForgeConfigSpec.BooleanValue CLIENT_ADRENALINE_CAMERA_FX;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("god_ritual_retention");

        ENABLE_DIVINE_MASTERY = builder
                .comment("Activar el sistema de Maestria Divina (memoria corporal): sube la probabilidad de absorber el poder divino segun el tiempo mantenido.")
                .define("enableDivineMastery", true);

        KEEP_MASTERY_ON_DEATH = builder
                .comment("Conservar el porcentaje de Maestria Divina acumulada cuando el jugador muere.")
                .define("keepMasteryOnDeath", true);

        SHOW_MASTERY_ON_EXPIRE = builder
                .comment("Mostrar tu porcentaje actual de Maestria Divina y probabilidad real cuando se agota el buff de Poder Divino Absorbido.")
                .define("showMasteryOnExpire", true);

        ABSORB_CHANCE_PERCENT = builder
                .comment("Probabilidad base (0.0 a 100.0) de absorber el poder divino del ritual con 0% de maestria divina (por defecto: 12.0%).")
                .defineInRange("absorbChancePercent", 12.0, 0.0, 100.0);

        MAX_ABSORB_CHANCE_PERCENT = builder
                .comment("Probabilidad maxima (0.0 a 100.0) de absorber el poder divino al alcanzar 100% de maestria divina (por defecto: 45.0%).")
                .defineInRange("maxAbsorbChancePercent", 45.0, 0.0, 100.0);

        MASTERY_GAIN_PER_FULL_BUFF_PERCENT = builder
                .comment("Porcentaje de maestria divina que gana tu cuerpo por mantener encendido un buff completo de Poder Divino Absorbido (20.0 = 5 buffs completos para llegar a 100%).")
                .defineInRange("masteryGainPerFullBuffPercent", 20.0, 0.0, 100.0);

        MASTERY_GAIN_ON_HIT_PERCENT = builder
                .comment("Porcentaje de maestria divina ganado al golpear a un objetivo mientras tienes el Poder Divino Absorbido activo (por defecto: 0.7%).")
                .defineInRange("masteryGainOnHitPercent", 0.7, 0.0, 100.0);

        MASTERY_GAIN_ON_DAMAGED_PERCENT = builder
                .comment("Porcentaje de maestria divina ganado al recibir daño mientras tienes el Poder Divino Absorbido activo (por defecto: 0.7%).")
                .defineInRange("masteryGainOnDamagedPercent", 0.7, 0.0, 100.0);

        DIVINE_POWER_DURATION_MINUTES = builder
                .comment("Duracion en minutos que se mantiene el poder divino en SSJ Dominado tras terminar el ritual (5.0 = 5 minutos).")
                .defineInRange("divinePowerDurationMinutes", 5.0, 0.05, 1440.0);

        DIVINE_OUTLINE_FADE_SECONDS = builder
                .comment("Segundos finales del poder divino absorbido en los que el outline dorado con rojo se va apagando poco a poco (12.0 = 12 segundos).")
                .defineInRange("divineOutlineFadeSeconds", 12.0, 0.0, 120.0);

        FLICKER_WINDOW_SECONDS = builder
                .comment("Segundos finales del ritual en los que ocurre el cambio repentino entre SSJ God y SSJ hasta llegar a 0 (30.0 = 30 segundos).")
                .defineInRange("flickerWindowSeconds", 30.0, 0.0, 180.0);

        EYE_FADE_DURATION_SECONDS = builder
                .comment("Segundos que tarda el apagado lento del outline (si no absorbe) o su encendido gradual con fuego en el pecho (si absorbe).")
                .defineInRange("eyeFadeDurationSeconds", 2.4, 0.0, 30.0);

        SUBTLE_PARTICLES = builder
                .comment("Emitir efectos de particulas al destransformarse a Super Saiyajin (incluye fuego en el pecho al absorber).")
                .define("subtleParticles", true);

        AMBIENT_DIVINE_EMBERS = builder
                .comment("Soltar brasas y chispas sutiles doradas y carmesi mientras dura el Poder Divino Absorbido.")
                .define("ambientDivineEmbers", true);

        AMBIENT_EMBER_INTERVAL_SECONDS = builder
                .comment("Cada cuantos segundos aparecen las brasas ambientales durante el Poder Divino Absorbido (1.5 = cada segundo y medio).")
                .defineInRange("ambientEmberIntervalSeconds", 1.5, 0.25, 30.0);

        SHOW_DIVINE_STATUS_ICON = builder
                .comment("Mostrar el icono de estado en pantalla con el temporizador de 5 minutos cuando se absorbe el poder divino.")
                .define("showDivineStatusIcon", true);

        DETRANSFORM_RISING_SOUND = builder
                .comment("Reproducir el sonido de destransformacion empezando muy bajo y subiendo poco a poco de volumen.")
                .define("detransformRisingSound", true);

        DIVINE_EXPIRE_SOUND = builder
                .comment("Reproducir un sonido suave de energia apagandose cuando se agota el tiempo del Poder Divino Absorbido.")
                .define("divineExpireSound", true);

        MIN_DETRANSFORM_VOLUME = builder
                .comment("Volumen inicial muy bajo del sonido de destransformacion (0.04 = apenas audible).")
                .defineInRange("minDetransformVolume", 0.04, 0.0, 1.0);

        MAX_DETRANSFORM_VOLUME = builder
                .comment("Volumen maximo del sonido de destransformacion al acabarse el tiempo del ritual.")
                .defineInRange("maxDetransformVolume", 0.55, 0.0, 2.0);

        DIVINE_OUTLINE_PRIMARY_COLOR = builder
                .comment("Color primario dorado del outline cuando el SSJ Dominado conserva el poder divino.")
                .define("divineOutlinePrimaryColor", "#FFD83B");

        DIVINE_OUTLINE_SECONDARY_COLOR = builder
                .comment("Color secundario con leve matiz rojizo del outline cuando el SSJ Dominado conserva el poder divino.")
                .define("divineOutlineSecondaryColor", "#E8533A");

        TARGET_FORM_GROUP = builder
                .comment("Grupo de forma al que pasa el jugador al terminar el ritual (por defecto: supersaiyan).")
                .define("targetFormGroup", "supersaiyan");

        TARGET_FORM_NAME = builder
                .comment("Nombre de la forma dentro del grupo (por defecto: supersaiyanmastered).")
                .define("targetFormName", "supersaiyanmastered");

        MULTIPLIER_OVERRIDE = builder
                .comment("Si es mayor a 0.0, fuerza ese multiplicador exacto en lugar de copiar el del ritual (0.0 = copiar multiplicadores del ritual).")
                .defineInRange("multiplierOverride", 0.0, 0.0, 1000.0);

        SEND_CHAT_MESSAGES = builder
                .comment("Mostrar mensajes en barra de accion durante las transiciones del ritual.")
                .define("sendChatMessages", true);

        ENABLE_ADRENALINE_MODE = builder
                .comment("Activar el Modo Adrenalina al alcanzar 100% de Maestria Divina: probabilidad de volver a SSJ God por 1m 30s con una explosion de poder al quedar con poca vida.")
                .define("enableAdrenalineMode", true);

        ADRENALINE_CHANCE_PERCENT = builder
                .comment("Probabilidad (1.0 a 100.0) de activar el Modo Adrenalina al recibir un golpe con poca vida teniendo 100% de maestria (por defecto: 35.0%).")
                .defineInRange("adrenalineChancePercent", 35.0, 1.0, 100.0);

        ADRENALINE_HEALTH_THRESHOLD_PERCENT = builder
                .comment("Porcentaje de vida restante (1.0 a 95.0) al que puede activarse el Modo Adrenalina al recibir daño con 100% de maestria (por defecto: 55.0%).")
                .defineInRange("adrenalineHealthThresholdPercent", 55.0, 1.0, 95.0);

        ADRENALINE_DURATION_SECONDS = builder
                .comment("Duracion en segundos del Modo Adrenalina en SSJ God (por defecto: 90.0 = 1 minuto y 30 segundos).")
                .defineInRange("adrenalineDurationSeconds", 90.0, 5.0, 600.0);

        ADRENALINE_ATTACK_SPEED_BONUS = builder
                .comment("Bono multiplicativo de velocidad de ataque durante el Modo Adrenalina (0.35 = +35%).")
                .defineInRange("adrenalineAttackSpeedBonus", 0.35, 0.0, 4.0);

        ADRENALINE_MOVEMENT_SPEED_BONUS = builder
                .comment("Bono multiplicativo de velocidad de movimiento durante el Modo Adrenalina (0.25 = +25%).")
                .defineInRange("adrenalineMovementSpeedBonus", 0.25, 0.0, 4.0);

        PLAY_HERO_MUSIC_ON_ADVANCEMENT = builder
                .comment("Reproducir la musica 'HERO ~Song of Hope~' (FLOW) la primera vez que obtienes el logro 'Ya, deja de destruir cosas!' (requiere hero_flow.ogg en sounds/music).")
                .define("playHeroMusicOnAdvancement", true);

        PLAY_HERO_MUSIC_ON_ADRENALINE = builder
                .comment("Reproducir la musica 'HERO ~Song of Hope~' (FLOW) al explotar en Modo Adrenalina (requiere hero_flow.ogg en sounds/music).")
                .define("playHeroMusicOnAdrenaline", true);

        ADRENALINE_REQUIRE_COMBAT_DAMAGE = builder
                .comment("Si es true, el Modo Adrenalina solo se activa al recibir daño de un enemigo (mob/jugador) y no por caidas o fuego ambiental.")
                .define("adrenalineRequireCombatDamage", true);

        ADRENALINE_KNOCKBACK_RADIUS = builder
                .comment("Radio en bloques de la onda expansiva que empuja enemigos cercanos al despertar el Modo Adrenalina (0.0 desactiva el empuje).")
                .defineInRange("adrenalineKnockbackRadius", 6.0, 0.0, 20.0);

        ADRENALINE_KNOCKBACK_STRENGTH = builder
                .comment("Fuerza de empuje de la onda expansiva al despertar el Modo Adrenalina.")
                .defineInRange("adrenalineKnockbackStrength", 1.35, 0.0, 5.0);

        ADRENALINE_RESISTANCE_SECONDS = builder
                .comment("Segundos de Resistencia II al explotar en Modo Adrenalina para evitar morir en el mismo instante (0.0 desactiva).")
                .defineInRange("adrenalineResistanceSeconds", 2.5, 0.0, 15.0);

        ADRENALINE_COOLDOWN_SECONDS = builder
                .comment("Tiempo minimo de espera en segundos antes de poder activar otro Modo Adrenalina (0.0 desactiva el cooldown global).")
                .defineInRange("adrenalineCooldownSeconds", 120.0, 0.0, 3600.0);

        SHARE_HERO_MUSIC_NEARBY = builder
                .comment("Compartir la musica 'HERO ~Song of Hope~' con jugadores cercanos en multijugador (e4mc / Essential).")
                .define("shareHeroMusicNearby", true);

        HERO_MUSIC_SHARE_RADIUS = builder
                .comment("Radio en bloques para compartir la musica 'HERO' con jugadores cercanos si shareHeroMusicNearby esta activo.")
                .defineInRange("heroMusicShareRadius", 24.0, 4.0, 128.0);

        ADRENALINE_SAVE_FROM_DEATH = builder
                .comment("Si es true, un golpe mortal con 100% de Maestria puede activar el Modo Adrenalina salvandote de la muerte (estilo Banda Focus).")
                .define("adrenalineSaveFromDeath", true);

        ADRENALINE_SAVED_HEALTH = builder
                .comment("Puntos de vida con los que sobrevives cuando el Modo Adrenalina te salva de un golpe mortal (2.0 = 1 corazon).")
                .defineInRange("adrenalineSavedHealth", 2.0, 1.0, 10.0);

        ADRENALINE_KILL_EXTENSION_SECONDS = builder
                .comment("Segundos extra de Adrenalina ganados al derrotar a un enemigo mientras el modo esta activo (0.0 desactiva).")
                .defineInRange("adrenalineKillExtensionSeconds", 6.0, 0.0, 60.0);

        ADRENALINE_MAX_EXTENSION_SECONDS = builder
                .comment("Maximo total de segundos extra acumulables por bajas durante una misma Adrenalina.")
                .defineInRange("adrenalineMaxExtensionSeconds", 30.0, 0.0, 300.0);

        SHOW_ADRENALINE_BOSS_BAR = builder
                .comment("Mostrar una barra superior (BossBar) roja con el tiempo restante del Modo Adrenalina.")
                .define("showAdrenalineBossBar", true);

        ADRENALINE_FINAL_FLICKER = builder
                .comment("Parpadeo visual entre SSJ God y estado base durante los ultimos 10 segundos del Modo Adrenalina.")
                .define("adrenalineFinalFlicker", true);

        ADRENALINE_EXHAUSTION_SECONDS = builder
                .comment("Segundos de agotamiento leve (Debilidad I y Lentitud I) al terminar el Modo Adrenalina y volver a estado base (0.0 desactiva).")
                .defineInRange("adrenalineExhaustionSeconds", 5.0, 0.0, 30.0);

        ADRENALINE_SECOND_WIND = builder
                .comment("Si es true, cuando el Modo Adrenalina te salva de un golpe mortal te otorga un breve escudo de absorcion (2 corazones amarillos por 3s) y limpia Veneno/Wither.")
                .define("adrenalineSecondWind", true);

        ADRENALINE_MOVEMENT_TRAIL = builder
                .comment("Dejar una estela sutil de chispas carmesi y doradas al correr o volar en Modo Adrenalina.")
                .define("adrenalineMovementTrail", true);

        CLIENT_ADRENALINE_VIGNETTE = builder
                .comment("Mostrar una vineta carmesi sutil en los bordes de la pantalla mientras dura el Modo Adrenalina.")
                .define("clientAdrenalineVignette", true);

        CLIENT_ADRENALINE_CAMERA_FX = builder
                .comment("Activar el golpe de camara (temblor leve + pulso de FOV) al despertar el Modo Adrenalina.")
                .define("clientAdrenalineCameraFx", true);

        builder.pop();
        SPEC = builder.build();
    }

    private AddonConfig() {}
}
