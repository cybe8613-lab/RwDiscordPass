package me.rw.discordpass.discord;

import me.rw.discordpass.RwDiscordPass;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class DiscordService {
    private final RwDiscordPass plugin;
    private volatile JDA jda;
    private volatile TextChannel channel;

    public DiscordService(RwDiscordPass plugin) { this.plugin = plugin; }

    public void start() {
        String token = System.getenv().getOrDefault("RWDISCORDPASS_BOT_TOKEN", plugin.getConfig().getString("discord.bot-token", ""));
        if (token.isBlank()) { plugin.getLogger().warning("Discord bot token is missing. Admin verification will fail closed."); return; }
        CompletableFuture.runAsync(() -> {
            try {
                jda = JDABuilder.createDefault(token).build();
                jda.awaitReady();
                String channelId = System.getenv().getOrDefault("RWDISCORDPASS_CHANNEL_ID", plugin.getConfig().getString("discord.channel-id", ""));
                channel = jda.getTextChannelById(channelId);
                if (channel == null) plugin.getLogger().severe("Discord channel not found or bot cannot access it: " + channelId);
                else plugin.getLogger().info("Discord bot connected; security channel ready.");
            } catch (Exception e) { plugin.getLogger().severe("Discord bot connection failed: " + e.getMessage()); }
        });
    }

    public CompletableFuture<Boolean> sendVerification(String player, String uuid, String ip, String code) {
        TextChannel target = channel;
        if (target == null) return CompletableFuture.completedFuture(false);
        String template = plugin.getConfig().getString("discord.message-template", "Admin login: %player%, IP %ip%, code %code%");
        String message = template.replace("%player%", safe(player)).replace("%uuid%", safe(uuid))
                .replace("%ip%", safe(ip)).replace("%server%", safe(plugin.getServer().getName())).replace("%code%", code);
        if (message.length() > 1900) message = message.substring(0, 1900);
        return target.sendMessage(message).submit().orTimeout(10, TimeUnit.SECONDS)
                .thenApply(ignored -> true).exceptionally(error -> {
                    plugin.getLogger().warning("Could not send verification message: " + error.getMessage());
                    return false;
                });
    }

    private String safe(String value) { return value == null ? "unknown" : value.replace("`", "'").replace("@", "＠"); }

    public void shutdown() {
        JDA current = jda;
        if (current != null) current.shutdown();
    }
}
