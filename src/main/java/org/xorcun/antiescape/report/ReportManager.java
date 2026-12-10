package org.xorcun.antiescape.report;

import java.util.Locale;
import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.api.event.ControlEndEvent;
import org.xorcun.antiescape.api.event.PlayerReportEvent;
import org.xorcun.antiescape.util.StaffAlerts;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Player reports: the /report command, staff alerts, the /control reports queue GUI,
 * auto-closing when a control on the player ends, expiry and storage in data/reports.yml.
 */
public class ReportManager implements Listener, TabExecutor {

    private static final int MAX_REASON_LENGTH = 100;
    private static final int PAGE_SIZE = 45;

    private final AntiEscape plugin;
    private final ReportQueue queue = new ReportQueue();
    private final Map<UUID, Long> lastReport = new HashMap<>();
    private final File file;
    private Scheduler.Task expireTask;

    public ReportManager(AntiEscape plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data/reports.yml");
    }

    public void start() {
        load();
        expire();
        // Check for old reports every 10 minutes
        expireTask = Scheduler.runGlobalTimer(this::expire, 12000L, 12000L);
    }

    public void stop() {
        if (expireTask != null) {
            expireTask.cancel();
            expireTask = null;
        }
        save();
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("reports.enabled", true);
    }

    public synchronized int getOpenReportCount() {
        return queue.size();
    }

    // ---------------------------------------------------------------- /report

