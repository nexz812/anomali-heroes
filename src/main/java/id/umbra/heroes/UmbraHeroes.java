package id.umbra.heroes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class UmbraHeroes extends JavaPlugin implements TabExecutor {
    private HeroManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Abilities.plugin = this;
        manager = new HeroManager(this);
        Bukkit.getPluginManager().registerEvents(new HeroListener(this, manager), this);
        getCommand("hero").setExecutor(this);
        getCommand("hero").setTabCompleter(this);
        getLogger().info(Heroes.ALL.size() + " karakter dimuat.");
    }

    @Override
    public void onDisable() {
        if (manager != null) manager.deselectAll();
    }

    private void msg(CommandSender s, String text, NamedTextColor c) {
        s.sendMessage(Component.text(text, c));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player p) HeroMenu.open(p);
            else msg(sender, "Perintah ini untuk pemain.", NamedTextColor.RED);
            return true;
        }
        String a = args[0].toLowerCase();
        if (a.equals("list")) {
            for (Hero h : Heroes.ALL) {
                sender.sendMessage(Component.text(h.id, h.color)
                        .append(Component.text("  " + h.name + " (" + h.role.label + ") - " + h.tagline, NamedTextColor.GRAY)));
            }
            return true;
        }
        Player target = null;
        if (args.length > 1) {
            if (!sender.hasPermission("umbra.admin")) {
                msg(sender, "Hanya admin yang boleh mengatur pemain lain.", NamedTextColor.RED);
                return true;
            }
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                msg(sender, "Pemain tidak ditemukan.", NamedTextColor.RED);
                return true;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            msg(sender, "Sebutkan nama pemain.", NamedTextColor.RED);
            return true;
        }
        if (a.equals("off")) {
            if (!manager.isActive(target)) {
                msg(sender, "Tidak sedang memakai karakter.", NamedTextColor.GRAY);
            } else {
                manager.deselect(target);
                msg(target, "Karakter dilepas, inventarismu dikembalikan.", NamedTextColor.GRAY);
            }
            return true;
        }
        Hero h = Heroes.get(a);
        if (h == null) {
            msg(sender, "Karakter tidak ada. Ketik /hero list.", NamedTextColor.RED);
            return true;
        }
        manager.select(target, h);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.add("list");
            out.add("off");
            for (Hero h : Heroes.ALL) out.add(h.id);
            out.removeIf(s -> !s.startsWith(args[0].toLowerCase()));
        } else if (args.length == 2 && sender.hasPermission("umbra.admin")) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            out.removeIf(s -> !s.toLowerCase().startsWith(args[1].toLowerCase()));
        }
        return out;
    }
}
