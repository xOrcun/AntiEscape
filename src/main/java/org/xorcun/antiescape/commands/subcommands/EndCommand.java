package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.api.event.ControlEndEvent;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class EndCommand extends SubCommand {

public EndCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "end";
    }

    @Override
    public String getDescription() {
        return "End a player's control session and optionally ban them";
    }

    @Override
    public String getSyntax() {
        return "/control end <player> [ban]";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (!plugin.getAdvancedControlManager().checkControlCooldown(player)) {
            return;
        }

        if (args.length < 2) {
            List<String> helpMessages = plugin.getMessageFileManager().getLangMessageList("commands-help");
            for (String helpMessage : helpMessages) {
                player.sendMessage(helpMessage);
            }
            return;
        }

        Player hedef = Bukkit.getPlayer(args[1]);
        if (hedef == null || !plugin.getControlStatusMap().containsKey(hedef.getUniqueId())) {
            String targetName = (hedef != null) ? hedef.getName() : args[1];
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("control-player-error")
                    .replace("%player%", targetName));
            return;
        }

        boolean banned = args.length == 3 && isArg(args[2], "ban");
        endControl(plugin, hedef, player, banned,
                banned ? ControlEndEvent.Reason.BANNED : ControlEndEvent.Reason.RELEASED);
    }

    /**
     * Ends a player's control: bans or releases them, cleans up the session, logs it and fires
     * ControlEndEvent. Used by /control end and by the time limit, so it never depends on the
     * command cooldown or on the controlling staff member being online.
     *
     * @param staff who ended it; may be null (e.g. time limit while the controller is offline)
     */
    public static void endControl(AntiEscape plugin, Player hedef, Player staff, boolean banned,
                                  ControlEndEvent.Reason reason) {
        UUID targetUUID = hedef.getUniqueId();
        UUID staffId = plugin.getControllerMap().get(targetUUID);
        String staffName = staff != null ? staff.getName() : nameOf(staffId);

        if (banned) {
            String banDuration = plugin.getConfig().getString("advanced-security.auto-ban.normal-ban.duration", "1d");
            String banReason = plugin.getConfig().getString("advanced-security.auto-ban.normal-ban.reason", "Control violation");
            plugin.getAdvancedControlManager().autoBanPlayer(hedef, banReason, banDuration);
            plugin.getBannedMap().put(targetUUID, true);
        }

        plugin.getControlStatusMap().remove(targetUUID);
        // Clean up all participants in this session
        plugin.getControlChatMap().values().removeIf(sessionHost -> sessionHost.equals(targetUUID));

        plugin.getAdvancedControlManager().endControlSession(hedef, banned);
        plugin.getLogManager().logControlEnd(staffName, hedef, banned);
        plugin.getDiscordManager().sendControlEnd(staffName, hedef, banned);

        plugin.getControllerMap().remove(targetUUID);
        if (staff != null) {
            staff.sendMessage(plugin.getMessageFileManager().getLangMessage("control-chat-left"));
        }

        if (!banned && plugin.getControlReturnLocation() != null) {
            Scheduler.teleport(hedef, plugin.getControlReturnLocation());
        }

        String finished = banned ? "control-finished-ban" : "control-finished-clean";
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            onlinePlayer.sendMessage(plugin.getMessageFileManager().getLangMessage(finished).replace("%player%", hedef.getName()));
        }

        Bukkit.getPluginManager().callEvent(new ControlEndEvent(hedef, staffId, reason));
    }

    private static String nameOf(UUID playerId) {
        if (playerId == null) return "Console";
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name != null ? name : "Console";
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        } else if (args.length == 3) {
            return getTabCompletions(args[2], "ban");
        }
        return null;
    }
}





