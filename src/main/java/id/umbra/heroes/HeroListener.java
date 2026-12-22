package id.umbra.heroes;

import org.bukkit.Bukkit;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class HeroListener implements Listener {
    private final UmbraHeroes plugin;
    private final HeroManager mgr;

    public HeroListener(UmbraHeroes plugin, HeroManager mgr) {
        this.plugin = plugin;
        this.mgr = mgr;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        if (!mgr.isActive(p)) return;
        int idx = mgr.skillIndex(e.getItem());
        if (idx < 0) return;
        e.setCancelled(true);
        mgr.cast(p, idx);
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof Fireball f)) return;
        if (!Abilities.fireballs.remove(f.getUniqueId())) return;
        if (f.getShooter() instanceof Player owner) Abilities.fireballHit(f, owner);
        f.remove();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL && Abilities.noFall.contains(e.getEntity().getUniqueId())) {
            e.setCancelled(true);
        }
    }

    // Item kit tidak boleh dibuang, dipindah, atau ditukar ke tangan kiri.

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getInventory().getHolder() instanceof HeroMenu menu) {
            e.setCancelled(true);
            if (e.getClickedInventory() == e.getInventory()) menu.click(p, e.getSlot(), mgr);
            return;
        }
        if (!mgr.isActive(p)) return;
        boolean kit = mgr.isKit(e.getCurrentItem()) || mgr.isKit(e.getCursor());
        if (!kit && e.getClick() == ClickType.NUMBER_KEY) kit = mgr.isKit(p.getInventory().getItem(e.getHotbarButton()));
        if (!kit && e.getClick() == ClickType.SWAP_OFFHAND) kit = true;
        if (kit) e.setCancelled(true);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof HeroMenu) { e.setCancelled(true); return; }
        if (e.getWhoClicked() instanceof Player p && mgr.isActive(p) && mgr.isKit(e.getOldCursor())) e.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (mgr.isKit(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (mgr.isActive(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (!mgr.isActive(e.getEntity())) return;
        e.setKeepInventory(true);
        e.getDrops().clear();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        mgr.deselect(e.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        // Jika server sempat mati saat pemain memakai karakter, kembalikan inventaris aslinya.
        if (!mgr.isActive(p) && mgr.hasPendingSnapshot(p)) {
            Bukkit.getScheduler().runTask(plugin, () -> mgr.restoreSnapshot(p));
        }
    }
}
