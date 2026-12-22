package id.umbra.heroes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Mengelola karakter aktif, kit item, jeda skill, HUD, dan penyimpanan inventaris asli pemain. */
public final class HeroManager {
    private final UmbraHeroes plugin;
    private final Map<UUID, Hero> active = new HashMap<>();
    private final Map<UUID, long[]> cooldowns = new HashMap<>();
    private final File snapDir;
    public final NamespacedKey KIT, SKILL;

    public HeroManager(UmbraHeroes plugin) {
        this.plugin = plugin;
        this.KIT = new NamespacedKey(plugin, "kit");
        this.SKILL = new NamespacedKey(plugin, "skill");
        this.snapDir = new File(plugin.getDataFolder(), "snapshots");
        snapDir.mkdirs();
        startTasks();
    }

    public Hero get(Player p) { return active.get(p.getUniqueId()); }
    public boolean isActive(Player p) { return active.containsKey(p.getUniqueId()); }

    public boolean isKit(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return false;
        return it.getItemMeta().getPersistentDataContainer().has(KIT, PersistentDataType.BYTE);
    }

    public int skillIndex(ItemStack it) {
        if (!isKit(it)) return -1;
        Integer i = it.getItemMeta().getPersistentDataContainer().get(SKILL, PersistentDataType.INTEGER);
        return i == null ? -1 : i;
    }

    // ------------------------------------------------------------ pilih / lepas

