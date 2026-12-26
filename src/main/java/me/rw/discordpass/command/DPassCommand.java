package me.rw.discordpass.command;

import me.rw.discordpass.RwDiscordPass;
import me.rw.discordpass.auth.AuthManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class DPassCommand implements CommandExecutor {
    private final RwDiscordPass plugin; private final AuthManager auth;
    public DPassCommand(RwDiscordPass plugin, AuthManager auth) { this.plugin = plugin; this.auth = auth; }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("This command is for players only."); return true; }
        if (args.length != 1) { player.sendMessage("Использование: /dpass <код>"); return true; }
        if (!args[0].matches("\\d{4,8}")) { player.sendMessage("Код должен состоять из 4–8 цифр."); return true; }
        return auth.verify(player, args[0]);
    }
}
