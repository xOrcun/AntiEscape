package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class IpCommand extends SubCommand {

    public IpCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "ip";
    }

    @Override
    public String getDescription() {
        return "Show accounts sharing an IP (accepts a player name or an IP address)";
    }

    @Override
    public String getSyntax() {
        return "/control ip <player/ip>";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("ip-usage"));
            return;
        }

        // Accept either a player name (resolve to their known IP) or a literal IP address
        String arg = args[1];
        String knownIp = plugin.getAdvancedSecurityManager().getKnownIp(arg);
        String ipAddress = (knownIp != null) ? knownIp : arg;

        Set<String> accounts = plugin.getAdvancedSecurityManager().getAccountsForIp(ipAddress);

        List<String> ipMessages = plugin.getMessageFileManager().getLangMessageList("ip-info-list");
        for (String message : ipMessages) {
            player.sendMessage(message
                    .replace("%ip%", ipAddress)
                    .replace("%count%", String.valueOf(accounts.size())));
        }

        if (accounts.isEmpty()) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("ip-no-players"));
        } else {
            for (String name : accounts) {
                boolean isOnline = Bukkit.getPlayerExact(name) != null;
                String tag = plugin.getMessageFileManager().getLangMessageNoPrefix(
                        isOnline ? "ip-online" : "ip-offline");
                player.sendMessage("§7- §f" + name + " " + tag);
            }
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        return null;
    }
}
