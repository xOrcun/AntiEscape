package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.ControlGuiHolder;
import org.xorcun.antiescape.commands.SubCommand;

import java.util.ArrayList;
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

        // Slot 53: client brand and plugin channels
        if (plugin.getClientInfoManager() != null && plugin.getConfig().getBoolean("client-detection.enabled", true)) {
            gui.setItem(53, clientInfoItem(target));
        }

        player.openInventory(gui);
        player.sendMessage(plugin.getMessageFileManager().getLangMessage("gui-opened")
                .replace("%player%", target.getName()));
    }

    private ItemStack clientInfoItem(Player target) {
        String brand = plugin.getClientInfoManager().getBrand(target);
        if (brand == null) brand = msg("client-unknown");
        List<String> channels = plugin.getClientInfoManager().getChannels(target);

        List<String> lore = new ArrayList<>();
        lore.add(msg("gui-client-brand").replace("%brand%", brand));
        lore.add(msg("gui-client-channels").replace("%count%", String.valueOf(channels.size())));
        int shown = Math.min(channels.size(), 12);
        for (int i = 0; i < shown; i++) lore.add("§7- §f" + channels.get(i));
        if (channels.size() > shown) {
            lore.add(msg("gui-client-more").replace("%count%", String.valueOf(channels.size() - shown)));
        }
        lore.add("");
        lore.add(msg("gui-client-note"));

        ItemStack item = new ItemStack(Material.NAME_TAG);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(msg("gui-client-item"));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private String msg(String key) {
        return plugin.getMessageFileManager().getLangMessageNoPrefix(key);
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
