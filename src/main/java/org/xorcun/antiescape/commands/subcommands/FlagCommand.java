package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class FlagCommand extends SubCommand {

    public FlagCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "flag";
    }

    @Override
    public String getDescription() {
        return "Flag a player as suspicious; staff are alerted when they join";
    }

    @Override
    public String getSyntax() {
        return "/control flag <player/list/remove> [reason]";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("flag-usage"));
            return;
        }

        if (isArg(args[1], "list")) {
            List<String> flagged = new ArrayList<>(plugin.getAdvancedSecurityManager().getFlags().keySet());
            List<String> listMessages = plugin.getMessageFileManager().getLangMessageList("flag-list");
            for (String message : listMessages) {
                player.sendMessage(message.replace("%count%", String.valueOf(flagged.size())));
            }
            if (flagged.isEmpty()) {
                player.sendMessage(plugin.getMessageFileManager().getLangMessage("flag-empty"));
            } else {
                for (String name : flagged) {
                    player.sendMessage("§7- §f" + name + " §7(" + plugin.getAdvancedSecurityManager().getFlagReason(name) + "§7)");
                }
            }
            return;
        }

        if (isArg(args[1], "remove")) {
            if (args.length < 3) {
                player.sendMessage(plugin.getMessageFileManager().getLangMessage("flag-usage"));
                return;
            }
            String targetName = args[2];
            if (!plugin.getAdvancedSecurityManager().isFlagged(targetName)) {
                player.sendMessage(plugin.getMessageFileManager().getLangMessage("flag-not-found").replace("%player%", targetName));
                return;
            }
            plugin.getAdvancedSecurityManager().removeFlag(targetName);
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("flag-removed").replace("%player%", targetName));
            return;
        }

        // Add: /control flag <player> [reason...]
        String targetName = args[1];
        if (plugin.getAdvancedSecurityManager().isFlagged(targetName)) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("flag-already").replace("%player%", targetName));
            return;
        }

        StringBuilder reason = new StringBuilder();
        if (args.length > 2) {
            for (int i = 2; i < args.length; i++) {
                reason.append(args[i]).append(" ");
            }
        } else {
            reason.append(plugin.getMessageFileManager().getLangMessageNoPrefix("no-prefix.no-reason"));
        }

        if (!plugin.getAdvancedSecurityManager().addFlag(targetName, reason.toString().trim(), player.getName())) {
            return; // cancelled by another plugin
        }
        player.sendMessage(plugin.getMessageFileManager().getLangMessage("flag-added").replace("%player%", targetName));
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            List<String> options = getTabCompletions(args[1], "list", "remove");
            Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .forEach(options::add);
            return options;
        } else if (args.length == 3 && isArg(args[1], "remove")) {
            return new ArrayList<>(plugin.getAdvancedSecurityManager().getFlags().keySet()).stream()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        return null;
    }
}
