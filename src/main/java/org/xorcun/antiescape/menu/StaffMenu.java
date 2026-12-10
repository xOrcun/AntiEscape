package org.xorcun.antiescape.menu;

import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.managers.AdvancedControlManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The staff main menu (/control menu): active controls, reports, flagged, suspicious and all players.
 * Every action runs the normal /control command, so permissions, cooldowns and events still apply.
 */
public class StaffMenu implements Listener {

    enum View { MAIN, CONTROLS, FLAGGED, SUSPICIOUS, PLAYERS }

    private static final int PAGE_SIZE = 45;
    private static final int SLOT_CONTROLS = 10, SLOT_REPORTS = 11, SLOT_FLAGGED = 12,
            SLOT_SUSPICIOUS = 13, SLOT_PLAYERS = 14, SLOT_INFO = 16;
    private static final int SLOT_PREV = 45, SLOT_BACK = 49, SLOT_NEXT = 53;

    private final AntiEscape plugin;

    public StaffMenu(AntiEscape plugin) {
        this.plugin = plugin;
    }

    // ---------------------------------------------------------------- main screen

    public void openMain(Player staff) {
        MenuHolder holder = new MenuHolder(View.MAIN, 0);
        Inventory gui = Bukkit.createInventory(holder, 27, title(msg("menu-title")));
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, " ", Collections.emptyList());
        for (int i = 0; i < 27; i++) gui.setItem(i, filler);

        gui.setItem(SLOT_CONTROLS, item(Material.IRON_BARS, msg("menu-controls"),
                lore("menu-controls-lore", controlledOrFrozen().size())));
        int reports = plugin.getReportManager() == null ? 0 : plugin.getReportManager().getOpenReportCount();
        gui.setItem(SLOT_REPORTS, item(Material.WRITABLE_BOOK, msg("menu-reports"), lore("menu-reports-lore", reports)));
        gui.setItem(SLOT_FLAGGED, item(Material.RED_BANNER, msg("menu-flagged"), lore("menu-flagged-lore", flaggedOnline().size())));
        gui.setItem(SLOT_SUSPICIOUS, item(Material.SPIDER_EYE, msg("menu-suspicious"),
                lore("menu-suspicious-lore", suspiciousOnline().size())));
        gui.setItem(SLOT_PLAYERS, item(Material.PLAYER_HEAD, msg("menu-players"),
                lore("menu-players-lore", Bukkit.getOnlinePlayers().size())));
        gui.setItem(SLOT_INFO, item(Material.BOOK, msg("menu-info"), infoLore()));

