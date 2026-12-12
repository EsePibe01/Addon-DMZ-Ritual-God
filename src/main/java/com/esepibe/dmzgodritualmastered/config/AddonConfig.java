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

        builder.pop();
        SPEC = builder.build();
    }

    private AddonConfig() {}
}
