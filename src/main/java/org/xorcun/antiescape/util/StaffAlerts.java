package org.xorcun.antiescape.util;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;

/** Sends staff an alert line about a player, followed by clickable [Take into control] and [Teleport] buttons. */
public final class StaffAlerts {

    private StaffAlerts() {
    }

    /** Must run on the main thread. {@code line} is already coloured; it is echoed to the console. */
    public static void send(AntiEscape plugin, String line, String playerName, String permission) {
        BaseComponent[] message = new ComponentBuilder("")
                .append(TextComponent.fromLegacyText(line))
                .append("\n", ComponentBuilder.FormatRetention.NONE)
                .append(button(plugin, "anticheat-alert-take", "anticheat-alert-take-hover",
                        "/control take " + playerName, playerName), ComponentBuilder.FormatRetention.NONE)
                .append("  ", ComponentBuilder.FormatRetention.NONE)
                .append(button(plugin, "anticheat-alert-teleport", "anticheat-alert-teleport-hover",
                        "/tp " + playerName, playerName), ComponentBuilder.FormatRetention.NONE)
                .create();

        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission(permission)) staff.spigot().sendMessage(message);
        }
        Bukkit.getConsoleSender().sendMessage(line);
    }

    private static TextComponent button(AntiEscape plugin, String labelKey, String hoverKey, String command, String playerName) {
        String label = plugin.getMessageFileManager().getLangMessageNoPrefix(labelKey).replace("%player%", playerName);
        String hover = plugin.getMessageFileManager().getLangMessageNoPrefix(hoverKey).replace("%player%", playerName);
        TextComponent button = new TextComponent(TextComponent.fromLegacyText(label));
        button.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command));
        button.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(TextComponent.fromLegacyText(hover))));
        return button;
    }
}
