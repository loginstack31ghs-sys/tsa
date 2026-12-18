package me.duelboss;

import org.bukkit.Material;

final class Skills {

    enum Fx { PROJECTILE, BEAM, RAIN, SPIKES, WAVE, SPIRAL }

    record Skill(String name, Material item, int damage, Fx fx, Material block,
                 String trail, String hit, String castSound, String hitSound, String desc) {
    }

    enum Category {
        BUZ("Buz", "§b", Material.BLUE_ICE,
                new Skill("Buz Oku", Material.SNOWBALL, 10, Fx.PROJECTILE, Material.PACKED_ICE,
                        "snowflake", "snowflake", "entity.snowball.throw", "block.glass.break",
                        "Rakip bossa buz oku fırlatır."),
                new Skill("Don Yağmuru", Material.PACKED_ICE, 13, Fx.RAIN, Material.PACKED_ICE,
                        "snowflake", "cloud", "entity.player.hurt_freeze", "block.glass.break",
                        "Gökten buz blokları yağdırır."),
                new Skill("Kristal Dikenler", Material.BLUE_ICE, 16, Fx.SPIKES, Material.BLUE_ICE,
                        "snowflake", "snowflake", "block.amethyst_block.break", "block.glass.break",
                        "Yerden buz dikenleri çıkarır."),
                new Skill("Mutlak Sıfır", Material.PRISMARINE_CRYSTALS, 20, Fx.BEAM, null,
                        "snowflake", "cloud", "block.beacon.activate", "block.glass.break",
                        "Dondurucu ışın fırlatır.")),
        ALEV("Alev", "§c", Material.MAGMA_BLOCK,
                new Skill("Ateş Topu", Material.FIRE_CHARGE, 11, Fx.PROJECTILE, Material.MAGMA_BLOCK,
                        "flame", "lava", "entity.blaze.shoot", "entity.generic.explode",
                        "Yanan bir ateş topu fırlatır."),
                new Skill("Magma Dalgası", Material.MAGMA_CREAM, 13, Fx.WAVE, Material.MAGMA_BLOCK,
                        "flame", "lava", "entity.iron_golem.attack", "entity.generic.explode",
                        "Yerden magma dalgası yollar."),
                new Skill("Meteor Yağmuru", Material.BLAZE_POWDER, 16, Fx.RAIN, Material.MAGMA_BLOCK,
                        "flame", "large_smoke", "entity.ghast.shoot", "entity.generic.explode",
                        "Gökten meteorlar düşürür."),
                new Skill("Cehennem Işını", Material.BLAZE_ROD, 20, Fx.BEAM, null,
                        "soul_fire_flame", "flame", "entity.ender_dragon.shoot", "entity.generic.explode",
                        "Cehennem ateşinden ışın atar.")),
        BOSLUK("Boşluk", "§5", Material.CRYING_OBSIDIAN,
                new Skill("Gölge Küresi", Material.ECHO_SHARD, 10, Fx.PROJECTILE, Material.OBSIDIAN,
                        "squid_ink", "large_smoke", "entity.wither.shoot", "entity.generic.explode",
                        "Karanlık bir küre fırlatır."),
                new Skill("Kara Delik", Material.CRYING_OBSIDIAN, 15, Fx.SPIRAL, Material.BLACK_CONCRETE,
                        "portal", "reverse_portal", "entity.enderman.teleport", "entity.wither.break_block",
                        "Rakibi içine çeken kara delik açar."),
                new Skill("Ruh Çığlığı", Material.SCULK, 13, Fx.WAVE, Material.SCULK,
                        "sculk_soul", "soul", "block.sculk_shrieker.shriek", "entity.warden.attack_impact",
                        "Zemin boyunca ruh dalgası yollar."),
                new Skill("Hiçlik Işını", Material.ENDER_EYE, 20, Fx.BEAM, null,
                        "portal", "squid_ink", "entity.ender_dragon.growl", "entity.generic.explode",
                        "Boşluğun ışınını salar.")),
        UZAY("Uzay", "§d", Material.NETHER_STAR,
                new Skill("Yıldız Oku", Material.FIREWORK_STAR, 10, Fx.PROJECTILE, Material.GLOWSTONE,
                        "end_rod", "firework", "entity.firework_rocket.launch", "entity.firework_rocket.blast",
                        "Parlayan yıldız fırlatır."),
                new Skill("Meteor Çarpması", Material.NETHERITE_SCRAP, 16, Fx.RAIN, Material.BLACKSTONE,
                        "end_rod", "poof", "entity.lightning_bolt.thunder", "entity.generic.explode",
                        "Uzaydan kaya düşürür."),
                new Skill("Kozmik Işın", Material.END_ROD, 19, Fx.BEAM, null,
                        "end_rod", "firework", "block.beacon.power_select", "entity.firework_rocket.large_blast",
                        "Kozmik enerji ışını atar."),
                new Skill("Süpernova", Material.NETHER_STAR, 22, Fx.SPIRAL, Material.SEA_LANTERN,
                        "end_rod", "explosion", "block.end_portal.spawn", "entity.generic.explode",
                        "Yıldız patlaması yaratır."));

        final String label;
        final String color;
        final Material icon;
        final Skill[] skills;

        Category(String label, String color, Material icon, Skill... skills) {
            this.label = label;
            this.color = color;
            this.icon = icon;
            this.skills = skills;
        }
    }

    record Skin(String name, Material icon, String desc) {
    }

    static final Skin[] SKINS = {
            new Skin("Kemik Golemi", Material.BONE_BLOCK, "Klasik iskelet golemi. (Herkeste var)"),
            new Skin("Magma Golem", Material.MAGMA_BLOCK, "Boynuzlu, magma zırhlı titan."),
            new Skin("Ender Hayalet", Material.CRYING_OBSIDIAN, "Ametist taçlı uzay-boşluk golemi.")
    };
}
