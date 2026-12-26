package me.rw.discordpass.auth;

import me.rw.discordpass.RwDiscordPass;
import me.rw.discordpass.discord.DiscordService;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.net.InetSocketAddress;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthManager {
    private final RwDiscordPass plugin;
    private final DiscordService discord;
    private final SecureRandom random = new SecureRandom();
    private final Set<UUID> locked = ConcurrentHashMap.newKeySet();
    private final Map<UUID, PendingAuth> pending = new ConcurrentHashMap<>();
    private volatile List<String> groups;
    private volatile int codeLength, expirySeconds, maxAttempts;

    private record PendingAuth(String code, long expiresAt, int attempts, BukkitTask timeoutTask) {}

    public AuthManager(RwDiscordPass plugin, DiscordService discord) {
        this.plugin = plugin; this.discord = discord; reloadSettings();
    }

    public void reloadSettings() {
        codeLength = Math.max(4, Math.min(8, plugin.getConfig().getInt("settings.code-length", 6)));
        expirySeconds = Math.max(30, plugin.getConfig().getInt("settings.code-expiration-seconds", 120));
        maxAttempts = Math.max(1, plugin.getConfig().getInt("settings.max-attempts", 5));
        groups = plugin.getConfig().getStringList("settings.protected-groups").stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
    }

    public void onJoin(Player player) {
        UUID uuid = player.getUniqueId();
        lock(player);
        isProtected(player).whenComplete((protect, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            Player online = Bukkit.getPlayer(uuid);
            if (online == null) return;
            if (error != null) {
                plugin.getLogger().warning("Could not check staff permissions for " + online.getName() + ": " + error.getMessage());
                kick(online, "Не удалось проверить права администратора. Попробуйте позже.");
                return;
            }
            if (!protect) { unlock(online); return; }
            beginVerification(online);
        }));
    }

    private CompletableFuture<Boolean> isProtected(Player player) {
        boolean protectOp = plugin.getConfig().getBoolean("settings.protect-op", true);
        boolean protectWildcard = plugin.getConfig().getBoolean("settings.protect-wildcard", true);
        if (protectOp && player.isOp()) return CompletableFuture.completedFuture(true);
        if (!Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) return CompletableFuture.completedFuture(false);
        try {
            LuckPerms api = LuckPermsProvider.get();
            return api.getUserManager().loadUser(player.getUniqueId()).thenApply(user -> hasStaffPermission(user, protectWildcard));
        } catch (IllegalStateException ex) {
            return CompletableFuture.completedFuture(false);
        }
    }

    private boolean hasStaffPermission(User user, boolean protectWildcard) {
        if (protectWildcard && user.getCachedData().getPermissionData().checkPermission("*").asBoolean()) return true;
        return user.getInheritedGroups(user.getQueryOptions()).stream().anyMatch(group -> groups.contains(group.getName().toLowerCase(Locale.ROOT)));
    }

    private void beginVerification(Player player) {
        String code = generateCode();
        long expires = System.currentTimeMillis() + expirySeconds * 1000L;
        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (pending.containsKey(player.getUniqueId())) {
                pending.remove(player.getUniqueId());
                kick(player, plugin.getConfig().getString("messages.expired", "Verification expired."));
            }
        }, expirySeconds * 20L);
        pending.put(player.getUniqueId(), new PendingAuth(code, expires, 0, timeout));
        player.sendMessage(color(plugin.getConfig().getString("messages.code-sent", "Code sent to Discord.")));
        InetSocketAddress address = player.getAddress();
        String ip = address == null ? "unknown" : address.getAddress().getHostAddress();
        discord.sendVerification(player.getName(), player.getUniqueId().toString(), ip, code).thenAccept(sent -> {
            if (!sent) Bukkit.getScheduler().runTask(plugin, () -> {
                Player online = Bukkit.getPlayer(player.getUniqueId());
                if (online != null && pending.containsKey(online.getUniqueId())) kick(online, "Discord verification service unavailable. Try again later.");
            });
        });
    }

    public boolean verify(Player player, String supplied) {
        PendingAuth auth = pending.get(player.getUniqueId());
        if (auth == null) { player.sendMessage(color(plugin.getConfig().getString("messages.not-pending", "No pending verification."))); return true; }
        if (System.currentTimeMillis() > auth.expiresAt()) { pending.remove(player.getUniqueId()); auth.timeoutTask().cancel(); kick(player, plugin.getConfig().getString("messages.expired", "Expired.")); return true; }
        boolean matches = MessageDigest.isEqual(auth.code().getBytes(), supplied.getBytes());
        if (!matches) {
            int attempts = auth.attempts() + 1;
            if (attempts >= maxAttempts) {
                pending.remove(player.getUniqueId()); auth.timeoutTask().cancel();
                kick(player, "Too many incorrect verification codes.");
            } else {
                pending.put(player.getUniqueId(), new PendingAuth(auth.code(), auth.expiresAt(), attempts, auth.timeoutTask()));
                player.sendMessage(color(plugin.getConfig().getString("messages.wrong-code", "Wrong code. Remaining: %remaining%").replace("%remaining%", String.valueOf(maxAttempts - attempts))));
            }
            return true;
        }
        pending.remove(player.getUniqueId()); auth.timeoutTask().cancel(); unlock(player);
        player.sendMessage(color(plugin.getConfig().getString("messages.success", "Verification successful.")));
        return true;
    }

    public void onQuit(Player player) {
        UUID uuid = player.getUniqueId();
        PendingAuth auth = pending.remove(uuid);
        if (auth != null) auth.timeoutTask().cancel();
        locked.remove(uuid);
    }

    public boolean isLocked(UUID uuid) { return locked.contains(uuid); }
    private void lock(Player player) { locked.add(player.getUniqueId()); player.setWalkSpeed(0f); player.setFlySpeed(0f); }
    private void unlock(Player player) { locked.remove(player.getUniqueId()); player.setWalkSpeed(0.2f); player.setFlySpeed(0.1f); }
    private void kick(Player player, String message) { pending.remove(player.getUniqueId()); locked.remove(player.getUniqueId()); player.kickPlayer(color(message)); }
    private String generateCode() { int bound = (int) Math.pow(10, codeLength); return String.format(Locale.ROOT, "%0" + codeLength + "d", random.nextInt(bound)); }
    private String color(String text) { return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text); }

    public void shutdown() {
        pending.values().forEach(p -> p.timeoutTask().cancel());
        pending.clear(); locked.clear();
    }
}
