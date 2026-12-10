package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class FreezeCommand extends SubCommand {

    public FreezeCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "freeze";
    }

    @Override
    public String getDescription() {
        return "Freeze a player in place without taking full control";
    }

    @Override
    public String getSyntax() {
        return "/control freeze <player>";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("freeze-usage"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("offline-player"));
            return;
        }

        UUID targetUUID = target.getUniqueId();

        if (plugin.getControlStatusMap().containsKey(targetUUID)) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("freeze-controlled")
                    .replace("%player%", target.getName()));
            return;
        }

        if (plugin.getFrozenMap().containsKey(targetUUID)) {
            plugin.getFrozenMap().remove(targetUUID);
            target.sendMessage(plugin.getMessageFileManager().getLangMessage("freeze-end-target"));
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("freeze-end")
                    .replace("%player%", target.getName()));
        } else {
            plugin.getFrozenMap().put(targetUUID, target.getLocation());
            target.sendMessage(plugin.getMessageFileManager().getLangMessage("freeze-start-target")
                    .replace("%player%", player.getName()));
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("freeze-start")
                    .replace("%player%", target.getName()));
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        return null;
    }
}
