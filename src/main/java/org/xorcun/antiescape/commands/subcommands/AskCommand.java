package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.List;
import java.util.stream.Collectors;

public class AskCommand extends SubCommand {

    public AskCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "ask";
    }

    @Override
    public String getDescription() {
        return "Send a predefined interrogation question to a controlled player";
    }

    @Override
    public String getSyntax() {
        return "/control ask <player> [number]";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("ask-usage"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("offline-player"));
            return;
        }

        List<String> questions = plugin.getConfig().getStringList("advanced-control.questions");
        if (questions.isEmpty()) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("ask-no-questions"));
            return;
        }

        // No number: show the numbered menu of questions
        if (args.length == 2) {
            for (String line : plugin.getMessageFileManager().getLangMessageList("ask-menu-header")) {
                player.sendMessage(line.replace("%player%", target.getName()));
            }
            for (int i = 0; i < questions.size(); i++) {
                String q = ChatColor.translateAlternateColorCodes('&', questions.get(i));
                player.sendMessage(ChatColor.YELLOW + " " + (i + 1) + ". " + ChatColor.WHITE + q
                        + ChatColor.GRAY + "  (/control ask " + target.getName() + " " + (i + 1) + ")");
            }
            return;
        }

        // With number: send that question
        int index;
        try {
            index = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("ask-invalid"));
            return;
        }

        if (index < 1 || index > questions.size()) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("ask-invalid"));
            return;
        }

        String question = ChatColor.translateAlternateColorCodes('&', questions.get(index - 1));

        target.sendMessage(plugin.getMessageFileManager().getLangMessageNoPrefix("question-format")
                .replace("%player%", player.getName())
                .replace("%question%", question));
        player.sendMessage(plugin.getMessageFileManager().getLangMessage("question-sent")
                .replace("%player%", target.getName())
                .replace("%question%", question));
        plugin.getTranscriptManager().note(target.getUniqueId(),
                plugin.getMessageFileManager().getLangMessageNoPrefix("transcript-question")
                        .replace("%staff%", player.getName())
                        .replace("%question%", question));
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
