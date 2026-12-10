package org.xorcun.antiescape.commands.subcommands;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.ControlGuiHolder;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.List;
import java.util.stream.Collectors;

public class GuiCommand extends SubCommand {

    public GuiCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "gui";
    }

    @Override
    public String getDescription() {
        return "Open a read-only view of a player's inventory";
    }

    @Override
    public String getSyntax() {
        return "/control gui <player>";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("gui-usage"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("offline-player"));
            return;
        }

        String rawTitle = plugin.getMessageFileManager().getLangMessageNoPrefix("gui-title")
                .replace("%player%", target.getName());
        // Legacy title cap is 32 chars; trim to avoid an IllegalArgumentException on older servers
        if (rawTitle.length() > 32) {
            rawTitle = rawTitle.substring(0, 32);
        }

        Inventory gui = Bukkit.createInventory(new ControlGuiHolder(target.getName()), 54, rawTitle);

        // Slots 0-35: main inventory (hotbar + storage)
        ItemStack[] contents = target.getInventory().getContents();
        for (int i = 0; i < 36 && i < contents.length; i++) {
            gui.setItem(i, contents[i]);
        }

        // Slots 45-48: armor (boots, leggings, chestplate, helmet)
        ItemStack[] armor = target.getInventory().getArmorContents();
        for (int i = 0; i < armor.length; i++) {
            gui.setItem(45 + i, armor[i]);
        }

        // Slot 49: off-hand
        gui.setItem(49, target.getInventory().getItemInOffHand());

        player.openInventory(gui);
        player.sendMessage(plugin.getMessageFileManager().getLangMessage("gui-opened")
                .replace("%player%", target.getName()));
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return null;
    }
}
