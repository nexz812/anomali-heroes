package id.umbra.heroes;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

import java.util.List;
import java.util.function.Consumer;

/** Data satu karakter. Tambah karakter baru cukup dengan membuat objek ini di Heroes.java. */
public final class Hero {
    public final String id, name, tagline;
    public final Role role;
    public final TextColor color;
    public final Color armor;
    public final Material weapon;
    public final List<Skill> skills;
    public final List<PotionEffect> passives;
    public final Consumer<Player> aura;

    public Hero(String id, String name, Role role, String tagline, TextColor color, Color armor,
                Material weapon, List<Skill> skills, List<PotionEffect> passives, Consumer<Player> aura) {
        this.id = id; this.name = name; this.role = role; this.tagline = tagline; this.color = color;
        this.armor = armor; this.weapon = weapon; this.skills = skills; this.passives = passives; this.aura = aura;
    }
}