    public void select(Player p, Hero h) {
        UUID id = p.getUniqueId();
        if (!active.containsKey(id)) saveSnapshot(p);
        else removePassives(p, active.get(id));
        PlayerInventory inv = p.getInventory();
        inv.clear();
        inv.setItem(0, weaponItem(h));
        for (int i = 0; i < h.skills.size(); i++) inv.setItem(i + 1, skillItem(h, i));
        inv.setHelmet(armorPiece(h, Material.LEATHER_HELMET, "Helm"));
        inv.setChestplate(armorPiece(h, Material.LEATHER_CHESTPLATE, "Zirah"));
        inv.setLeggings(armorPiece(h, Material.LEATHER_LEGGINGS, "Celana"));
        inv.setBoots(armorPiece(h, Material.LEATHER_BOOTS, "Sepatu"));
        inv.setHeldItemSlot(0);
        active.put(id, h);
        cooldowns.put(id, new long[3]);
        applyPassives(p, h);
        p.sendMessage(Component.text("Kamu sekarang ", NamedTextColor.GRAY)
                .append(Component.text(h.name, h.color))
                .append(Component.text(" (" + h.role.label + "). Klik kanan item 2-4 untuk memakai skill.", NamedTextColor.GRAY)));
        p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1f, 1f);
    }

    public void deselect(Player p) {
        UUID id = p.getUniqueId();
        Hero h = active.remove(id);
        if (h == null) return;
        cooldowns.remove(id);
        removePassives(p, h);
        restoreSnapshot(p);
    }

    public void deselectAll() {
        for (Player p : new ArrayList<>(Bukkit.getOnlinePlayers())) deselect(p);
    }

    // ------------------------------------------------------------ skill

    public void cast(Player p, int idx) {
        Hero h = active.get(p.getUniqueId());
        long[] cd = cooldowns.get(p.getUniqueId());
        if (h == null || cd == null || idx < 0 || idx >= h.skills.size()) return;
        long now = System.currentTimeMillis();
        if (cd[idx] > now) {
            long left = (long) Math.ceil((cd[idx] - now) / 1000.0);
            p.sendActionBar(Component.text(h.skills.get(idx).name() + " masih jeda " + left + " dtk", NamedTextColor.RED));
            return;
        }
        Skill s = h.skills.get(idx);
        double mult = plugin.getConfig().getDouble("cooldown-multiplier", 1.0);
        cd[idx] = now + (long) (s.cooldownSeconds() * 1000L * mult);
        try {
            s.cast().accept(p);
        } catch (Exception ex) {
            plugin.getLogger().log(Level.WARNING, "Skill " + s.name() + " gagal", ex);
        }
    }

    // ------------------------------------------------------------ item

    private ItemStack weaponItem(Hero h) {
        ItemStack it = new ItemStack(h.weapon);
        ItemMeta m = it.getItemMeta();
        m.displayName(Component.text("Senjata " + h.name, h.color).decoration(TextDecoration.ITALIC, false));
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.values());
        m.getPersistentDataContainer().set(KIT, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack skillItem(Hero h, int i) {
        Skill s = h.skills.get(i);
        ItemStack it = new ItemStack(s.icon());
        ItemMeta m = it.getItemMeta();
        m.displayName(Component.text("[" + (i + 1) + "] " + s.name(), h.color).decoration(TextDecoration.ITALIC, false));
        m.lore(List.of(
                Component.text(s.description(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("Klik kanan  |  jeda " + s.cooldownSeconds() + " dtk", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false)));
        m.setEnchantmentGlintOverride(true);
        m.addItemFlags(ItemFlag.values());
        m.getPersistentDataContainer().set(KIT, PersistentDataType.BYTE, (byte) 1);
        m.getPersistentDataContainer().set(SKILL, PersistentDataType.INTEGER, i);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack armorPiece(Hero h, Material mat, String label) {
        ItemStack it = new ItemStack(mat);
        LeatherArmorMeta m = (LeatherArmorMeta) it.getItemMeta();
        m.setColor(h.armor);
        m.displayName(Component.text(label + " " + h.name, h.color).decoration(TextDecoration.ITALIC, false));
        m.setUnbreakable(true);
        m.setEnchantmentGlintOverride(true);
        m.addItemFlags(ItemFlag.values());
        m.getPersistentDataContainer().set(KIT, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    // ------------------------------------------------------------ passif + HUD

    private void applyPassives(Player p, Hero h) {
        for (PotionEffect e : h.passives) p.addPotionEffect(e);
    }

    private void removePassives(Player p, Hero h) {
        for (PotionEffect e : h.passives) p.removePotionEffect(e.getType());
    }

    private void startTasks() {
        new BukkitRunnable() {
            int tick = 0;
            @Override public void run() {
                tick += 2;
                long now = System.currentTimeMillis();
                for (Map.Entry<UUID, Hero> en : active.entrySet()) {
                    Player p = Bukkit.getPlayer(en.getKey());
                    if (p == null || !p.isOnline()) continue;
                    Hero h = en.getValue();
                    if (tick % 10 == 0) h.aura.accept(p);
                    if (tick % 20 == 0) applyPassives(p, h);
                    if (tick % 4 == 0) hud(p, h, now);
                }
            }
        }.runTaskTimer(plugin, 2L, 2L);
    }

    private void hud(Player p, Hero h, long now) {
        long[] cd = cooldowns.get(p.getUniqueId());
        if (cd == null) return;
        Component bar = Component.empty();
        for (int i = 0; i < h.skills.size(); i++) {
            long left = cd[i] - now;
            String label = "[" + (i + 1) + "] " + h.skills.get(i).name();
            bar = bar.append(Component.text(label, left > 0 ? NamedTextColor.RED : NamedTextColor.GREEN));
            bar = bar.append(Component.text(left > 0 ? " " + (long) Math.ceil(left / 1000.0) + "s    " : "    ", NamedTextColor.GRAY));
        }
        p.sendActionBar(bar);
    }

    // ------------------------------------------------------------ simpan / pulihkan inventaris

    private File snapFile(UUID id) { return new File(snapDir, id + ".yml"); }

    public boolean hasPendingSnapshot(Player p) { return snapFile(p.getUniqueId()).exists(); }

    private void saveSnapshot(Player p) {
        YamlConfiguration y = new YamlConfiguration();
        y.set("contents", Arrays.asList(p.getInventory().getContents()));
        try {
            y.save(snapFile(p.getUniqueId()));
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Gagal menyimpan inventaris " + p.getName(), e);
        }
    }

    public void restoreSnapshot(Player p) {
        File f = snapFile(p.getUniqueId());
        PlayerInventory inv = p.getInventory();
        inv.clear();
        if (!f.exists()) return;
        List<?> list = YamlConfiguration.loadConfiguration(f).getList("contents");
        if (list != null) {
            ItemStack[] arr = new ItemStack[list.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = list.get(i) instanceof ItemStack s ? s : null;
            inv.setContents(arr);
        }
        f.delete();
    }
}