        staff.openInventory(gui);
    }

    private List<String> lore(String key, int count) {
        List<String> lore = new ArrayList<>();
        lore.add(msg(key).replace("%count%", String.valueOf(count)));
        lore.add("");
        lore.add(msg("menu-click-open"));
        return lore;
    }

    private List<String> infoLore() {
        List<String> lore = new ArrayList<>();
        lore.add(info("menu-info-version", plugin.getDescription().getVersion()));
        lore.add(info("menu-info-language", plugin.getMessageFileManager().getCurrentLanguage()));
        lore.add(info("menu-info-storage", plugin.getConfig().getString("storage.type", "yaml")));
        List<String> anticheats = plugin.getAntiCheatHookManager() == null
                ? Collections.<String>emptyList() : plugin.getAntiCheatHookManager().getHookedNames();
        lore.add(info("menu-info-anticheat", anticheats.isEmpty() ? msg("menu-info-none") : String.join(", ", anticheats)));
        List<String> bans = plugin.getBanIntegration() == null
                ? Collections.<String>emptyList() : plugin.getBanIntegration().getHookedNames();
        lore.add(info("menu-info-bans", bans.isEmpty() ? msg("menu-info-none") : String.join(", ", bans)));
        lore.add(info("menu-info-discord", plugin.getDiscordManager().isDiscordEnabled() ? msg("menu-info-on") : msg("menu-info-off")));
        return lore;
    }

    private String info(String key, String value) {
        return msg(key).replace("%value%", value);
    }

    // ---------------------------------------------------------------- player lists

    void openList(Player staff, View view, int page) {
        List<Player> players;
        String titleKey;
        switch (view) {
            case CONTROLS: players = controlledOrFrozen(); titleKey = "menu-controls"; break;
            case FLAGGED: players = flaggedOnline(); titleKey = "menu-flagged"; break;
            case SUSPICIOUS: players = suspiciousOnline(); titleKey = "menu-suspicious"; break;
            default: players = allOnline(); titleKey = "menu-players"; break;
        }
        int pages = Math.max(1, (players.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pages - 1));

        MenuHolder holder = new MenuHolder(view, page);
        String title = msg(titleKey) + " " + (page + 1) + "/" + pages;
        Inventory gui = Bukkit.createInventory(holder, 54, title(title));
        int start = page * PAGE_SIZE;
        for (int i = start; i < Math.min(players.size(), start + PAGE_SIZE); i++) {
            Player target = players.get(i);
            gui.setItem(i - start, playerItem(target, view));
            holder.slots.put(i - start, target.getUniqueId());
        }
        if (players.isEmpty()) {
            gui.setItem(22, item(Material.LIME_STAINED_GLASS_PANE, msg("menu-empty"), Collections.emptyList()));
        }
        if (page > 0) gui.setItem(SLOT_PREV, item(Material.ARROW, msg("reports-gui-prev"), Collections.emptyList()));
        gui.setItem(SLOT_BACK, item(Material.BARRIER, msg("menu-back"), Collections.emptyList()));
        if (page < pages - 1) gui.setItem(SLOT_NEXT, item(Material.ARROW, msg("reports-gui-next"), Collections.emptyList()));

        staff.openInventory(gui);
    }

    private ItemStack playerItem(Player target, View view) {
        UUID id = target.getUniqueId();
        List<String> lore = new ArrayList<>();

        // Status lines (shown in every list)
        if (plugin.getControlStatusMap().containsKey(id)) {
            UUID controllerId = plugin.getControllerMap().get(id);
            String controller = controllerId == null ? "?" : nameOf(controllerId);
            AdvancedControlManager.ControlSession session = plugin.getAdvancedControlManager().getControlSession(id);
            String duration = session == null ? "?" : plugin.formatDuration(System.currentTimeMillis() - session.getStartTime());
            lore.add(msg("menu-status-controlled").replace("%staff%", controller).replace("%duration%", duration));
        } else if (plugin.getFrozenMap().containsKey(id)) {
            lore.add(msg("menu-status-frozen"));
        }
        String name = target.getName();
        if (plugin.getAdvancedSecurityManager().isFlagged(name)) {
            String reason = plugin.getAdvancedSecurityManager().getFlagReason(name);
            String by = plugin.getAdvancedSecurityManager().getFlagAdmin(name);
            lore.add(msg("menu-status-flagged").replace("%reason%", reason == null ? "-" : reason)
                    .replace("%staff%", by == null ? "-" : by));
        }
        int suspicious = plugin.getAdvancedSecurityManager().getSuspiciousActivityCount(name);
        int violations = plugin.getAdvancedSecurityManager().getViolationCount(name);
        if (suspicious > 0 || violations > 0 || view == View.SUSPICIOUS) {
            lore.add(msg("menu-status-suspicious").replace("%suspicious%", String.valueOf(suspicious))
                    .replace("%violations%", String.valueOf(violations)));
        }
        if (plugin.getClientInfoManager() != null) {
            String brand = plugin.getClientInfoManager().getBrand(target);
            if (brand != null) lore.add(msg("gui-client-brand").replace("%brand%", brand));
        }

        lore.add("");
        lore.add(plugin.getControlStatusMap().containsKey(id) ? msg("menu-action-join-chat") : msg("menu-action-take"));
        lore.add(msg("menu-action-teleport"));
        lore.add(msg("menu-action-inventory"));
        lore.add(msg("menu-action-evidence"));

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = head.getItemMeta();
        if (meta instanceof SkullMeta) ((SkullMeta) meta).setOwningPlayer(target);
        if (meta != null) {
            meta.setDisplayName(msg("reports-gui-name").replace("%player%", name));
            meta.setLore(lore);
            head.setItemMeta(meta);
        }
        return head;
    }

    private List<Player> controlledOrFrozen() {
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> plugin.getControlStatusMap().containsKey(p.getUniqueId())
                        || plugin.getFrozenMap().containsKey(p.getUniqueId()))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    private List<Player> flaggedOnline() {
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> plugin.getAdvancedSecurityManager().isFlagged(p.getName()))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    private List<Player> suspiciousOnline() {
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> score(p) > 0)
                .sorted(Comparator.comparingInt(this::score).reversed()
                        .thenComparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    private int score(Player player) {
        return plugin.getAdvancedSecurityManager().getSuspiciousActivityCount(player.getName())
                + plugin.getAdvancedSecurityManager().getViolationCount(player.getName());
    }

    private List<Player> allOnline() {
        return Bukkit.getOnlinePlayers().stream()
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------------------- clicks

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        Player staff = (Player) event.getWhoClicked();
        if (!staff.hasPermission(plugin.getConfig().getString("permissions.general", "antiescape.general"))) {
            staff.closeInventory();
            return;
        }
        MenuHolder holder = (MenuHolder) event.getInventory().getHolder();
        int slot = event.getRawSlot();

        if (holder.view == View.MAIN) {
            switch (slot) {
                case SLOT_CONTROLS: openList(staff, View.CONTROLS, 0); break;
                case SLOT_REPORTS: staff.performCommand("control reports"); break;
                case SLOT_FLAGGED: openList(staff, View.FLAGGED, 0); break;
                case SLOT_SUSPICIOUS: openList(staff, View.SUSPICIOUS, 0); break;
                case SLOT_PLAYERS: openList(staff, View.PLAYERS, 0); break;
                default: break;
            }
            return;
        }

        if (slot == SLOT_BACK) {
            openMain(staff);
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (slot == SLOT_PREV && holder.page > 0) {
            openList(staff, holder.view, holder.page - 1);
            return;
        }
        if (slot == SLOT_NEXT && clicked != null && clicked.getType() == Material.ARROW) {
            openList(staff, holder.view, holder.page + 1);
            return;
        }

        UUID targetId = holder.slots.get(slot);
        if (targetId == null) return;
        Player target = Bukkit.getPlayer(targetId);
        if (target == null) {
            staff.sendMessage(plugin.getMessageFileManager().getLangMessage("offline-player"));
            openList(staff, holder.view, holder.page);
            return;
        }
        runAction(staff, target, event.getClick());
    }

    private void runAction(Player staff, Player target, ClickType click) {
        String name = target.getName();
        switch (click) {
            case SHIFT_LEFT:
                staff.performCommand("control gui " + name); // opens its own inventory
                break;
            case SHIFT_RIGHT:
                staff.closeInventory();
                staff.performCommand("control evidence " + name);
                break;
            case RIGHT:
                staff.closeInventory();
                Scheduler.teleport(staff, target.getLocation());
                break;
            case LEFT:
                staff.closeInventory();
                if (plugin.getControlStatusMap().containsKey(target.getUniqueId())) {
                    staff.performCommand("control chat join " + name);
                } else {
                    staff.performCommand("control take " + name);
                }
                break;
            default:
                break;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder) event.setCancelled(true);
    }

    // ---------------------------------------------------------------- helpers

    private static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    // Legacy inventory titles are capped at 32 characters
    private static String title(String text) {
        return text.length() > 32 ? text.substring(0, 32) : text;
    }

    private static String nameOf(UUID id) {
        String name = Bukkit.getOfflinePlayer(id).getName();
        return name == null ? "?" : name;
    }

    private String msg(String key) {
        return plugin.getMessageFileManager().getLangMessageNoPrefix(key);
    }

    static final class MenuHolder implements InventoryHolder {
        final View view;
        final int page;
        final Map<Integer, UUID> slots = new HashMap<>();

        MenuHolder(View view, int page) {
            this.view = view;
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
