# RwDiscordPass 1.0.0

Paper 1.21.11 administrator verification plugin. Java 21, Maven, LuckPerms API, Discord JDA.

## Build
1. Install JDK 21 and Maven 3.9+.
2. Run `mvn clean package` in this directory.
3. Copy `target/RwDiscordPass-1.0.0.jar` to the Paper server's `plugins/` folder.
4. Install LuckPerms on the server for group and permission detection.
5. Start once, then configure `plugins/RwDiscordPass/config.yml`.

## Discord setup
Create a Discord application and bot in the Discord Developer Portal. Invite it to your server with permission to view the target private text channel and send messages. Copy the bot token and channel ID.

Recommended: set environment variables on the hosting panel:
- `RWDISCORDPASS_BOT_TOKEN` = bot token
- `RWDISCORDPASS_CHANNEL_ID` = private channel ID

Alternatively, put them in config.yml (less secure). Never share the bot token or publish it in screenshots/repositories. Restart the server after setting them.

## Configuration
Set `settings.protected-groups` to your exact LuckPerms group names. OP and the LuckPerms `*` permission are also checked. Codes are single-use, random, numeric, expire after 120 seconds, and are sent to the configured channel. If Discord is unavailable, staff verification fails closed and the pending player is kicked.

## Important deployment notes
- Keep the Discord channel private and grant access only to trusted security staff. The code is visible to channel members.
- The plugin reports the connection IP seen by Paper. Behind Velocity, configure modern forwarding correctly and secure the backend so players cannot bypass the proxy.
- In offline-mode networks, UUID identity can be spoofed if proxy forwarding/backend access is misconfigured. Secure Velocity forwarding before relying on this as an admin security boundary.
- This first release checks LuckPerms groups and the `*` permission, plus Bukkit OP status. Verify the wildcard behavior with your exact LuckPerms setup before production use.
- Auth state is intentionally in memory; a server restart disconnects all players, who must authenticate again on reconnect.
