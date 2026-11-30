package com.zooi.wkartifacts.artifact;

import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ArtifactFx {

    // ===== PLACEHOLDER SOUNDS: return your own SoundEvent from these when you have them =====
    public static SoundEvent thrown()     { return SoundEvents.TRIDENT_THROW; }
    public static SoundEvent hit()        { return SoundEvents.SHEEP_SHEAR; }
    public static SoundEvent ready()      { return SoundEvents.AMETHYST_BLOCK_CHIME; }   // 2-second hold reached
    public static SoundEvent sever()      { return SoundEvents.PLAYER_HURT; }
    public static SoundEvent awaken()     { return SoundEvents.AMETHYST_CLUSTER_BREAK; }
    public static SoundEvent strike()     { return SoundEvents.SHEEP_SHEAR; }            // awakened scissors striking
    // Sounds you may want later: a looping "whirring" while the scissors fly, a phantom-hand fade-out

    public static void play(Level level, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, x, y, z, sound, SoundSource.PLAYERS, volume, pitch + (level.random.nextFloat() - 0.5f) * 0.1f);
    }

    // ===== particles =====

    /** A line in the Delta style. */
    public static void deltaLine(ServerLevel level, Vec3 a, Vec3 b) {
        line(level, WKArtifacts.DELTA_LINE_PARTICLE.get(), a, b);
    }

    /** A line in any line-particle style (WHITE_LINE_PARTICLE, PINK_LINE_PARTICLE, RHO_LINE_PARTICLE...). */
    public static void line(ServerLevel level, ParticleOptions type, Vec3 a, Vec3 b) {
        level.sendParticles(type, a.x, a.y, a.z, 0, b.x - a.x, b.y - a.y, b.z - a.z, 1.0);
    }

    /** A burst of colorful stars flying outward. */
    public static void stars(ServerLevel level, Vec3 c, int count, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3 d;
            do {
                d = new Vec3(level.random.nextDouble() * 2.0 - 1.0, level.random.nextDouble() * 2.0 - 1.0, level.random.nextDouble() * 2.0 - 1.0);
            } while (d.lengthSqr() < 0.05 || d.lengthSqr() > 1.0);
            d = d.normalize().scale(speed * (0.4 + level.random.nextDouble() * 0.6));
            level.sendParticles(WKArtifacts.STAR_PARTICLE.get(), c.x, c.y, c.z, 0, d.x, d.y, d.z, 1.0);
        }
    }
}
