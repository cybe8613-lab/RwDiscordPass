package me.rw.discordpass;

import me.rw.discordpass.auth.AuthManager;
import me.rw.discordpass.command.DPassCommand;
import me.rw.discordpass.discord.DiscordService;
import me.rw.discordpass.listener.AuthListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class RwDiscordPass extends JavaPlugin {
    private DiscordService discordService;
    private AuthManager authManager;

    @Override public void onEnable() {
        saveDefaultConfig();
        discordService = new DiscordService(this);
        authManager = new AuthManager(this, discordService);
        getServer().getPluginManager().registerEvents(new AuthListener(this, authManager), this);
        if (getCommand("dpass") != null) getCommand("dpass").setExecutor(new DPassCommand(this, authManager));
        discordService.start();
        getLogger().info("RwDiscordPass 1.0.0 enabled.");
    }

    @Override public void onDisable() {
        if (authManager != null) authManager.shutdown();
        if (discordService != null) discordService.shutdown();
    }

    public void reloadPluginConfig() {
        reloadConfig();
        if (authManager != null) authManager.reloadSettings();
    }
}
