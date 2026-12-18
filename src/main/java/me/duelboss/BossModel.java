package me.duelboss;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** BlockDisplay'lerden oluşan, yürümeyen ama animasyon yapan golem boss. Yerel eksen: +X ileri, +Y yukarı, Z yan. */
final class BossModel {

    static final int BODY = 0, HEAD = 1, ARM_L = 2, ARM_R = 3, LEG = 4;

    record Part(Material m, int g, float cx, float cy, float cz, float sx, float sy, float sz, boolean glow) {
    }

    /** Açılar derece. lean: gövde öne eğilme, armL/armR: kol öne kaldırma, spread: kolu yana açma, head: kafa öne eğme. */
    record Pose(float lean, float armL, float armR, float spread, float head, float dx, float dy) {
    }

    static final Pose IDLE = new Pose(0, 0, 0, 0, 0, 0, 0);
    static final Pose IDLE_A = new Pose(2, 4, -4, 2, 0, 0, 0.05f);
    static final Pose IDLE_B = new Pose(-1, -3, 3, 0, 1, 0, 0f);
    static final Pose HURT = new Pose(-16, -20, -20, 10, -25, -0.45f, 0);
    static final Pose VICTORY = new Pose(-8, 170, 170, 15, -15, 0, 0);
    static final Pose SUBMERGED = new Pose(0, 0, 0, 0, 0, 0, -7.5f);

    static Pose wind(Skills.Fx fx) {
        return switch (fx) {
            case PROJECTILE -> new Pose(-10, 10, -80, 8, -8, -0.2f, 0);
            case BEAM -> new Pose(-6, -40, -40, 15, -5, -0.2f, 0);
            case RAIN, SPIKES -> new Pose(-12, 165, 165, 10, -18, -0.1f, 0);
            case WAVE -> new Pose(-16, 155, 155, 5, -20, -0.2f, 0);
            case SPIRAL -> new Pose(-4, 100, 100, 70, -12, 0, 0.1f);
        };
    }

    static Pose strike(Skills.Fx fx) {
        return switch (fx) {
            case PROJECTILE -> new Pose(20, 25, 105, 0, 12, 0.5f, 0);
            case BEAM -> new Pose(6, 88, 88, 8, 0, 0.15f, 0);
            case RAIN, SPIKES -> new Pose(24, 60, 60, 0, 18, 0.4f, 0);
            case WAVE -> new Pose(32, 18, 18, 0, 25, 0.6f, 0);
            case SPIRAL -> new Pose(0, 130, 130, 10, -5, 0.2f, 0.1f);
        };
    }

    private static final Vector3f HIP = new Vector3f(0, 1.8f, 0);
    private static final Vector3f NECK = new Vector3f(0, 4.0f, 0);
    private static final Vector3f SH_L = new Vector3f(0, 3.8f, 1.35f);
    private static final Vector3f SH_R = new Vector3f(0, 3.8f, -1.35f);

    final World world;
    final Location anchor;
    final int dir;
    final List<Part> parts;
    final List<BlockDisplay> ds = new ArrayList<>();
    TextDisplay hpText;
    final String label;
    int hp;
    final int max;
    boolean busy;
    private boolean flip;

    BossModel(Location anchor, int dir, int skin, int hp, String label) {
        this.world = anchor.getWorld();
        this.anchor = anchor.clone();
        this.dir = dir;
        this.hp = hp;
        this.max = hp;
        this.label = label;
        this.parts = build(skin);
    }

