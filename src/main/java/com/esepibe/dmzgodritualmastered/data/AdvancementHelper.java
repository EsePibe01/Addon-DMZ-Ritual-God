package com.esepibe.dmzgodritualmastered.data;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.sound.AddonSounds;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class AdvancementHelper {
    public static final ResourceLocation ROOT = new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "root");
    public static final ResourceLocation ABSORBED_DIVINE_POWER = new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "absorbed_divine_power");
    public static final ResourceLocation DIVINE_MASTERY_100 = new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "divine_mastery_100");
    public static final ResourceLocation ADRENALINE_MODE = new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "adrenaline_mode");
    public static final ResourceLocation SURVIVED_LETHAL_ADRENALINE = new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "survived_lethal_adrenaline");
    public static final ResourceLocation ADRENALINE_MAX_EXTENSION = new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "adrenaline_max_extension");

    private AdvancementHelper() {}

    public static void grant(ServerPlayer player, ResourceLocation advancementId) {
        if (player == null || advancementId == null) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        if (!ROOT.equals(advancementId)) {
            grantSingle(player, server, ROOT);
        }
        boolean newlyGranted = grantSingle(player, server, advancementId);
        if (newlyGranted
                && ABSORBED_DIVINE_POWER.equals(advancementId)
                && AddonConfig.PLAY_HERO_MUSIC_ON_ADVANCEMENT.get()) {
            AddonSounds.playHeroMusic(player);
        }
    }

    private static boolean grantSingle(ServerPlayer player, MinecraftServer server, ResourceLocation id) {
        Advancement advancement = server.getAdvancements().getAdvancement(id);
        if (advancement == null) return false;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(advancement, criterion);
            }
            return true;
        }
        return false;
    }
}
