package me.duelboss;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

final class Menus {

    static final class SelectHolder implements InventoryHolder {
        final DuelSession session;
        final int idx;
        Inventory inv;

        SelectHolder(DuelSession session, int idx) {
            this.session = session;
            this.idx = idx;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    static final class SkinHolder implements InventoryHolder {
        Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    static final int[] CAT_SLOTS = {10, 12, 14, 16};
    static final int[] SKIN_SLOTS = {11, 13, 15};

    static ItemStack named(Material m, String name, boolean glow, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta mt = it.getItemMeta();
        mt.setDisplayName(U.item(name));
        if (!lore.isEmpty()) mt.setLore(lore.stream().map(U::item).toList());
        if (glow) mt.setEnchantmentGlintOverride(true);
        it.setItemMeta(mt);
        return it;
    }

    private static void fill(Inventory inv) {
        ItemStack pane = named(Material.GRAY_STAINED_GLASS_PANE, " ", false, List.of());
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
    }

    // ---------- Kategori seçimi ----------

    static void openSelect(DuelSession s, int i) {
        SelectHolder h = new SelectHolder(s, i);
        Inventory inv = Bukkit.createInventory(h, 27, U.c("§8⚔ §lSkill Kategorisi Seç"));
        h.inv = inv;
        s.menu[i] = h;
        fill(inv);
        refreshSelect(s, i);
        s.pls[i].openInventory(inv);
    }

    static void refreshSelect(DuelSession s, int i) {
        SelectHolder h = s.menu[i];
        if (h == null || h.inv == null) return;
        Inventory inv = h.inv;
        boolean mine = s.cat[i] != null;
        boolean opp = s.cat[1 - i] != null;
        Skills.Category[] cats = Skills.Category.values();
        for (int c = 0; c < cats.length; c++) {
            Skills.Category cat = cats[c];
            List<String> lore = new ArrayList<>();
            for (Skills.Skill sk : cat.skills) lore.add("§7• §f" + sk.name() + " §8(§c" + sk.damage() + "§8)");
            lore.add("");
            if (!mine) lore.add("§eTıkla ve seç!");
            else if (s.cat[i] == cat) lore.add("§a✔ Seçtin");
            else lore.add("§8Seçim yapıldı");
            inv.setItem(CAT_SLOTS[c], named(cat.icon, cat.color + "§l" + cat.label, s.cat[i] == cat, lore));
        }
        inv.setItem(4, named(Material.PAPER,
                mine ? "§aSeçimin: " + s.cat[i].color + s.cat[i].label : "§eBir kategori seç!", false,
                List.of(opp ? "§aRakip seçimini yaptı." : "§7Rakip seçiyor...")));
        ItemStack clock = named(Material.CLOCK, "§eKalan Süre: §c" + s.selLeft + "sn", false,
                List.of("§7Süre dolunca rastgele kategori verilir."));
        clock.setAmount(Math.max(1, Math.min(64, s.selLeft)));
        inv.setItem(22, clock);
    }

    // ---------- Skin menüsü (/boss) ----------

    static void openSkin(DuelPlugin pl, Player p) {
        SkinHolder h = new SkinHolder();
        Inventory inv = Bukkit.createInventory(h, 27, U.c("§8☠ §lBoss Görünümü"));
        h.inv = inv;
        refreshSkin(pl, p, inv);
        p.openInventory(inv);
    }

    static void refreshSkin(DuelPlugin pl, Player p, Inventory inv) {
        fill(inv);
        int cur = pl.skin(p.getUniqueId());
        for (int k = 0; k < Skills.SKINS.length; k++) {
            Skills.Skin sk = Skills.SKINS[k];
            inv.setItem(SKIN_SLOTS[k], named(sk.icon(), "§f§l" + sk.name(), cur == k,
                    List.of("§7" + sk.desc(), "", cur == k ? "§a✔ Seçili" : "§eTıkla ve seç")));
        }
    }
}
