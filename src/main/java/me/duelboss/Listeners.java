package me.duelboss;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

final class Listeners implements Listener {
    private final DuelPlugin pl;

    Listeners(DuelPlugin pl) {
        this.pl = pl;
    }

    private DuelSession fighting(Player p) {
        DuelSession s = pl.sessions.get(p.getUniqueId());
        return s != null && s.inArena() ? s : null;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        DuelSession s = fighting(e.getPlayer());
        if (s == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() == Action.PHYSICAL) return;
        ItemStack it = e.getItem();
        if (it == null || !it.hasItemMeta()) return;
        Integer k = it.getItemMeta().getPersistentDataContainer().get(pl.skillKey, PersistentDataType.INTEGER);
        if (k == null) return;
        s.onSkill(e.getPlayer(), k);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (top.getHolder() instanceof Menus.SelectHolder sh) {
            e.setCancelled(true);
            if (e.getClickedInventory() != top) return;
            for (int i = 0; i < Menus.CAT_SLOTS.length; i++) {
                if (e.getSlot() == Menus.CAT_SLOTS[i]) {
                    sh.session.select(sh.idx, i);
                    return;
                }
            }
            return;
        }
        if (top.getHolder() instanceof Menus.SkinHolder) {
            e.setCancelled(true);
            if (e.getClickedInventory() != top || !(e.getWhoClicked() instanceof Player p)) return;
            for (int i = 0; i < Menus.SKIN_SLOTS.length; i++) {
                if (e.getSlot() == Menus.SKIN_SLOTS[i]) {
                    pl.setSkin(p.getUniqueId(), i);
                    p.sendMessage(U.c(U.PREFIX + "Boss görünümün: §f§l" + Skills.SKINS[i].name()
                            + " §7— sonraki düellolarda bu görünümle gelecek."));
                    U.ping(p, "entity.experience_orb.pickup", 1.3f);
                    Menus.refreshSkin(pl, p, top);
                    return;
                }
            }
            return;
        }
        if (e.getWhoClicked() instanceof Player p && fighting(p) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (top.getHolder() instanceof Menus.SelectHolder || top.getHolder() instanceof Menus.SkinHolder) {
            e.setCancelled(true);
        } else if (e.getWhoClicked() instanceof Player p && fighting(p) != null) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menus.SelectHolder h)) return;
        DuelSession s = h.session;
        if (s.state != DuelSession.State.SELECT || s.cat[h.idx] != null || !pl.isEnabled()) return;
        Player p = (Player) e.getPlayer();
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (s.state == DuelSession.State.SELECT && s.cat[h.idx] == null && p.isOnline() && !s.cleaned) {
                Menus.openSelect(s, h.idx);
            }
        }, 2L);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (fighting(e.getPlayer()) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (fighting(e.getPlayer()) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (fighting(e.getPlayer()) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (fighting(e.getPlayer()) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && fighting(p) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p && fighting(p) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent e) {
        if (fighting(e.getPlayer()) == null) return;
        String m = e.getMessage().toLowerCase();
        if (m.startsWith("/duel")) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage(U.c(U.PREFIX + "§cDüello sırasında komut kullanamazsın."));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pl.requests.remove(e.getPlayer().getUniqueId());
        DuelSession s = pl.sessions.get(e.getPlayer().getUniqueId());
        if (s != null) s.onQuit(e.getPlayer());
    }
}
