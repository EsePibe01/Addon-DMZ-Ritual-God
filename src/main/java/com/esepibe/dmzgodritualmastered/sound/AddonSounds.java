package com.esepibe.dmzgodritualmastered.sound;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class AddonSounds {
    private static final String NBT_HERO_MUSIC_MUTED = "dmz_hero_music_muted";

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, DmzGodRitualMasteredMod.MOD_ID);

    public static final RegistryObject<SoundEvent> HERO_FLOW = SOUND_EVENTS.register(
            "hero_flow",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "hero_flow"))
    );

    private AddonSounds() {}

    public static boolean isHeroMusicMuted(ServerPlayer player) {
        return player != null && player.getPersistentData().getBoolean(NBT_HERO_MUSIC_MUTED);
    }

    public static boolean toggleHeroMusicMute(ServerPlayer player) {
        if (player == null) return false;
        boolean next = !isHeroMusicMuted(player);
        player.getPersistentData().putBoolean(NBT_HERO_MUSIC_MUTED, next);
        if (next) {
            stopHeroMusic(player);
        }
        return next;
    }

    public static void playHeroMusic(ServerPlayer player) {
        if (player == null || player.connection == null) return;
        sendHeroPacket(player, player);

        if (AddonConfig.SHARE_HERO_MUSIC_NEARBY.get() && player.level() instanceof ServerLevel serverLevel) {
            double radius = AddonConfig.HERO_MUSIC_SHARE_RADIUS.get();
            if (radius > 0.0) {
                double radiusSq = radius * radius;
                for (ServerPlayer other : serverLevel.players()) {
                    if (other != player && other.connection != null && other.distanceToSqr(player) <= radiusSq) {
                        sendHeroPacket(other, player);
                    }
                }
            }
        }
    }

    private static void sendHeroPacket(ServerPlayer recipient, ServerPlayer source) {
        if (isHeroMusicMuted(recipient)) return;
        stopHeroMusic(recipient);
        Holder<SoundEvent> holder = HERO_FLOW.getHolder().orElse(Holder.direct(HERO_FLOW.get()));
        recipient.connection.send(new ClientboundSoundEntityPacket(
                holder,
                SoundSource.RECORDS,
                source,
                1.0f,
                1.0f,
                source.getRandom().nextLong()
        ));
    }

    public static void stopHeroMusic(ServerPlayer player) {
        if (player == null || player.connection == null) return;
        player.connection.send(new ClientboundStopSoundPacket(HERO_FLOW.getId(), SoundSource.RECORDS));
    }

    public static void stopHeroMusicNearby(ServerPlayer player) {
        stopHeroMusic(player);
        if (player != null && AddonConfig.SHARE_HERO_MUSIC_NEARBY.get() && player.level() instanceof ServerLevel serverLevel) {
            double radius = AddonConfig.HERO_MUSIC_SHARE_RADIUS.get();
            if (radius > 0.0) {
                double radiusSq = (radius + 16.0) * (radius + 16.0);
                for (ServerPlayer other : serverLevel.players()) {
                    if (other != player && other.distanceToSqr(player) <= radiusSq) {
                        stopHeroMusic(other);
                    }
                }
            }
        }
    }
}
