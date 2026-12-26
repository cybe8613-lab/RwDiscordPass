package me.rw.discordpass.listener;

import me.rw.discordpass.RwDiscordPass;
import me.rw.discordpass.auth.AuthManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;

public final class AuthListener implements Listener {
    private final RwDiscordPass plugin; private final AuthManager auth;
    public AuthListener(RwDiscordPass plugin, AuthManager auth) { this.plugin = plugin; this.auth = auth; }

    @EventHandler(priority = EventPriority.LOWEST) public void join(PlayerJoinEvent e) { auth.onJoin(e.getPlayer()); }
    @EventHandler(priority = EventPriority.LOWEST) public void quit(PlayerQuitEvent e) { auth.onQuit(e.getPlayer()); }
    @EventHandler(priority = EventPriority.HIGHEST) public void move(PlayerMoveEvent e) {
        if (!auth.isLocked(e.getPlayer().getUniqueId()) || e.getTo() == null) return;
        Location from = e.getFrom(), to = e.getTo();
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) e.setTo(from);
    }
    @EventHandler(priority = EventPriority.HIGHEST) public void chat(AsyncPlayerChatEvent e) { if (auth.isLocked(e.getPlayer().getUniqueId())) { e.setCancelled(true); e.getPlayer().sendMessage(msg()); } }
    @EventHandler(priority = EventPriority.HIGHEST) public void command(PlayerCommandPreprocessEvent e) {
        if (!auth.isLocked(e.getPlayer().getUniqueId())) return;
        String command = e.getMessage().split(" ", 2)[0];
        if (!command.equalsIgnoreCase("/dpass")) { e.setCancelled(true); e.getPlayer().sendMessage(msg()); }
    }
    @EventHandler(priority = EventPriority.HIGHEST) public void interact(PlayerInteractEvent e) { if (auth.isLocked(e.getPlayer().getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void place(BlockPlaceEvent e) { if (auth.isLocked(e.getPlayer().getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void breakBlock(BlockBreakEvent e) { if (auth.isLocked(e.getPlayer().getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void inventory(InventoryClickEvent e) { if (e.getWhoClicked() instanceof Player p && auth.isLocked(p.getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void drop(PlayerDropItemEvent e) { if (auth.isLocked(e.getPlayer().getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void pickup(EntityPickupItemEvent e) { if (e.getEntity() instanceof Player p && auth.isLocked(p.getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void damage(EntityDamageByEntityEvent e) { if (e.getDamager() instanceof Player p && auth.isLocked(p.getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void swap(PlayerSwapHandItemsEvent e) { if (auth.isLocked(e.getPlayer().getUniqueId())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST) public void toggleFlight(PlayerToggleFlightEvent e) { if (auth.isLocked(e.getPlayer().getUniqueId())) e.setCancelled(true); }
    private String msg() { return org.bukkit.ChatColor.RED + "Сначала пройдите проверку Discord: /dpass <код>"; }
}
