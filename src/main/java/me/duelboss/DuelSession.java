package me.duelboss;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

final class DuelSession {

    enum State { SELECT, INTRO, TURN, ANIM, END }

    record Saved(Location loc, GameMode gm, ItemStack[] inv) {
    }

    final DuelPlugin pl;
    final Player[] pls;
    final Skills.Category[] cat = new Skills.Category[2];
    final BossModel[] boss = new BossModel[2];
    final Menus.SelectHolder[] menu = new Menus.SelectHolder[2];
    final List<BukkitTask> tasks = new ArrayList<>();
    final Map<UUID, Saved> saved = new HashMap<>();
    final Random rnd = new Random();

    State state = State.SELECT;
    int turn = 0;
    int selLeft;
    int turnLeft;
    int turnSec;
    boolean cleaned;
    Arena arena;
    BossBar bar;
    BukkitTask ticker;

    DuelSession(DuelPlugin pl, Player[] pls) {
        this.pl = pl;
        this.pls = pls;
    }

    boolean inArena() {
        return !cleaned && (state == State.INTRO || state == State.TURN || state == State.ANIM);
    }

    void msg(String s) {
        for (Player p : pls) p.sendMessage(U.c(U.PREFIX + s));
    }

    void later(long ticks, Runnable r) {
        tasks.add(Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!cleaned) r.run();
        }, ticks));
    }

    // ---------------- Kategori seçimi ----------------

    void begin() {
        selLeft = pl.getConfig().getInt("select-seconds", 30);
        msg("§e" + pls[0].getName() + " §7vs §e" + pls[1].getName() + " §7— düello başlıyor! Skill kategorini seç.");
        for (int i = 0; i < 2; i++) Menus.openSelect(this, i);
        ticker = Bukkit.getScheduler().runTaskTimer(pl, this::selectTick, 20L, 20L);
        tasks.add(ticker);
    }

    private void selectTick() {
        if (state != State.SELECT || cleaned) {
            if (ticker != null) ticker.cancel();
            return;
        }
        selLeft--;
        if (selLeft <= 0) {
            Skills.Category[] all = Skills.Category.values();
            for (int i = 0; i < 2; i++) {
                if (cat[i] == null) {
                    cat[i] = all[rnd.nextInt(all.length)];
                    pls[i].sendMessage(U.c(U.PREFIX + "Süre doldu, rastgele kategori verildi: " + cat[i].color + cat[i].label));
                }
            }
            startFight();
            return;
        }
        for (int i = 0; i < 2; i++) Menus.refreshSelect(this, i);
    }

    void select(int i, int c) {
        if (state != State.SELECT || cat[i] != null) return;
        cat[i] = Skills.Category.values()[c];
        U.ping(pls[i], "entity.experience_orb.pickup", 1.2f);
        pls[i].sendMessage(U.c(U.PREFIX + "Seçtin: " + cat[i].color + "§l" + cat[i].label));
        pls[1 - i].sendMessage(U.c(U.PREFIX + "§e" + pls[i].getName() + " §7seçimini yaptı."));
        for (int k = 0; k < 2; k++) Menus.refreshSelect(this, k);
        if (cat[0] != null && cat[1] != null) startFight();
    }

    // ---------------- Savaşa hazırlık ----------------

    private void startFight() {
        if (state != State.SELECT) return;
        state = State.INTRO;
        if (ticker != null) ticker.cancel();
        for (Player p : pls) p.closeInventory();

        turnSec = pl.getConfig().getInt("turn-seconds", 15);
        arena = pl.allocArena();
        if (arena == null) {
            msg("§cArena oluşturulamadı, düello iptal.");
            cleanup();
            return;
        }
        arena.build();
        arena.world().setTime(18000);

        bar = Bukkit.createBossBar("§e⚔ Hazırlanıyor...", BarColor.YELLOW, BarStyle.SOLID);
        for (int i = 0; i < 2; i++) {
            Player p = pls[i];
            ItemStack[] c = p.getInventory().getContents();
            ItemStack[] copy = new ItemStack[c.length];
            for (int k = 0; k < c.length; k++) copy[k] = c[k] == null ? null : c[k].clone();
            saved.put(p.getUniqueId(), new Saved(p.getLocation().clone(), p.getGameMode(), copy));
            p.getInventory().clear();
            p.setGameMode(GameMode.ADVENTURE);
            p.teleport(arena.room(i));
            bar.addPlayer(p);
            for (int k = 0; k < 4; k++) p.getInventory().setItem(2 + k, pl.skillItem(cat[i], k));
            p.getInventory().setHeldItemSlot(2);
            U.title(p, "§c§l⚔ DÜELLO", cat[i].color + cat[i].label + " §7skilleri hazır", 2500);
        }
        msg(cat[0].color + cat[0].label + " §7(§e" + pls[0].getName() + "§7) §8vs " + cat[1].color + cat[1].label
                + " §7(§e" + pls[1].getName() + "§7)");
        later(30, this::riseBosses);
    }

    private void riseBosses() {
        int hp = pl.getConfig().getInt("boss-hp", 100);
        for (int i = 0; i < 2; i++) {
            boss[i] = new BossModel(arena.anchor(i), i == 0 ? 1 : -1, pl.skin(pls[i].getUniqueId()), hp,
                    "§f" + pls[i].getName() + "§7'in Bossu");
            boss[i].spawn();
            boss[i].busy = true;
        }
        later(6, () -> {
            for (BossModel b : boss) b.apply(BossModel.IDLE, 64);
        });
        BukkitRunnable rum = new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (cleaned || t >= 34) {
                    cancel();
                    return;
                }
                for (int i = 0; i < 2; i++) {
                    Location l = arena.anchor(i);
                    try {
                        l.getWorld().spawnParticle(Particle.BLOCK, l, 12, 1.2, 0.1, 1.2, 0.1,
                                Material.DEEPSLATE.createBlockData());
                    } catch (Exception ignored) {
                    }
                    for (Location s : arena.skullLocs(i)) U.fx(s, "soul_fire_flame", 3, 0.1, 0.02);
                    if (t % 4 == 0) U.play(l, "block.deepslate.break", 1.5f, 0.5f);
                }
                if (t == 0) U.play(arena.anchor(0), "entity.warden.emerge", 2f, 1f);
                t++;
            }
        };
        tasks.add(rum.runTaskTimer(pl, 0L, 2L));
        later(72, () -> {
            for (BossModel b : boss) {
                b.showHp();
                b.busy = false;
                U.play(b.chest(), "entity.ender_dragon.growl", 1.5f, 1.2f);
            }
            for (Player p : pls) U.title(p, "§c§lBOSSLAR GELDİ!", "§7İlk sıra: §e" + pls[0].getName(), 2000);
            tasks.add(Bukkit.getScheduler().runTaskTimer(pl, () -> {
                if (cleaned || state == State.END) return;
                for (BossModel b : boss) if (b != null) b.idleTick();
            }, 20L, 30L));
        });
        later(95, this::startTurn);
    }

    // ---------------- Sıra sistemi ----------------

    private void startTurn() {
        if (cleaned || state == State.END) return;
        state = State.TURN;
        turnLeft = turnSec;
        Player p = pls[turn];
        Player o = pls[1 - turn];
        U.title(p, "§a§lSIRA SENDE!", "§7Bir skill seç (" + turnSec + " sn)", 1500);
        U.ping(p, "entity.experience_orb.pickup", 1.5f);
        U.actionBar(o, "§7Sıra §e" + p.getName() + " §7oyuncusunda");
        msg("§e" + p.getName() + " §7oyuncusunun sırası! §8(" + turnSec + " sn)");
        updateBar();
        ticker = Bukkit.getScheduler().runTaskTimer(pl, this::turnTick, 20L, 20L);
        tasks.add(ticker);
    }

    private void turnTick() {
        if (state != State.TURN || cleaned) {
            if (ticker != null) ticker.cancel();
            return;
        }
        turnLeft--;
        if (turnLeft <= 0) {
            ticker.cancel();
            msg("§c" + pls[turn].getName() + " §7sırasını kullanmadı! §cSıra atlandı§7, sıra §e"
                    + pls[1 - turn].getName() + " §7oyuncusuna geçti.");
            turn = 1 - turn;
            startTurn();
            return;
        }
        updateBar();
        if (turnLeft <= 5) {
            U.actionBar(pls[turn], "§c⏳ " + turnLeft + " saniye kaldı!");
            U.ping(pls[turn], "block.note_block.hat", 1f);
        }
    }

    private void updateBar() {
        if (bar == null) return;
        bar.setTitle("§e⚔ Sıra: §f" + pls[turn].getName() + " §8| §c" + turnLeft + "sn");
        bar.setProgress(Math.max(0.0, Math.min(1.0, turnLeft / (double) turnSec)));
        bar.setColor(turnLeft <= 5 ? BarColor.RED : turnLeft <= 9 ? BarColor.YELLOW : BarColor.GREEN);
    }

    void onSkill(Player p, int k) {
        if (!inArena()) return;
        if (state == State.INTRO) {
            p.sendMessage(U.c(U.PREFIX + "§cDüello henüz başlamadı!"));
            return;
        }
        if (p != pls[turn]) {
            p.sendMessage(U.c(U.PREFIX + "§cŞu an sıra sende değil!"));
            return;
        }
        if (state != State.TURN || k < 0 || k > 3) return;
        if (ticker != null) ticker.cancel();
        state = State.ANIM;
        final int me = turn;
        final int op = 1 - turn;
        final Skills.Skill sk = cat[me].skills[k];
        msg("§e" + p.getName() + " §7bossuna " + cat[me].color + "§l" + sk.name() + " §7kullandırdı!");
        final BossModel b = boss[me];
        boss[0].busy = true;
        boss[1].busy = true;
        b.apply(BossModel.wind(sk.fx()), 10);
        later(10, () -> {
            b.apply(BossModel.strike(sk.fx()), 4);
            Effects.play(pl, sk, b, boss[op], () -> onHit(me, op, sk));
        });
    }

    private void onHit(int me, int op, Skills.Skill sk) {
        if (cleaned || state == State.END) return;
        final BossModel o = boss[op];
        o.hp -= sk.damage();
        o.updateHp();
        msg("§c" + pls[op].getName() + " §7bossu §c-" + sk.damage() + " can §8(" + Math.max(0, o.hp) + "/" + o.max + ")");
        if (o.hp <= 0) {
            finishFight(me);
            return;
        }
        o.apply(BossModel.HURT, 3);
        later(6, () -> o.apply(BossModel.IDLE, 10));
        later(8, () -> boss[me].apply(BossModel.IDLE, 10));
        later(35, () -> {
            boss[0].busy = false;
            boss[1].busy = false;
            turn = op;
            startTurn();
        });
    }

    // ---------------- Bitiş ----------------

    private void finishFight(int w) {
        state = State.END;
        if (bar != null) bar.removeAll();
        boss[1 - w].die(pl);
        boss[w].apply(BossModel.VICTORY, 14);
        U.title(pls[w], "§6§lKAZANDIN!", "§7Düelloyu kazandın", 3000);
        U.title(pls[1 - w], "§c§lKAYBETTİN", "§7Bossun yenildi", 3000);
        U.ping(pls[w], "entity.player.levelup", 1f);
        msg("§a§l" + pls[w].getName() + " §7düelloyu kazandı! §8(Bossu: " + boss[w].hp + " can kaldı)");
        later(110, this::cleanup);
    }

    void onQuit(Player q) {
        if (cleaned) return;
        Player o = pls[pls[0] == q ? 1 : 0];
        if (state == State.SELECT || state == State.INTRO) {
            o.sendMessage(U.c(U.PREFIX + "§e" + q.getName() + " §7oyundan çıktı, düello iptal edildi."));
        } else if (state != State.END) {
            o.sendMessage(U.c(U.PREFIX + "§e" + q.getName() + " §7oyundan çıktı. §aDüelloyu kazandın!"));
        }
        cleanup();
    }

    void cleanup() {
        if (cleaned) return;
        cleaned = true;
        state = State.END;
        for (BukkitTask t : tasks) t.cancel();
        if (ticker != null) ticker.cancel();
        for (BossModel b : boss) if (b != null) b.remove();
        for (Player p : pls) {
            p.closeInventory();
            restore(p);
        }
        if (bar != null) bar.removeAll();
        if (arena != null) {
            arena.clear();
            pl.freeArena(arena);
        }
        for (Player p : pls) pl.sessions.remove(p.getUniqueId());
    }

    private void restore(Player p) {
        Saved s = saved.get(p.getUniqueId());
        if (s == null) return;
        p.getInventory().clear();
        p.getInventory().setContents(s.inv());
        p.setGameMode(s.gm());
        p.teleport(s.loc());
    }
}
