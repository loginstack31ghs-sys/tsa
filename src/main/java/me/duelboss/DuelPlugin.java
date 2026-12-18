package me.duelboss;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class DuelPlugin extends JavaPlugin {

    record Request(UUID from, long expires) {
    }

    final Map<UUID, DuelSession> sessions = new HashMap<>();
    final Map<UUID, Request> requests = new HashMap<>();
    private final Set<Integer> usedSlots = new HashSet<>();
    private World arenaWorld;
    NamespacedKey skillKey;
    private YamlConfiguration skinData;
    private File skinFile;

    /** Boş (void) dünya üreticisi. */
    public static final class VoidGen extends ChunkGenerator {
        @Override
        public Location getFixedSpawnLocation(World world, Random random) {
            return new Location(world, 0.5, 101, 0.5);
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        skillKey = new NamespacedKey(this, "skill");
        skinFile = new File(getDataFolder(), "skins.yml");
        skinData = YamlConfiguration.loadConfiguration(skinFile);
        Bukkit.getPluginManager().registerEvents(new Listeners(this), this);
        getLogger().info("BossDuel aktif.");
    }

    @Override
    public void onDisable() {
        for (DuelSession s : new ArrayList<>(new LinkedHashSet<>(sessions.values()))) s.cleanup();
        sessions.clear();
    }

    // ---------- Skin verisi ----------

    int skin(UUID id) {
        int v = skinData.getInt(id.toString(), 0);
        return v >= 0 && v < Skills.SKINS.length ? v : 0;
    }

    void setSkin(UUID id, int skin) {
        skinData.set(id.toString(), skin);
        try {
            skinData.save(skinFile);
        } catch (IOException e) {
            getLogger().warning("skins.yml kaydedilemedi: " + e.getMessage());
        }
    }

    // ---------- Arena ----------

    World arenaWorld() {
        if (arenaWorld == null) {
            World w = Bukkit.getWorld("duel_arena");
            if (w == null) {
                WorldCreator wc = new WorldCreator("duel_arena");
                wc.generator(new VoidGen());
                wc.generateStructures(false);
                w = wc.createWorld();
            }
            if (w == null) return null;
            w.setDifficulty(Difficulty.PEACEFUL);
            w.setSpawnFlags(false, false);
            arenaWorld = w;
        }
        return arenaWorld;
    }

    Arena allocArena() {
        World w = arenaWorld();
        if (w == null) return null;
        int slot = 0;
        while (usedSlots.contains(slot)) slot++;
        usedSlots.add(slot);
        return new Arena(w, slot);
    }

    void freeArena(Arena a) {
        usedSlots.remove(a.slot);
    }

    ItemStack skillItem(Skills.Category c, int k) {
        Skills.Skill s = c.skills[k];
        ItemStack it = new ItemStack(s.item());
        ItemMeta m = it.getItemMeta();
        m.setDisplayName(U.item(c.color + "§l" + s.name()));
        m.setLore(List.of(U.item("§7" + s.desc()), U.item(" "), U.item("§7Hasar: §c" + s.damage()),
                U.item("§eSağ tık ile kullan")));
        m.getPersistentDataContainer().set(skillKey, PersistentDataType.INTEGER, k);
        m.setEnchantmentGlintOverride(true);
        it.setItemMeta(m);
        return it;
    }

    // ---------- Komutlar ----------

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Bu komut sadece oyuncular içindir.");
            return true;
        }
        if (cmd.getName().equalsIgnoreCase("boss")) {
            if (sessions.containsKey(p.getUniqueId())) {
                p.sendMessage(U.c(U.PREFIX + "§cDüello sırasında boss görünümü değiştirilemez."));
            } else {
                Menus.openSkin(this, p);
            }
            return true;
        }
        duel(p, args);
        return true;
    }

    private void duel(Player p, String[] a) {
        if (a.length == 0) {
            p.sendMessage(U.c(U.PREFIX + "Kullanım: §e/duel <oyuncu> §7| §e/duel onay §7| §e/duel red"));
            return;
        }
        String sub = a[0].toLowerCase();
        if (sub.equals("onay") || sub.equals("kabul")) {
            accept(p);
            return;
        }
        if (sub.equals("red") || sub.equals("reddet")) {
            Request r = requests.remove(p.getUniqueId());
            if (r == null) {
                p.sendMessage(U.c(U.PREFIX + "§cBekleyen düello isteğin yok."));
                return;
            }
            p.sendMessage(U.c(U.PREFIX + "Düello isteğini reddettin."));
            Player from = Bukkit.getPlayer(r.from());
            if (from != null) from.sendMessage(U.c(U.PREFIX + "§e" + p.getName() + " §7düello isteğini reddetti."));
            return;
        }
        Player t = Bukkit.getPlayerExact(a[0]);
        if (t == null) {
            p.sendMessage(U.c(U.PREFIX + "§cOyuncu bulunamadı."));
            return;
        }
        if (t == p) {
            p.sendMessage(U.c(U.PREFIX + "§cKendinle düello yapamazsın."));
            return;
        }
        if (sessions.containsKey(p.getUniqueId()) || sessions.containsKey(t.getUniqueId())) {
            p.sendMessage(U.c(U.PREFIX + "§cOyunculardan biri zaten düelloda."));
            return;
        }
        int sec = getConfig().getInt("request-seconds", 30);
        Request rq = new Request(p.getUniqueId(), System.currentTimeMillis() + sec * 1000L);
        requests.put(t.getUniqueId(), rq);
        p.sendMessage(U.c(U.PREFIX + "§e" + t.getName() + " §7oyuncusuna düello isteği gönderildi. §8(" + sec + " sn)"));
        TextComponent msg = new TextComponent(TextComponent.fromLegacyText(U.PREFIX + "§e" + p.getName()
                + " §7sana düello isteği gönderdi! Kabul etmek için sohbete §a§l/duel onay §7yaz. "));
        TextComponent yes = new TextComponent("[KABUL ET]");
        yes.setColor(ChatColor.GREEN);
        yes.setBold(true);
        yes.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duel onay"));
        TextComponent no = new TextComponent("[REDDET]");
        no.setColor(ChatColor.RED);
        no.setBold(true);
        no.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duel red"));
        msg.addExtra(yes);
        msg.addExtra(" ");
        msg.addExtra(no);
        t.spigot().sendMessage(msg);
        U.ping(t, "block.note_block.pling", 1.5f);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (requests.get(t.getUniqueId()) == rq) {
                requests.remove(t.getUniqueId());
                if (p.isOnline()) p.sendMessage(U.c(U.PREFIX + "§e" + t.getName() + " §7isteğe cevap vermedi, istek süresi doldu."));
            }
        }, sec * 20L + 5L);
    }

    private void accept(Player p) {
        Request r = requests.remove(p.getUniqueId());
        if (r == null || System.currentTimeMillis() > r.expires()) {
            p.sendMessage(U.c(U.PREFIX + "§cBekleyen düello isteğin yok."));
            return;
        }
        Player from = Bukkit.getPlayer(r.from());
        if (from == null || !from.isOnline()) {
            p.sendMessage(U.c(U.PREFIX + "§cİstek gönderen oyuncu artık çevrimdışı."));
            return;
        }
        if (sessions.containsKey(p.getUniqueId()) || sessions.containsKey(from.getUniqueId())) {
            p.sendMessage(U.c(U.PREFIX + "§cOyunculardan biri zaten düelloda."));
            return;
        }
        DuelSession s = new DuelSession(this, new Player[]{from, p});
        sessions.put(from.getUniqueId(), s);
        sessions.put(p.getUniqueId(), s);
        s.begin();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!cmd.getName().equalsIgnoreCase("duel") || args.length != 1) return out;
        String pre = args[0].toLowerCase();
        List<String> all = new ArrayList<>(List.of("onay", "red"));
        for (Player o : Bukkit.getOnlinePlayers()) if (o != sender) all.add(o.getName());
        for (String s : all) if (s.toLowerCase().startsWith(pre)) out.add(s);
        return out;
    }
}
