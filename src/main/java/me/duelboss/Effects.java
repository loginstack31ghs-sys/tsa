package me.duelboss;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

final class Effects {
    private static final Random R = new Random();

    /** Merkezi (center) entity konumuna göre verilen, rot ile döndürülmüş küp. */
    static Transformation cube(Vector3f center, Quaternionf rot, float size) {
        Vector3f half = new Vector3f(size / 2f);
        rot.transform(half);
        return new Transformation(new Vector3f(center).sub(half), new Quaternionf(rot),
                new Vector3f(size), new Quaternionf());
    }

    static BlockDisplay spawnCube(Location at, Material m, float size, Vector3f center, Quaternionf rot) {
        return at.getWorld().spawn(at, BlockDisplay.class, e -> {
            e.setBlock(m.createBlockData());
            e.setPersistent(false);
            e.setTransformation(cube(center, rot, size));
        });
    }

    /** Efekti başlatır, vuruşa kadar geçen tick sayısını döndürür. Vuruşta onHit çalışır. */
    static int play(DuelPlugin pl, Skills.Skill s, BossModel from, BossModel to, Runnable onHit) {
        Location a = from.hand();
        Location b = to.chest();
        U.play(a, s.castSound(), 1.6f, 1f);
        switch (s.fx()) {
            case PROJECTILE:
                return projectile(pl, s, a, b, onHit);
            case BEAM:
                return beam(pl, s, a, b, onHit);
            case RAIN:
                return rain(pl, s, b, to.anchor, onHit);
            case SPIKES:
                return spikes(pl, s, to.anchor, b, onHit);
            case WAVE:
                return wave(pl, s, from.anchor, to.anchor, b, onHit);
            default:
                return spiral(pl, s, b, onHit);
        }
    }

    private static void hit(Skills.Skill s, Location b, Runnable onHit) {
        U.fx(b, s.hit(), 60, 0.8, 0.15);
        U.fx(b, s.trail(), 30, 0.6, 0.1);
        U.play(b, s.hitSound(), 1.8f, 0.9f);
        onHit.run();
    }

