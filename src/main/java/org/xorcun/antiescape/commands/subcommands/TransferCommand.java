package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class TransferCommand extends SubCommand {

    public TransferCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "transfer";
    }

    @Override
    public String getDescription() {
        return "Transfer your active control session to another staff member";
    }

    @Override
    public String getSyntax() {
        return "/control transfer <staff>";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-usage"));
            return;
        }

        Player newStaff = Bukkit.getPlayer(args[1]);
        if (newStaff == null) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("offline-player"));
            return;
        }

        // Find which player the sender is currently controlling
        UUID targetUUID = null;
        for (Map.Entry<UUID, UUID> entry : plugin.getControllerMap().entrySet()) {
            if (entry.getValue().equals(player.getUniqueId())) {
                targetUUID = entry.getKey();
                break;
            }
        }

        if (targetUUID == null) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-not-controlling"));
            return;
        }

        if (newStaff.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-self"));
            return;
        }

        if (newStaff.getUniqueId().equals(targetUUID)) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-to-target"));
            return;
        }

        if (!newStaff.hasPermission(getPermission())) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-no-permission").replace("%player%", newStaff.getName()));
            return;
        }

        // Reject if the new staff is already tied to a control session
        if (plugin.getControlChatMap().containsKey(newStaff.getUniqueId())
                || plugin.getControllerMap().containsValue(newStaff.getUniqueId())) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-busy").replace("%player%", newStaff.getName()));
            return;
        }

        String targetName = Bukkit.getOfflinePlayer(targetUUID).getName();
        if (targetName == null) targetName = "Unknown";

        // Hand over: controller map, chat session membership, and the advanced session record
        plugin.getControllerMap().put(targetUUID, newStaff.getUniqueId());
        plugin.getControlChatMap().remove(player.getUniqueId());
        plugin.getControlChatMap().put(newStaff.getUniqueId(), targetUUID);
        plugin.getAdvancedControlManager().updateSessionController(targetUUID, newStaff.getUniqueId());

        player.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-done")
                .replace("%player%", newStaff.getName())
                .replace("%target%", targetName));
        newStaff.sendMessage(plugin.getMessageFileManager().getLangMessage("transfer-received")
                .replace("%player%", player.getName())
                .replace("%target%", targetName));

        plugin.getTranscriptManager().note(targetUUID,
                plugin.getMessageFileManager().getLangMessageNoPrefix("transcript-transfer")
                        .replace("%from%", player.getName())
                        .replace("%to%", newStaff.getName()));

        plugin.debug("Control transferred: " + player.getName() + " -> " + newStaff.getName() + " (target: " + targetName + ")");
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
