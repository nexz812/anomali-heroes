package id.umbra.heroes;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public enum Role {
    HERO("Hero", NamedTextColor.AQUA),
    VILLAIN("Villain", NamedTextColor.RED),
    ANTI_HERO("Anti-hero", NamedTextColor.LIGHT_PURPLE);

    public final String label;
    public final TextColor color;

    Role(String label, TextColor color) {
        this.label = label;
        this.color = color;
    }
}