    private static List<Part> build(int skin) {
        Material body, rib, limb, fist, head, eye;
        if (skin == 1) {
            body = Material.BLACKSTONE;
            rib = Material.MAGMA_BLOCK;
            limb = Material.POLISHED_BLACKSTONE;
            fist = Material.MAGMA_BLOCK;
            head = Material.CHISELED_POLISHED_BLACKSTONE;
            eye = Material.GLOWSTONE;
        } else if (skin == 2) {
            body = Material.OBSIDIAN;
            rib = Material.AMETHYST_BLOCK;
            limb = Material.PURPUR_BLOCK;
            fist = Material.AMETHYST_BLOCK;
            head = Material.PURPUR_PILLAR;
            eye = Material.SEA_LANTERN;
        } else {
            body = Material.BONE_BLOCK;
            rib = Material.BLACK_CONCRETE;
            limb = Material.BONE_BLOCK;
            fist = Material.SMOOTH_QUARTZ;
            head = Material.BONE_BLOCK;
            eye = Material.REDSTONE_BLOCK;
        }
        List<Part> l = new ArrayList<>();
        for (int s = -1; s <= 1; s += 2) {
            int arm = s > 0 ? ARM_L : ARM_R;
            l.add(new Part(limb, LEG, 0, 0.9f, s * 0.6f, 0.8f, 1.8f, 0.8f, false));
            l.add(new Part(limb, arm, 0, 2.8f, s * 1.35f, 0.6f, 2.2f, 0.6f, false));
            l.add(new Part(fist, arm, 0, 1.8f, s * 1.35f, 0.95f, 0.95f, 0.95f, false));
            l.add(new Part(eye, HEAD, 0.75f, 4.75f, s * 0.32f, 0.1f, 0.25f, 0.3f, true));
        }
        l.add(new Part(body, BODY, 0, 2.9f, 0, 1.0f, 2.2f, 2.0f, false));
        for (int i = 0; i < 3; i++) {
            l.add(new Part(rib, BODY, 0.55f, 2.5f + i * 0.5f, 0, 0.12f, 0.2f, 1.7f, false));
        }
        l.add(new Part(head, HEAD, 0.1f, 4.6f, 0, 1.2f, 1.2f, 1.2f, false));
        l.add(new Part(rib, HEAD, 0.72f, 4.2f, 0, 0.1f, 0.18f, 0.9f, false));

        if (skin == 1) {
            for (int s = -1; s <= 1; s += 2) {
                l.add(new Part(Material.NETHER_BRICKS, HEAD, 0.0f, 5.5f, s * 0.45f, 0.25f, 0.8f, 0.25f, false));
                l.add(new Part(Material.MAGMA_BLOCK, s > 0 ? ARM_L : ARM_R, 0, 4.1f, s * 1.35f, 1.0f, 0.7f, 1.0f, false));
            }
            l.add(new Part(Material.NETHER_BRICKS, BODY, -0.7f, 3.6f, 0, 0.5f, 0.35f, 0.35f, false));
            l.add(new Part(Material.NETHER_BRICKS, BODY, -0.7f, 2.9f, 0, 0.5f, 0.35f, 0.35f, false));
            l.add(new Part(Material.NETHER_BRICKS, BODY, -0.7f, 2.2f, 0, 0.5f, 0.35f, 0.35f, false));
        } else if (skin == 2) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    l.add(new Part(Material.AMETHYST_BLOCK, HEAD, 0.1f + sx * 0.45f, 5.5f, sz * 0.45f, 0.22f, 0.6f, 0.22f, false));
                }
            }
            for (int s = -1; s <= 1; s += 2) {
                l.add(new Part(Material.AMETHYST_BLOCK, BODY, -0.3f, 4.6f, s * 2.0f, 0.5f, 0.5f, 0.5f, false));
                l.add(new Part(Material.AMETHYST_BLOCK, BODY, -0.3f, 3.4f, s * 2.2f, 0.4f, 0.4f, 0.4f, false));
            }
            l.add(new Part(Material.PURPLE_CONCRETE, BODY, -0.6f, 3.1f, 0, 0.2f, 2.4f, 1.8f, false));
        }
        return l;
    }

    private static float rad(float deg) {
        return (float) Math.toRadians(deg);
    }

    private static void pivot(Vector3f c, Vector3f piv, Quaternionf r) {
        c.sub(piv);
        r.transform(c);
        c.add(piv);
    }

    Transformation tf(Part p, Pose po) {
        Quaternionf yaw = new Quaternionf().rotationY(dir == 1 ? 0f : (float) Math.PI);
        Vector3f c = new Vector3f(p.cx(), p.cy(), p.cz());
        Quaternionf rot = new Quaternionf();
        switch (p.g()) {
            case HEAD -> {
                Quaternionf r = new Quaternionf().rotationZ(-rad(po.head()));
                pivot(c, NECK, r);
                rot = r;
            }
            case ARM_L -> {
                Quaternionf r = new Quaternionf().rotationZ(rad(po.armL())).rotateX(-rad(po.spread()));
                pivot(c, SH_L, r);
                rot = r;
            }
            case ARM_R -> {
                Quaternionf r = new Quaternionf().rotationZ(rad(po.armR())).rotateX(rad(po.spread()));
                pivot(c, SH_R, r);
                rot = r;
            }
            default -> {
            }
        }
        if (p.g() != LEG) {
            Quaternionf rb = new Quaternionf().rotationZ(-rad(po.lean()));
            pivot(c, HIP, rb);
            rot = new Quaternionf(rb).mul(rot);
        }
        c.add(po.dx(), po.dy(), 0);
        yaw.transform(c);
        Quaternionf w = new Quaternionf(yaw).mul(rot);
        Vector3f half = new Vector3f(p.sx() / 2f, p.sy() / 2f, p.sz() / 2f);
        w.transform(half);
        Vector3f t = new Vector3f(c).sub(half);
        return new Transformation(t, w, new Vector3f(p.sx(), p.sy(), p.sz()), new Quaternionf());
    }

    void spawn() {
        for (Part p : parts) {
            BlockDisplay d = world.spawn(anchor, BlockDisplay.class, e -> {
                e.setBlock(p.m().createBlockData());
                e.setPersistent(false);
                e.setInterpolationDuration(0);
                e.setTransformation(tf(p, SUBMERGED));
                if (p.glow()) e.setBrightness(new Display.Brightness(15, 15));
            });
            ds.add(d);
        }
    }

    void apply(Pose pose, int ticks) {
        for (int i = 0; i < ds.size(); i++) {
            BlockDisplay d = ds.get(i);
            if (!d.isValid()) continue;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformation(tf(parts.get(i), pose));
        }
    }

    void idleTick() {
        if (busy || hp <= 0) return;
        flip = !flip;
        apply(flip ? IDLE_A : IDLE_B, 30);
    }

    Location chest() {
        return anchor.clone().add(dir * 0.8, 3.0, 0);
    }

    Location hand() {
        return anchor.clone().add(dir * 1.6, 3.0, 0);
    }

    String bar() {
        int n = 20;
        int h = Math.max(hp, 0);
        int f = Math.round((float) h / max * n);
        int pct = h * 100 / max;
        String col = pct > 50 ? "§a" : pct > 25 ? "§e" : "§c";
        return "§c❤ " + col + "|".repeat(f) + "§8" + "|".repeat(n - f) + " §f" + h + "§7/" + max;
    }

    void showHp() {
        if (hpText == null) {
            hpText = world.spawn(anchor.clone().add(0, 6.8, 0), TextDisplay.class, t -> {
                t.setBillboard(Display.Billboard.CENTER);
                t.setPersistent(false);
                t.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
                t.setAlignment(TextDisplay.TextAlignment.CENTER);
                t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                        new Vector3f(1.6f, 1.6f, 1.6f), new Quaternionf()));
            });
        }
        updateHp();
    }

    void updateHp() {
        if (hpText != null && hpText.isValid()) hpText.setText(label + "\n" + bar());
    }

    void die(JavaPlugin pl) {
        if (hpText != null) hpText.remove();
        Random r = new Random();
        for (BlockDisplay d : ds) {
            if (!d.isValid()) continue;
            Transformation t = d.getTransformation();
            Vector3f tr = new Vector3f(t.getTranslation()).add(
                    (r.nextFloat() - .5f) * 6, r.nextFloat() * 4 - 0.5f, (r.nextFloat() - .5f) * 6);
            Quaternionf q = new Quaternionf().rotationXYZ(r.nextFloat() * 6, r.nextFloat() * 6, r.nextFloat() * 6);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(25);
            d.setTransformation(new Transformation(tr, q, new Vector3f(t.getScale()), new Quaternionf()));
        }
        Location c = chest();
        U.fx(c, "explosion", 6, 1.5, 0);
        U.play(c, "entity.wither.death", 1.5f, 1f);
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            U.fx(c, "explosion", 10, 2.0, 0);
            U.fx(c, "poof", 80, 2.0, 0.1);
            U.play(c, "entity.generic.explode", 1.5f, 0.8f);
            remove();
        }, 28L);
    }

    void remove() {
        for (BlockDisplay d : ds) if (d.isValid()) d.remove();
        ds.clear();
        if (hpText != null && hpText.isValid()) hpText.remove();
    }
}
