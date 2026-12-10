package org.xorcun.antiescape.commands.subcommands;

import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.Collections;
import java.util.List;

public class ReportsCommand extends SubCommand {

    public ReportsCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "reports";
    }

    @Override
    public String getDescription() {
        return "Open the queue of player reports";
    }

    @Override
    public String getSyntax() {
        return "/control reports";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("reports.notify-permission", "antiescape.general");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (plugin.getReportManager() == null || !plugin.getConfig().getBoolean("reports.enabled", true)) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("report-disabled"));
            return;
        }
        plugin.getReportManager().openQueue(player, 0);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return Collections.emptyList();
    }
}
