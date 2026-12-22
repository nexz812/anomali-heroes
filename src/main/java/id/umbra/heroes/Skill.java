package id.umbra.heroes;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/** Satu skill: nama, ikon item, jeda (detik), deskripsi, dan aksinya. */
public record Skill(String name, Material icon, int cooldownSeconds, String description, Consumer<Player> cast) {}