    private static int projectile(DuelPlugin pl, Skills.Skill s, Location a, Location b, Runnable onHit) {
        final int T = 18;
        World w = a.getWorld();
        Particle tr = U.particle(s.trail());
        final BlockDisplay bd = s.block() == null ? null
                : spawnCube(a, s.block(), 0.7f, new Vector3f(), new Quaternionf());
        Vector3f delta = new Vector3f((float) (b.getX() - a.getX()), (float) (b.getY() - a.getY()),
                (float) (b.getZ() - a.getZ()));
        if (bd != null) {
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                if (!bd.isValid()) return;
                bd.setInterpolationDelay(0);
                bd.setInterpolationDuration(T - 1);
                bd.setTransformation(cube(delta, new Quaternionf().rotationXYZ(4f, 5f, 3f), 0.7f));
            }, 1L);
        }
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                double f = Math.min(1.0, (double) t / T);
                Location p = a.clone().add((b.getX() - a.getX()) * f, (b.getY() - a.getY()) * f,
                        (b.getZ() - a.getZ()) * f);
                try {
                    w.spawnParticle(tr, p, 6, 0.12, 0.12, 0.12, 0.02);
                } catch (Exception ignored) {
                }
                if (t >= T) {
                    if (bd != null) bd.remove();
                    hit(s, b, onHit);
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(pl, 0L, 1L);
        return T;
    }

    private static int beam(DuelPlugin pl, Skills.Skill s, Location a, Location b, Runnable onHit) {
        final int T = 20;
        World w = a.getWorld();
        Particle tr = U.particle(s.trail());
        Vector v = b.toVector().subtract(a.toVector());
        double len = v.length();
        Vector u = v.clone().normalize();
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t >= 4) {
                    for (double d = 0; d <= len; d += 0.4) {
                        Location p = a.clone().add(u.clone().multiply(d));
                        try {
                            w.spawnParticle(tr, p, 1, 0.06, 0.06, 0.06, 0);
                        } catch (Exception ignored) {
                        }
                        if (t % 2 == 0 && d > len - 1) U.fx(p, s.hit(), 2, 0.2, 0.02);
                    }
                    if (t % 5 == 0) U.fx(a, s.hit(), 6, 0.3, 0.05);
                }
                if (t >= T) {
                    hit(s, b, onHit);
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(pl, 0L, 1L);
        return T;
    }

    private static int rain(DuelPlugin pl, Skills.Skill s, Location b, Location ground, Runnable onHit) {
        final int T = 24;
        final Material m = s.block() != null ? s.block() : Material.MAGMA_BLOCK;
        World w = b.getWorld();
        Particle tr = U.particle(s.trail());
        for (int k = 0; k < 3; k++) {
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                Location g = ground.clone().add(R.nextDouble() * 3 - 1.5, 0.55, R.nextDouble() * 3 - 1.5);
                Quaternionf q = new Quaternionf().rotationXYZ(R.nextFloat(), R.nextFloat(), R.nextFloat());
                BlockDisplay d = spawnCube(g, m, 1.1f, new Vector3f(0, 10, 0), q);
                Bukkit.getScheduler().runTaskLater(pl, () -> {
                    if (!d.isValid()) return;
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(12);
                    d.setTransformation(cube(new Vector3f(), new Quaternionf(), 1.1f));
                }, 2L);
                Bukkit.getScheduler().runTaskLater(pl, () -> {
                    if (d.isValid()) d.remove();
                    Location l = g.clone();
                    try {
                        w.spawnParticle(Particle.BLOCK, l, 25, 0.6, 0.3, 0.6, 0.1, m.createBlockData());
                    } catch (Exception ignored) {
                    }
                    U.fx(l, s.hit(), 15, 0.5, 0.1);
                    U.play(l, "block.stone.break", 1.5f, 0.6f);
                }, 15L);
            }, k * 5L);
        }
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                Location p = b.clone().add(R.nextDouble() * 4 - 2, 6, R.nextDouble() * 4 - 2);
                try {
                    w.spawnParticle(tr, p, 0, 0, -1, 0, 0.8);
                    w.spawnParticle(tr, p, 4, 0.5, 0.3, 0.5, 0.05);
                } catch (Exception ignored) {
                }
                if (t >= T) {
                    hit(s, b, onHit);
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(pl, 0L, 1L);
        return T;
    }

    private static int spikes(DuelPlugin pl, Skills.Skill s, Location ground, Location b, Runnable onHit) {
        final int T = 14;
        final Material m = s.block() != null ? s.block() : Material.PACKED_ICE;
        World w = b.getWorld();
        for (int k = 0; k < 7; k++) {
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                float sw = 0.5f + R.nextFloat() * 0.4f;
                float h = 1.8f + R.nextFloat() * 1.4f;
                Quaternionf q = new Quaternionf().rotationXYZ((R.nextFloat() - .5f) * 0.7f, 0,
                        (R.nextFloat() - .5f) * 0.7f);
                Vector3f base = new Vector3f(sw / 2f, 0, sw / 2f);
                q.transform(base);
                Vector3f neg = new Vector3f(base).negate();
                Location at = ground.clone().add(R.nextDouble() * 5 - 2.5, 0, R.nextDouble() * 5 - 2.5);
                BlockDisplay d = at.getWorld().spawn(at, BlockDisplay.class, e -> {
                    e.setBlock(m.createBlockData());
                    e.setPersistent(false);
                    e.setTransformation(new Transformation(neg, q, new Vector3f(sw, 0.05f, sw), new Quaternionf()));
                });
                try {
                    w.spawnParticle(Particle.BLOCK, at, 15, 0.3, 0.1, 0.3, 0.1, m.createBlockData());
                } catch (Exception ignored) {
                }
                U.play(at, "block.amethyst_block.break", 1.2f, 0.8f);
                Bukkit.getScheduler().runTaskLater(pl, () -> {
                    if (!d.isValid()) return;
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(6);
                    d.setTransformation(new Transformation(neg, q, new Vector3f(sw, h, sw), new Quaternionf()));
                }, 1L);
                Bukkit.getScheduler().runTaskLater(pl, () -> {
                    if (!d.isValid()) return;
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(8);
                    d.setTransformation(new Transformation(neg, q, new Vector3f(sw, 0.05f, sw), new Quaternionf()));
                }, T + 20L);
                Bukkit.getScheduler().runTaskLater(pl, () -> {
                    if (d.isValid()) d.remove();
                }, T + 30L);
            }, (long) k);
        }
        Bukkit.getScheduler().runTaskLater(pl, () -> hit(s, b, onHit), (long) T);
        return T;
    }

    private static int wave(DuelPlugin pl, Skills.Skill s, Location fa, Location ta, Location b, Runnable onHit) {
        final int T = 16;
        Vector dir = ta.toVector().subtract(fa.toVector()).setY(0);
        double len = dir.length();
        dir.normalize();
        Vector perp = new Vector(-dir.getZ(), 0, dir.getX());
        Material m = s.block() != null ? s.block() : Material.STONE;
        Particle tr = U.particle(s.trail());
        World w = b.getWorld();
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                double f = (double) t / T;
                double dist = 1.6 + (len - 3.2) * f;
                Location c = fa.clone().add(dir.clone().multiply(dist));
                for (double o = -2.6; o <= 2.6; o += 0.45) {
                    Location p = c.clone().add(perp.clone().multiply(o)).add(0, 0.3, 0);
                    try {
                        w.spawnParticle(Particle.BLOCK, p, 3, 0.12, 0.25, 0.12, 0.05, m.createBlockData());
                        w.spawnParticle(tr, p, 1, 0.05, 0.2, 0.05, 0.01);
                    } catch (Exception ignored) {
                    }
                }
                if (t % 4 == 0) U.play(c, "block.stone.break", 1.2f, 0.6f);
                if (t >= T) {
                    hit(s, b, onHit);
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(pl, 0L, 1L);
        return T;
    }

    private static int spiral(DuelPlugin pl, Skills.Skill s, Location c, Runnable onHit) {
        final int T = 24;
        World w = c.getWorld();
        Particle tr = U.particle(s.trail());
        final BlockDisplay core = s.block() == null ? null
                : spawnCube(c, s.block(), 0.1f, new Vector3f(), new Quaternionf());
        if (core != null) {
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                if (!core.isValid()) return;
                core.setInterpolationDelay(0);
                core.setInterpolationDuration(T - 3);
                core.setTransformation(cube(new Vector3f(), new Quaternionf().rotationXYZ(3f, 6f, 3f), 1.6f));
            }, 1L);
        }
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                double f = (double) t / T;
                double r = 3.2 * (1 - f) + 0.2;
                double ang = t * 0.6;
                for (int k = 0; k < 3; k++) {
                    double a = ang + k * 2.094;
                    Location p = c.clone().add(Math.cos(a) * r, (1 - f) * 2.0 - 1.0, Math.sin(a) * r);
                    try {
                        w.spawnParticle(tr, p, 2, 0.05, 0.05, 0.05, 0);
                    } catch (Exception ignored) {
                    }
                }
                if (t >= T) {
                    if (core != null) core.remove();
                    hit(s, c, onHit);
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(pl, 0L, 1L);
        return T;
    }
}
