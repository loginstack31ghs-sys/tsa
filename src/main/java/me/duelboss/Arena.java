package me.duelboss;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Rotatable;

import java.util.ArrayList;
import java.util.List;

/** Düz arena + iki kırmızı camlı oda. Her düello kendi slotunda (X ekseninde 64 blok arayla) kurulur. */
final class Arena {
    static final int FY = 100; // zemin üst blok Y'si

    private final World w;
    final int slot;
    private final int ox;

    Arena(World w, int slot) {
        this.w = w;
        this.slot = slot;
        this.ox = slot * 64;
    }

    World world() {
        return w;
    }

    /** i=0: sol boss (+X'e bakar), i=1: sağ boss (-X'e bakar) */
    Location anchor(int i) {
        return new Location(w, ox + 0.5 + (i == 0 ? -4 : 4), FY + 1, 0.0);
    }

    Location room(int i) {
        return new Location(w, ox + 0.5, FY + 1, i == 0 ? -8.5 : 8.5, i == 0 ? 0f : 180f, 12f);
    }

    private int bossBlockX(int i) {
        return ox + (i == 0 ? -4 : 4);
    }

    private List<int[]> skullSpots(int i) {
        int bx = bossBlockX(i);
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{bx - 2, 3});
        l.add(new int[]{bx + 2, 3});
        l.add(new int[]{bx - 2, -3});
        l.add(new int[]{bx + 2, -3});
        l.add(new int[]{bx, 4});
        l.add(new int[]{bx, -4});
        return l;
    }

    List<Location> skullLocs(int i) {
        List<Location> l = new ArrayList<>();
        for (int[] s : skullSpots(i)) l.add(new Location(w, s[0] + 0.5, FY + 1.4, s[1] + 0.5));
        return l;
    }

    private void set(int x, int y, int z, Material m) {
        w.getBlockAt(x, y, z).setType(m, false);
    }

    void build() {
        for (int x = ox - 12; x <= ox + 12; x++) {
            for (int z = -12; z <= 12; z++) {
                int dx = x - ox;
                boolean edge = Math.abs(dx) == 12 || Math.abs(z) == 12;
                for (int y = FY - 7; y <= FY; y++) {
                    Material m;
                    if (y < FY) m = Material.DEEPSLATE;
                    else if (edge) m = Material.POLISHED_BLACKSTONE_BRICKS;
                    else if (Math.floorMod(dx, 6) == 3 && Math.floorMod(z, 6) == 3) m = Material.SEA_LANTERN;
                    else m = ((dx + z) & 1) == 0 ? Material.POLISHED_DEEPSLATE : Material.DEEPSLATE_TILES;
                    set(x, y, z, m);
                }
            }
        }
        for (int sx = -12; sx <= 12; sx += 24) {
            for (int sz = -12; sz <= 12; sz += 24) {
                for (int y = FY + 1; y <= FY + 6; y++) set(ox + sx, y, sz, Material.POLISHED_BLACKSTONE_BRICKS);
                set(ox + sx, FY + 7, sz, Material.SEA_LANTERN);
            }
        }
        buildRoom(-10);
        buildRoom(7);
        Rotatable skull = (Rotatable) Material.SKELETON_SKULL.createBlockData();
        for (int i = 0; i < 2; i++) {
            for (int[] s : skullSpots(i)) {
                skull.setRotation(s[1] < 0 ? BlockFace.SOUTH : BlockFace.NORTH);
                w.getBlockAt(s[0], FY + 1, s[1]).setBlockData(skull, false);
            }
        }
    }

    /** zi: odanın iç alanının ilk z bloğu (3 blok derinlik). */
    private void buildRoom(int zi) {
        for (int x = ox - 2; x <= ox + 2; x++) {
            for (int z = zi - 1; z <= zi + 3; z++) {
                for (int y = FY + 1; y <= FY + 4; y++) {
                    boolean wall = x == ox - 2 || x == ox + 2 || z == zi - 1 || z == zi + 3 || y == FY + 4;
                    if (wall) set(x, y, z, Material.RED_STAINED_GLASS);
                }
            }
        }
    }

    void clear() {
        for (int x = ox - 13; x <= ox + 13; x++) {
            for (int z = -13; z <= 13; z++) {
                for (int y = FY - 8; y <= FY + 9; y++) {
                    if (w.getBlockAt(x, y, z).getType() != Material.AIR) set(x, y, z, Material.AIR);
                }
            }
        }
    }
}