    @Override
    public synchronized boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§8[§eAntiEscape§8] §cThis command can only be used by players.");
            return true;
        }
        Player reporter = (Player) sender;
        if (!enabled()) {
            reporter.sendMessage(chat("report-disabled"));
            return true;
        }
        if (args.length < 2) {
            reporter.sendMessage(chat("report-usage").replace("%label%", label));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            reporter.sendMessage(chat("offline-player"));
            return true;
        }
        if (target.equals(reporter)) {
            reporter.sendMessage(chat("report-self"));
            return true;
        }

        String reason = clean(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
        int minLength = plugin.getConfig().getInt("reports.min-reason-length", 3);
        if (reason.length() < minLength) {
            reporter.sendMessage(chat("report-reason-short").replace("%min%", String.valueOf(minLength)));
            return true;
        }

        long now = System.currentTimeMillis();
        boolean staff = reporter.hasPermission(notifyPermission());
        long cooldownMillis = plugin.getConfig().getInt("reports.cooldown", 60) * 1000L;
        Long last = lastReport.get(reporter.getUniqueId());
        if (!staff && last != null && now - last < cooldownMillis) {
            long left = (cooldownMillis - (now - last) + 999) / 1000;
            reporter.sendMessage(chat("report-cooldown").replace("%seconds%", String.valueOf(left)));
            return true;
        }

        ReportQueue.Report existing = queue.get(target.getUniqueId());
        if (existing != null && existing.hasReporter(reporter.getUniqueId())) {
            reporter.sendMessage(chat("report-duplicate").replace("%player%", target.getName()));
            return true;
        }

        PlayerReportEvent event = new PlayerReportEvent(reporter, target, reason);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return true;
        reason = clean(event.getReason());

        queue.add(target.getUniqueId(), target.getName(), reporter.getUniqueId(), reporter.getName(), reason, now);
        lastReport.put(reporter.getUniqueId(), now);
        save();

        int count = queue.get(target.getUniqueId()).getCount();
        reporter.sendMessage(chat("report-sent").replace("%player%", target.getName()));
        String line = chat("report-alert")
                .replace("%reporter%", reporter.getName())
                .replace("%player%", target.getName())
                .replace("%count%", String.valueOf(count))
                .replace("%reason%", reason);
        StaffAlerts.send(plugin, line, target.getName(), notifyPermission());
        plugin.getDiscordManager().sendReport(target.getName(), reporter.getName(), reason, count);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> !name.equals(sender.getName()) && name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    // ---------------------------------------------------------------- queue GUI

    /** Opens the report queue for a staff member, at the given page (0-based). */
    public synchronized void openQueue(Player staff, int page) {
        expire();
        List<ReportQueue.Report> reports = queue.sorted();
        int pages = Math.max(1, (reports.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pages - 1));

        String title = msg("reports-gui-title")
                .replace("%count%", String.valueOf(reports.size()))
                .replace("%page%", String.valueOf(page + 1))
                .replace("%pages%", String.valueOf(pages));
        if (title.length() > 32) title = title.substring(0, 32);

        QueueHolder holder = new QueueHolder(page);
        Inventory gui = Bukkit.createInventory(holder, 54, title);
        long now = System.currentTimeMillis();
        int start = page * PAGE_SIZE;
        for (int i = start; i < Math.min(reports.size(), start + PAGE_SIZE); i++) {
            ReportQueue.Report report = reports.get(i);
            int slot = i - start;
            gui.setItem(slot, reportItem(report, now));
            holder.slots.put(slot, report.targetId);
        }
        if (reports.isEmpty()) {
            gui.setItem(22, named(Material.LIME_STAINED_GLASS_PANE, msg("reports-empty"), Collections.emptyList()));
        }
        if (page > 0) gui.setItem(45, named(Material.ARROW, msg("reports-gui-prev"), Collections.emptyList()));
        if (page < pages - 1) gui.setItem(53, named(Material.ARROW, msg("reports-gui-next"), Collections.emptyList()));

        staff.openInventory(gui);
    }

    private ItemStack reportItem(ReportQueue.Report report, long now) {
        Player online = Bukkit.getPlayer(report.targetId);
        List<String> lore = new ArrayList<>();
        lore.add(msg("reports-gui-count").replace("%count%", String.valueOf(report.getCount())));
        if (online == null) {
            lore.add(msg("reports-gui-offline"));
        } else if (plugin.getControlStatusMap().containsKey(report.targetId)) {
            lore.add(msg("reports-gui-under-control"));
        } else {
            lore.add(msg("reports-gui-online"));
        }
        lore.add(msg("reports-gui-last").replace("%ago%", plugin.formatDuration(now - report.getLastAt())));
        lore.add("");

        List<ReportQueue.Entry> entries = report.getEntries();
        int shown = Math.min(entries.size(), 6);
        for (int i = entries.size() - shown; i < entries.size(); i++) { // newest last
            ReportQueue.Entry entry = entries.get(i);
            lore.add(msg("reports-gui-entry")
                    .replace("%reporter%", entry.reporterName)
                    .replace("%ago%", plugin.formatDuration(now - entry.time))
                    .replace("%reason%", entry.reason));
        }
        int hidden = report.getCount() - shown;
        if (hidden > 0) lore.add(msg("reports-gui-more").replace("%count%", String.valueOf(hidden)));
        lore.add("");
        lore.add(msg("reports-gui-left"));
        lore.add(msg("reports-gui-right"));
        lore.add(msg("reports-gui-shift"));

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = head.getItemMeta();
        if (meta instanceof SkullMeta) {
            ((SkullMeta) meta).setOwningPlayer(Bukkit.getOfflinePlayer(report.targetId));
        }
        if (meta != null) {
            meta.setDisplayName(msg("reports-gui-name").replace("%player%", report.getTargetName()));
            meta.setLore(lore);
            head.setItemMeta(meta);
        }
        return head;
    }

    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public synchronized void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof QueueHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        Player staff = (Player) event.getWhoClicked();
        if (!staff.hasPermission(notifyPermission())) {
            staff.closeInventory();
            return;
        }
        QueueHolder holder = (QueueHolder) event.getInventory().getHolder();
        int slot = event.getRawSlot();
        if (slot == 45 && holder.page > 0) {
            openQueue(staff, holder.page - 1);
            return;
        }
        if (slot == 53 && event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.ARROW) {
            openQueue(staff, holder.page + 1);
            return;
        }

        UUID targetId = holder.slots.get(slot);
        if (targetId == null) return;
        ReportQueue.Report report = queue.get(targetId);
        if (report == null) { // closed meanwhile
            openQueue(staff, holder.page);
            return;
        }

        if (event.isShiftClick()) {
            queue.resolve(targetId);
            save();
            staff.sendMessage(chat("report-resolved").replace("%player%", report.getTargetName()));
            openQueue(staff, holder.page);
            return;
        }

        Player target = Bukkit.getPlayer(targetId);
        if (target == null) {
            staff.sendMessage(chat("offline-player"));
            return;
        }
        staff.closeInventory();
        if (event.isRightClick()) {
            Scheduler.teleport(staff, target.getLocation());
        } else {
            staff.performCommand("control take " + target.getName());
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof QueueHolder) event.setCancelled(true);
    }

    // ---------------------------------------------------------------- automatic closing

    @EventHandler(priority = EventPriority.MONITOR)
    public synchronized void onControlEnd(ControlEndEvent event) {
        if (!plugin.getConfig().getBoolean("reports.auto-resolve-on-control", true)) return;
        if (queue.resolve(event.getTarget().getUniqueId()) != null) {
            plugin.debug("Closed reports on " + event.getTarget().getName() + " after control (" + event.getReason() + ")");
            save();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastReport.remove(event.getPlayer().getUniqueId());
    }

    private synchronized void expire() {
        long maxAge = plugin.getConfig().getInt("reports.expire-hours", 24) * 3600_000L;
        if (queue.expire(System.currentTimeMillis(), maxAge) > 0) save();
    }

    // ---------------------------------------------------------------- storage

    private synchronized void load() {
        queue.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection reports = yaml.getConfigurationSection("reports");
        if (reports == null) return;
        for (String key : reports.getKeys(false)) {
            try {
                ConfigurationSection section = reports.getConfigurationSection(key);
                if (section == null) continue;
                List<ReportQueue.Entry> entries = new ArrayList<>();
                ConfigurationSection entrySection = section.getConfigurationSection("entries");
                if (entrySection != null) {
                    for (String index : entrySection.getKeys(false)) {
                        ConfigurationSection e = entrySection.getConfigurationSection(index);
                        if (e == null) continue;
                        entries.add(new ReportQueue.Entry(UUID.fromString(e.getString("reporter-id")),
                                e.getString("reporter", "?"), e.getString("reason", ""), e.getLong("time")));
                    }
                }
                queue.restore(UUID.fromString(key), section.getString("name", "?"), section.getInt("count"),
                        section.getLong("first"), section.getLong("last"), entries);
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Skipping a broken report in reports.yml (" + key + "): " + e.getMessage());
            }
        }
    }

    private synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (ReportQueue.Report report : queue.sorted()) {
            String path = "reports." + report.targetId;
            yaml.set(path + ".name", report.getTargetName());
            yaml.set(path + ".count", report.getCount());
            yaml.set(path + ".first", report.getFirstAt());
            yaml.set(path + ".last", report.getLastAt());
            int i = 0;
            for (ReportQueue.Entry entry : report.getEntries()) {
                String entryPath = path + ".entries." + (i++);
                yaml.set(entryPath + ".reporter-id", entry.reporterId.toString());
                yaml.set(entryPath + ".reporter", entry.reporterName);
                yaml.set(entryPath + ".reason", entry.reason);
                yaml.set(entryPath + ".time", entry.time);
            }
        }
        try {
            File dir = file.getParentFile();
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("could not create " + dir);
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save reports.yml: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- helpers

    private String notifyPermission() {
        return plugin.getConfig().getString("reports.notify-permission", "antiescape.general");
    }

    private String msg(String key) {
        return plugin.getMessageFileManager().getLangMessageNoPrefix(key);
    }

    private String chat(String key) {
        return plugin.getMessageFileManager().getLangMessage(key);
    }

    // Player-written text: no colour codes, no line breaks, limited length
    static String clean(String reason) {
        if (reason == null) return "";
        String text = reason.replaceAll("(?i)§[0-9A-FK-ORX]", "").replace('\n', ' ').replace('\r', ' ').trim();
        return text.length() > MAX_REASON_LENGTH ? text.substring(0, MAX_REASON_LENGTH) : text;
    }

    /** Marks the report queue inventory and remembers which report is in which slot. */
    static final class QueueHolder implements InventoryHolder {
        final int page;
        final Map<Integer, UUID> slots = new HashMap<>();

        QueueHolder(int page) {
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
