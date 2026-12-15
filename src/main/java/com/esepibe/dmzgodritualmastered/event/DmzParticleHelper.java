package com.esepibe.dmzgodritualmastered.event;

import com.dragonminez.common.init.MainParticles;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;

public final class DmzParticleHelper {
    private static final DustParticleOptions FALLBACK_CRIMSON =
            new DustParticleOptions(new Vector3f(0.95f, 0.18f, 0.28f), 1.0f);
    private static final DustParticleOptions FALLBACK_GOLD =
            new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.23f), 1.0f);

    private DmzParticleHelper() {}

    public static void spawnDivine(ServerLevel level, double x, double y, double z, int count, double spreadX, double spreadY, double spreadZ, double r, double g, double b) {
        if (level == null || count <= 0) return;
        int safeCount = Math.min(24, count);
        ParticleOptions divine = MainParticles.DIVINE.get();
        if (divine != null) {
            for (int i = 0; i < safeCount; i++) {
                double px = x + (level.random.nextDouble() - 0.5) * 2.0 * spreadX;
                double py = y + (level.random.nextDouble() - 0.5) * 2.0 * spreadY;
                double pz = z + (level.random.nextDouble() - 0.5) * 2.0 * spreadZ;
                level.sendParticles(divine, px, py, pz, 0, r, g, b, 1.0);
            }
        } else {
            DustParticleOptions fallback = (g > 0.5) ? FALLBACK_GOLD : FALLBACK_CRIMSON;
            level.sendParticles(fallback, x, y, z, safeCount, spreadX, spreadY, spreadZ, 0.01);
        }
    }

    public static void spawnCircularSparks(ServerLevel level, double x, double y, double z, double ux, double uy, double uz, double vx, double vy, double vz, double radius, int count, double r, double g, double b) {
        if (level == null || count <= 0) return;
        int safeCount = Math.min(12, count);
        ParticleOptions sparks = MainParticles.SPARKS.get();
        double phase = level.random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < safeCount; i++) {
            double angle = phase + (2.0 * Math.PI * i) / safeCount;
            double cos = Math.cos(angle) * radius;
            double sin = Math.sin(angle) * radius;
            double px = x + ux * cos + vx * sin;
            double py = y + uy * cos + vy * sin;
            double pz = z + uz * cos + vz * sin;
            if (sparks != null) {
                level.sendParticles(sparks, px, py, pz, 0, r, g, b, 1.0);
            } else {
                DustParticleOptions fallback = (g > 0.5) ? FALLBACK_GOLD : FALLBACK_CRIMSON;
                level.sendParticles(fallback, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    public static void spawnSparks(ServerLevel level, double x, double y, double z, int count, double spreadX, double spreadY, double spreadZ, double r, double g, double b) {
        if (level == null || count <= 0) return;
        int safeCount = Math.min(24, count);
        ParticleOptions sparks = MainParticles.SPARKS.get();
        if (sparks != null) {
            for (int i = 0; i < safeCount; i++) {
                double px = x + (level.random.nextDouble() - 0.5) * 2.0 * spreadX;
                double py = y + (level.random.nextDouble() - 0.5) * 2.0 * spreadY;
                double pz = z + (level.random.nextDouble() - 0.5) * 2.0 * spreadZ;
                level.sendParticles(sparks, px, py, pz, 0, r, g, b, 1.0);
            }
        } else {
            DustParticleOptions fallback = (g > 0.5) ? FALLBACK_GOLD : FALLBACK_CRIMSON;
            level.sendParticles(fallback, x, y, z, safeCount, spreadX, spreadY, spreadZ, 0.03);
        }
    }

    public static void spawnLightning(ServerLevel level, double x, double y, double z, int count, double spreadX, double spreadY, double spreadZ, double speed) {
        if (level == null || count <= 0) return;
        int safeCount = Math.min(20, count);
        ParticleOptions lightning = MainParticles.KI_LIGHTNING.get();
        if (lightning != null) {
            for (int i = 0; i < safeCount; i++) {
                double px = x + (level.random.nextDouble() - 0.5) * 2.0 * spreadX;
                double py = y + (level.random.nextDouble() - 0.5) * 2.0 * spreadY;
                double pz = z + (level.random.nextDouble() - 0.5) * 2.0 * spreadZ;
                double vx = (level.random.nextDouble() - 0.5) * speed;
                double vy = (level.random.nextDouble() - 0.5) * speed;
                double vz = (level.random.nextDouble() - 0.5) * speed;
                level.sendParticles(lightning, px, py, pz, 0, vx, vy, vz, 1.0);
            }
        } else {
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, safeCount, spreadX, spreadY, spreadZ, 0.04);
        }
    }
}
