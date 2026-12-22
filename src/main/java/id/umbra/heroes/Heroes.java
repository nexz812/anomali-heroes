package id.umbra.heroes;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Daftar karakter. Semua karakter orisinal buatan kita. */
public final class Heroes {
    public static final List<Hero> ALL = new ArrayList<>();
    private static final Map<String, Hero> BY_ID = new LinkedHashMap<>();

    private static PotionEffect passive(PotionEffectType t, int amp) {
        return new PotionEffect(t, 60, amp, true, false, false);
    }

    private static void add(Hero h) {
        ALL.add(h);
        BY_ID.put(h.id, h);
    }

    public static Hero get(String id) {
        return id == null ? null : BY_ID.get(id.toLowerCase());
    }

    static {
        add(new Hero("umbra", "Umbra", Role.ANTI_HERO, "Armor hidup dari bayangan",
                TextColor.color(0x19e6ff), Color.fromRGB(0x16, 0x0d, 0x2a), Material.NETHERITE_SWORD,
                List.of(
                        new Skill("Cambuk Tentakel", Material.ECHO_SHARD, 6, "Cambuk bayangan menarik musuh dalam 14 blok.", Abilities::tendrilWhip),
                        new Skill("Lompat Hampa", Material.ENDER_PEARL, 10, "Melompat jauh lalu menghantam tanah.", Abilities::voidLeap),
                        new Skill("Lonjakan Umbra", Material.NETHER_STAR, 40, "10 detik Kekuatan II, Kecepatan II, dan Pertahanan.", Abilities::umbraSurge)),
                List.of(passive(PotionEffectType.SPEED, 0), passive(PotionEffectType.JUMP_BOOST, 0)),
                Abilities::umbraAura));

        add(new Hero("pyra", "Pyra", Role.HERO, "Hero api yang tak kenal mundur",
                TextColor.color(0xff7a1a), Color.fromRGB(0xb0, 0x30, 0x14), Material.GOLDEN_SWORD,
                List.of(
                        new Skill("Bola Api", Material.FIRE_CHARGE, 4, "Melempar bola api yang meledak di sasaran.", Abilities::pyraFireball),
                        new Skill("Terjang Api", Material.BLAZE_POWDER, 8, "Menerjang maju dan membakar semua yang dilewati.", Abilities::flameDash),
                        new Skill("Inferno", Material.MAGMA_CREAM, 25, "Ledakan api melingkar yang melempar musuh.", Abilities::inferno)),
                List.of(passive(PotionEffectType.FIRE_RESISTANCE, 0)),
                Abilities::pyraAura));

        add(new Hero("volt", "Volt", Role.HERO, "Hero petir secepat kilat",
                TextColor.color(0xffe23a), Color.fromRGB(0x1c, 0x3a, 0x8a), Material.IRON_SWORD,
                List.of(
                        new Skill("Kilat Melesat", Material.LIGHTNING_ROD, 5, "Berpindah 10 blok seketika dan menyetrum yang dilewati.", Abilities::lightningDash),
                        new Skill("Petir Berantai", Material.AMETHYST_SHARD, 8, "Petir melompat antar musuh, sampai 5 sasaran.", Abilities::chainLightning),
                        new Skill("Panggil Badai", Material.TRIDENT, 28, "Menurunkan rentetan petir di area sasaran.", Abilities::stormCall)),
                List.of(passive(PotionEffectType.SPEED, 0)),
                Abilities::voltAura));

        add(new Hero("bastion", "Bastion", Role.HERO, "Hero perisai, tembok yang berjalan",
                TextColor.color(0xe5b93a), Color.fromRGB(0x2f, 0x6f, 0x78), Material.IRON_AXE,
                List.of(
                        new Skill("Tabrak Perisai", Material.SHIELD, 6, "Menerjang dan menghempaskan musuh di depan.", Abilities::shieldBash),
                        new Skill("Benteng", Material.IRON_CHESTPLATE, 20, "Pertahanan tinggi dan perisai penyerap selama 6 detik.", Abilities::bulwark),
                        new Skill("Gempa", Material.ANVIL, 22, "Menghantam tanah, melempar semua musuh di sekitar.", Abilities::quake)),
                List.of(passive(PotionEffectType.RESISTANCE, 0)),
                Abilities::bastionAura));
    }

    private Heroes() {}
}
