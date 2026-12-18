package me.duelboss;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

final class U {
    static final String PREFIX = "§8[§c⚔ Duel§8] §7";

    /** Spigot'ta yazılar düz § renk kodlu String'tir. */
    static String c(String s) {
        return s;
    }

    /** Item adı/lore için italik'i kapatır. */
    static String item(String s) {
        return "§r" + s;
    }

    static Particle particle(String key) {
        Particle p = null;
        try {
            p = Registry.PARTICLE_TYPE.get(NamespacedKey.minecraft(key));
        } catch (Exception ignored) {
        }
        return p == null ? Particle.CRIT : p;
    }

    static Sound sound(String key) {
        try {
            return Registry.SOUNDS.get(NamespacedKey.minecraft(key));
        } catch (Exception e) {
            return null;
        }
    }

    static void play(Location l, String key, float vol, float pitch) {
        Sound s = sound(key);
        if (s != null && l.getWorld() != null) l.getWorld().playSound(l, s, vol, pitch);
    }

    static void ping(Player p, String key, float pitch) {
        Sound s = sound(key);
        if (s != null) p.playSound(p.getLocation(), s, 1f, pitch);
    }

    static void fx(Location l, String key, int count, double spread, double speed) {
        try {
            l.getWorld().spawnParticle(particle(key), l, count, spread, spread, spread, speed);
        } catch (Exception ignored) {
        }
    }

    static void title(Player p, String t, String sub, int stayMs) {
        p.sendTitle(t, sub, 4, Math.max(1, stayMs / 50), 6);
    }

    static void actionBar(Player p, String msg) {
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(msg));
    }
}
