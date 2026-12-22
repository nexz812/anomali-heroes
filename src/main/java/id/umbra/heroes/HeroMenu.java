package id.umbra.heroes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.ArrayList;
import java.util.List;

/** Menu pemilihan karakter (27 slot, tiap karakter satu zirah berwarna). */
public final class HeroMenu implements InventoryHolder {
    private static final int OFF_SLOT = 22;
    private final Inventory inv;

    private HeroMenu() {
        inv = Bukkit.createInventory(this, 27, Component.text("Pilih karakter"));
    }

    @Override public Inventory getInventory() { return inv; }

    private static int slotFor(int index) { return 10 + index + (index > 6 ? 2 : 0); }

    public static void open(Player p) {
        HeroMenu m = new HeroMenu();
        for (int i = 0; i < Heroes.ALL.size() && i < 14; i++) m.inv.setItem(slotFor(i), icon(Heroes.ALL.get(i)));
        ItemStack off = new ItemStack(Material.BARRIER);
        ItemMeta om = off.getItemMeta();
        om.displayName(Component.text("Lepas karakter", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        off.setItemMeta(om);
        m.inv.setItem(OFF_SLOT, off);
        p.openInventory(m.inv);
    }

    private static ItemStack icon(Hero h) {
        ItemStack it = new ItemStack(Material.LEATHER_CHESTPLATE);
        LeatherArmorMeta m = (LeatherArmorMeta) it.getItemMeta();
        m.setColor(h.armor);
        m.displayName(Component.text(h.name, h.color).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text(h.role.label, h.role.color).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text(h.tagline, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        for (Skill s : h.skills) {
            lore.add(Component.text(s.name(), h.color).decoration(TextDecoration.ITALIC, false)
                    .append(Component.text("  " + s.cooldownSeconds() + "s", NamedTextColor.DARK_GRAY)));
            lore.add(Component.text(s.description(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        }
        lore.add(Component.empty());
        lore.add(Component.text("Klik untuk memilih", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
        m.lore(lore);
        m.addItemFlags(ItemFlag.values());
        it.setItemMeta(m);
        return it;
    }

    /** Dipanggil listener saat slot diklik. */
    public void click(Player p, int slot, HeroManager mgr) {
        if (slot == OFF_SLOT) {
            mgr.deselect(p);
            p.closeInventory();
            return;
        }
        for (int i = 0; i < Heroes.ALL.size() && i < 14; i++) {
            if (slotFor(i) == slot) {
                mgr.select(p, Heroes.ALL.get(i));
                p.closeInventory();
                return;
            }
        }
    }
}
