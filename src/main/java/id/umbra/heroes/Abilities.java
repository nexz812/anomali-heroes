package id.umbra.heroes;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/** Semua kemampuan karakter dan fungsi bantu (partikel, raycast, damage). */
public final class Abilities {
    static UmbraHeroes plugin;

    /** Pemain yang kebal damage jatuh sementara (setelah lompatan/terjangan). */
    public static final Set<UUID> noFall = ConcurrentHashMap.newKeySet();
    /** Bola api Pyra yang sedang melayang. */
    public static final Set<UUID> fireballs = ConcurrentHashMap.newKeySet();

    static final Color CYAN = Color.fromRGB(0x19, 0xe6, 0xff);
    static final Color VIOLET = Color.fromRGB(0x7a, 0x3b, 0xff);
    static final Color INK = Color.fromRGB(0x12, 0x0a, 0x22);
    static final Color GOLD = Color.fromRGB(0xe5, 0xb9, 0x3a);
    static final Color YELLOW = Color.fromRGB(0xff, 0xe2, 0x3a);

    private Abilities() {}

    // ------------------------------------------------------------------ helpers

    static void dust(Location l, int n, double spread, Color c, float size) {
        l.getWorld().spawnParticle(Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(c, size));
    }

    static void ring(Location c, double r, Color col) {
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI * 2 / 40;
            dust(c.clone().add(Math.cos(a) * r, .2, Math.sin(a) * r), 1, 0, col, 1.6f);
        }
    }

    static void line(Location a, Location b, double step, Consumer<Location> f) {
        Vector v = b.toVector().subtract(a.toVector());
        double len = v.length();
        if (len < .01) return;
        v.normalize();
        for (double d = 0; d <= len; d += step) f.accept(a.clone().add(v.clone().multiply(d)));
    }

    static Vector perp(Vector dir) {
        Vector s = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (s.lengthSquared() < 1e-6) s = new Vector(1, 0, 0);
        return s.normalize();
    }

    static Location center(LivingEntity e) {
        return e.getLocation().add(0, e.getHeight() / 2, 0);
    }

    static boolean canHit(Player src, LivingEntity t) {
        if (t.equals(src) || t instanceof ArmorStand || t.isDead()) return false;
        if (t instanceof Player tp) {
            if (!plugin.getConfig().getBoolean("damage-players", true)) return false;
            if (tp.getGameMode() == GameMode.CREATIVE || tp.getGameMode() == GameMode.SPECTATOR) return false;
        }
        return true;
    }

    static void hit(Player src, LivingEntity t, double dmg) {
        if (canHit(src, t)) t.damage(dmg * plugin.getConfig().getDouble("damage-multiplier", 1.0), src);
    }

    static List<LivingEntity> near(Location c, double r, Player src) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : c.getWorld().getNearbyEntities(c, r, r, r)) {
            if (e instanceof LivingEntity le && canHit(src, le)) out.add(le);
        }
        return out;
    }

    static LivingEntity target(Player p, double range) {
        Location eye = p.getEyeLocation();
        RayTraceResult r = p.getWorld().rayTraceEntities(eye, eye.getDirection(), range, .7,
                e -> e instanceof LivingEntity le && canHit(p, le));
        return r == null ? null : (LivingEntity) r.getHitEntity();
    }

    static void sound(Location l, Sound s, float vol, float pitch) {
        l.getWorld().playSound(l, s, vol, pitch);
    }

    static void knock(LivingEntity e, Location from, double power, double up) {
        Vector k = e.getLocation().toVector().subtract(from.toVector()).setY(0);
        if (k.lengthSquared() < 1e-4) k = new Vector(0, 0, 1);
        e.setVelocity(k.normalize().multiply(power).setY(up));
    }

    static void clearNoFallLater(Player p, long ticks) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> noFall.remove(p.getUniqueId()), ticks);
    }

    /** Hantaman area: damage, lempar musuh, partikel cincin. */
    static void slam(Player p, double r, double dmg, double up, Color col, boolean rocks) {
        Location c = p.getLocation();
        World w = c.getWorld();
        w.spawnParticle(Particle.EXPLOSION, c, 3, r / 4, .2, r / 4, 0);
        if (rocks) {
            w.spawnParticle(Particle.BLOCK, c, 80, r / 2, .2, r / 2, Material.STONE.createBlockData());
        }
        sound(c, Sound.ENTITY_GENERIC_EXPLODE, 1f, .8f);
        sound(c, Sound.BLOCK_ANVIL_LAND, 1f, .6f);
        for (LivingEntity le : near(c, r, p)) {
            hit(p, le, dmg);
            knock(le, c, .9, up);
        }
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                ring(c, r * t / 6.0, col);
                if (t >= 6) cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ------------------------------------------------------------------ Umbra

    public static void tendrilWhip(Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        LivingEntity t = target(p, 14);
        Location end = t != null ? center(t) : eye.clone().add(dir.clone().multiply(14));
        Location start = p.getLocation().add(0, 1.2, 0).add(dir.clone().multiply(.6));
        Vector side = perp(dir);
        int[] i = {0};
        line(start, end, .4, l -> {
            double wob = Math.sin(i[0]++ * .7) * .35;
            dust(l.clone().add(side.clone().multiply(wob)), 1, 0, i[0] % 3 == 0 ? CYAN : INK, 1.4f);
        });
        sound(p.getLocation(), Sound.ENTITY_WITHER_SHOOT, .5f, 1.6f);
        if (t != null) {
            hit(p, t, 7);
            Vector pull = p.getLocation().toVector().subtract(t.getLocation().toVector());
            if (pull.lengthSquared() > .01) t.setVelocity(pull.normalize().multiply(1.1).setY(.35));
            end.getWorld().spawnParticle(Particle.CRIT, end, 25, .3, .3, .3, .3);
            sound(end, Sound.ENTITY_PLAYER_ATTACK_STRONG, 1f, .7f);
        }
    }

    public static void voidLeap(Player p) {
        Vector v = p.getLocation().getDirection().setY(0);
        if (v.lengthSquared() < 1e-4) v = new Vector(0, 0, 1);
        p.setVelocity(v.normalize().multiply(1.1).setY(.95));
        noFall.add(p.getUniqueId());
        sound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, .6f);
        dust(p.getLocation().add(0, .5, 0), 30, .5, INK, 2f);
        new BukkitRunnable() {
            int tick = 0;
            @Override public void run() {
                tick++;
                if (!p.isOnline() || p.isDead()) { noFall.remove(p.getUniqueId()); cancel(); return; }
                Location l = p.getLocation().add(0, 1, 0);
                dust(l, 4, .3, tick % 2 == 0 ? CYAN : VIOLET, 1.5f);
                if (tick > 6 && (p.isOnGround() || tick > 70)) {
                    cancel();
                    slam(p, 5, 8, .7, CYAN, false);
                    clearNoFallLater(p, 10L);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    public static void umbraSurge(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 200, 0));
        sound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, .7f, 1.4f);
        ring(p.getLocation(), 4, CYAN);
        ring(p.getLocation(), 2.5, VIOLET);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (++t > 40 || !p.isOnline()) { cancel(); return; }
                Location c = p.getLocation();
                for (int k = 0; k < 6; k++) {
                    double a = t * .6 + k * Math.PI / 3;
                    dust(c.clone().add(Math.cos(a) * 1.1, (t % 10) * .22, Math.sin(a) * 1.1), 1, 0, k % 2 == 0 ? CYAN : VIOLET, 1.5f);
                }
            }
        }.runTaskTimer(plugin, 0L, 5L);
    }

    public static void umbraAura(Player p) {
        Location l = p.getLocation().add(0, 1, 0);
        dust(l, 3, .5, INK, 1.3f);
        dust(l, 1, .5, CYAN, 1f);
    }

    // ------------------------------------------------------------------ Pyra

    public static void pyraFireball(Player p) {
        Fireball f = p.launchProjectile(Fireball.class, p.getEyeLocation().getDirection().multiply(1.4));
        f.setYield(0f);
        f.setIsIncendiary(false);
        fireballs.add(f.getUniqueId());
        sound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, .9f);
    }

    public static void fireballHit(Fireball f, Player owner) {
        Location c = f.getLocation();
        World w = c.getWorld();
        w.spawnParticle(Particle.EXPLOSION, c, 2, .3, .3, .3, 0);
        w.spawnParticle(Particle.FLAME, c, 60, 1, 1, 1, .1);
        sound(c, Sound.ENTITY_GENERIC_EXPLODE, .8f, 1.2f);
        for (LivingEntity le : near(c, 3.5, owner)) {
            hit(owner, le, 7);
            le.setFireTicks(80);
            knock(le, c, .6, .3);
        }
    }

    public static void flameDash(Player p) {
        p.setVelocity(p.getLocation().getDirection().setY(.12).normalize().multiply(1.6));
        noFall.add(p.getUniqueId());
        sound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f, .8f);
        Set<UUID> seen = new HashSet<>();
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (++t > 8 || !p.isOnline()) { cancel(); clearNoFallLater(p, 20L); return; }
                Location l = p.getLocation().add(0, 1, 0);
                l.getWorld().spawnParticle(Particle.FLAME, l, 14, .4, .5, .4, .02);
                for (LivingEntity le : near(l, 1.8, p)) {
                    if (seen.add(le.getUniqueId())) {
                        hit(p, le, 5);
                        le.setFireTicks(80);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public static void inferno(Player p) {
        Location c = p.getLocation();
        sound(c, Sound.ENTITY_BLAZE_SHOOT, 1f, .5f);
        sound(c, Sound.ENTITY_GENERIC_EXPLODE, .8f, .7f);
        for (LivingEntity le : near(c, 6.5, p)) {
            hit(p, le, 9);
            le.setFireTicks(100);
            knock(le, c, .9, .5);
        }
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                double r = t * .85;
                for (int i = 0; i < 44; i++) {
                    double a = i * Math.PI * 2 / 44;
                    c.getWorld().spawnParticle(Particle.FLAME, c.clone().add(Math.cos(a) * r, .3, Math.sin(a) * r), 1, 0, .1, 0, .01);
                }
                if (t >= 8) cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public static void pyraAura(Player p) {
        p.getWorld().spawnParticle(Particle.FLAME, p.getLocation().add(0, 1, 0), 2, .4, .6, .4, .01);
    }

    // ------------------------------------------------------------------ Volt

    private static void bolt(Location a, Location b) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        line(a, b, .35, l -> {
            Location q = l.clone().add(r.nextDouble(-.2, .2), r.nextDouble(-.2, .2), r.nextDouble(-.2, .2));
            q.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, q, 1, 0, 0, 0, 0);
            if (r.nextInt(3) == 0) dust(q, 1, 0, YELLOW, 1f);
        });
    }

    public static void lightningDash(Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        double dist = 10;
        RayTraceResult br = p.getWorld().rayTraceBlocks(eye, dir, dist, FluidCollisionMode.NEVER, true);
        if (br != null) dist = Math.max(0, eye.toVector().distance(br.getHitPosition()) - .8);
        Location from = p.getLocation().clone();
        Location end = eye.clone().add(dir.clone().multiply(dist)).subtract(0, 1.62, 0);
        if (!end.getBlock().isPassable()) end.add(0, 1, 0);
        end.setDirection(dir);
        Set<UUID> seen = new HashSet<>();
        line(from.clone().add(0, 1, 0), end.clone().add(0, 1, 0), .5, l -> {
            l.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, l, 4, .3, .3, .3, .05);
            for (Entity e : l.getWorld().getNearbyEntities(l, 1.2, 1.2, 1.2)) {
                if (e instanceof LivingEntity le && canHit(p, le) && seen.add(le.getUniqueId())) hit(p, le, 5);
            }
        });
        p.teleport(end);
        from.getWorld().strikeLightningEffect(from);
        sound(end, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .5f, 1.6f);
    }

    public static void chainLightning(Player p) {
        LivingEntity cur = target(p, 16);
        if (cur == null) {
            double best = 64;
            for (LivingEntity le : near(p.getLocation(), 8, p)) {
                double d = le.getLocation().distanceSquared(p.getLocation());
                if (d < best) { best = d; cur = le; }
            }
        }
        if (cur == null) {
            p.sendActionBar(net.kyori.adventure.text.Component.text("Tidak ada sasaran di dekatmu"));
            return;
        }
        double[] dmg = {7, 6, 5, 4, 3};
        Set<UUID> seen = new HashSet<>();
        Location from = p.getEyeLocation().subtract(0, .3, 0);
        for (int i = 0; i < dmg.length && cur != null; i++) {
            bolt(from, center(cur));
            hit(p, cur, dmg[i]);
            sound(cur.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, .6f, 1.8f);
            seen.add(cur.getUniqueId());
            from = center(cur);
            LivingEntity next = null;
            double best = 36;
            for (LivingEntity le : near(cur.getLocation(), 6, p)) {
                if (seen.contains(le.getUniqueId())) continue;
                double d = le.getLocation().distanceSquared(cur.getLocation());
                if (d < best) { best = d; next = le; }
            }
            cur = next;
        }
    }

    public static void stormCall(Player p) {
        Location eye = p.getEyeLocation();
        RayTraceResult r = p.getWorld().rayTraceBlocks(eye, eye.getDirection(), 25, FluidCollisionMode.NEVER, true);
        Location c;
        if (r != null) {
            c = r.getHitPosition().toLocation(p.getWorld());
        } else {
            c = eye.clone().add(eye.getDirection().multiply(12));
            c.setY(p.getWorld().getHighestBlockYAt(c) + 1);
        }
        sound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .6f, 1.2f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (++t > 10 || !p.isOnline()) { cancel(); return; }
                ThreadLocalRandom rn = ThreadLocalRandom.current();
                Location s = c.clone().add(rn.nextDouble(-5, 5), 0, rn.nextDouble(-5, 5));
                s.getWorld().strikeLightningEffect(s);
                s.getWorld().spawnParticle(Particle.LARGE_SMOKE, s, 8, .4, .4, .4, .02);
                for (LivingEntity le : near(s, 3, p)) hit(p, le, 7);
            }
        }.runTaskTimer(plugin, 0L, 4L);
    }

    public static void voltAura(Player p) {
        p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, p.getLocation().add(0, 1, 0), 2, .4, .6, .4, .05);
    }

    // ------------------------------------------------------------------ Bastion

    public static void shieldBash(Player p) {
        Vector d = p.getLocation().getDirection().setY(.1).normalize().multiply(1.5);
        p.setVelocity(d);
        noFall.add(p.getUniqueId());
        sound(p.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1f, .7f);
        Set<UUID> seen = new HashSet<>();
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (++t > 10 || !p.isOnline()) { cancel(); clearNoFallLater(p, 20L); return; }
                Location l = p.getLocation().add(0, 1, 0);
                dust(l, 6, .5, GOLD, 1.5f);
                for (LivingEntity le : near(l, 1.8, p)) {
                    if (seen.add(le.getUniqueId())) {
                        hit(p, le, 6);
                        le.setVelocity(d.clone().normalize().multiply(1.2).setY(.4));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1));
                        le.getWorld().spawnParticle(Particle.CRIT, center(le), 20, .3, .3, .3, .3);
                        sound(le.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1f, .5f);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public static void bulwark(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 120, 2));
        p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 1));
        sound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, .8f, 1.3f);
        ring(p.getLocation(), 1.6, GOLD);
        ring(p.getLocation(), 2.4, GOLD);
    }

    public static void quake(Player p) {
        slam(p, 7, 8, .8, GOLD, true);
    }

    public static void bastionAura(Player p) {
        dust(p.getLocation().add(0, 1, 0), 2, .5, GOLD, 1f);
    }
}
