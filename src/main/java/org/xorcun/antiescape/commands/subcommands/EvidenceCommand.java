package org.xorcun.antiescape.commands.subcommands;

import java.util.Locale;
import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.commands.SubCommand;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

public class EvidenceCommand extends SubCommand {

    private final SimpleDateFormat fileFormat = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss");
    private final SimpleDateFormat readFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public EvidenceCommand(AntiEscape plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "evidence";
    }

    @Override
    public String getDescription() {
        return "Save a snapshot of a player's current state as evidence";
    }

    @Override
    public String getSyntax() {
        return "/control evidence <player>";
    }

    @Override
    public String getPermission() {
        return plugin.getConfig().getString("permissions.general", "antiescape.admin");
    }

    @Override
    public void perform(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("evidence-usage"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(plugin.getMessageFileManager().getLangMessage("offline-player"));
            return;
        }

        // Build the snapshot on the main thread (Bukkit state access), then write async
        String snapshot = buildSnapshot(target, player.getName());
        String fileName = target.getName() + "-" + fileFormat.format(new Date()) + ".txt";

        Scheduler.runAsync(() -> {
            File dir = new File(plugin.getDataFolder(), "evidence");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, fileName);
            try (FileWriter writer = new FileWriter(file)) {
                writer.write(snapshot);
            } catch (IOException e) {
                plugin.debug("Evidence write failed: " + e.getMessage());
            }
        });

        player.sendMessage(plugin.getMessageFileManager().getLangMessage("evidence-saved")
                .replace("%player%", target.getName())
                .replace("%file%", "evidence/" + fileName));
    }

    private String buildSnapshot(Player target, String staffName) {
        Location loc = target.getLocation();
        String ip = plugin.getAdvancedSecurityManager().getKnownIp(target.getName());

        StringBuilder sb = new StringBuilder();
        sb.append("=== AntiEscape Evidence ===\n");
        sb.append("Captured by: ").append(staffName).append("\n");
        sb.append("Time: ").append(readFormat.format(new Date())).append("\n");
        sb.append("Player: ").append(target.getName()).append(" (").append(target.getUniqueId()).append(")\n");
        sb.append("IP: ").append(ip != null ? ip : "unknown").append("\n");
        sb.append("World: ").append(loc.getWorld() != null ? loc.getWorld().getName() : "unknown").append("\n");
        sb.append(String.format(Locale.ROOT, "Location: %.2f, %.2f, %.2f%n", loc.getX(), loc.getY(), loc.getZ()));
        sb.append("Gamemode: ").append(target.getGameMode()).append("\n");
        sb.append(String.format(Locale.ROOT, "Health: %.1f / %.1f%n", target.getHealth(), target.getMaxHealth()));
        sb.append("Held item: ").append(describe(target.getInventory().getItemInMainHand())).append("\n");

        if (plugin.getClientInfoManager() != null && plugin.getConfig().getBoolean("client-detection.enabled", true)) {
            String brand = plugin.getClientInfoManager().getBrand(target);
            java.util.List<String> channels = plugin.getClientInfoManager().getChannels(target);
            sb.append("\n--- Client (reported by the client, can be faked) ---\n");
            sb.append("Brand: ").append(brand != null ? brand : "unknown").append("\n");
            sb.append("Channels: ").append(channels.isEmpty() ? "none" : String.join(", ", channels)).append("\n");
        }

        sb.append("\n--- Armor ---\n");
        for (ItemStack armor : target.getInventory().getArmorContents()) {
            if (armor != null && armor.getType().name().equals("AIR") == false) {
                sb.append("  ").append(describe(armor)).append("\n");
            }
        }

        sb.append("\n--- Inventory ---\n");
        ItemStack[] contents = target.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item != null && !item.getType().name().equals("AIR")) {
                sb.append("  [").append(i).append("] ").append(describe(item)).append("\n");
            }
        }

        return sb.toString();
    }

    private String describe(ItemStack item) {
        if (item == null || item.getType().name().equals("AIR")) return "empty";
        return item.getType().name() + " x" + item.getAmount();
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
