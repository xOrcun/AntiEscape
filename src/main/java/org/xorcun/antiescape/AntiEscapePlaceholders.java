package org.xorcun.antiescape;

import java.util.Locale;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/**
 * PlaceholderAPI expansion. Only instantiated/registered when PlaceholderAPI is present,
 * so the plugin still works on servers without it.
 *
 * Placeholders:
 *   %antiescape_controlled%       -> Yes/No, is the player currently under control
 *   %antiescape_whitelisted%      -> Yes/No, is the player security-whitelisted
 *   %antiescape_violations%       -> security violation count
 *   %antiescape_suspicious%       -> suspicious activity count
 *   %antiescape_escape_attempts%  -> escape attempts during current control
 */
public class AntiEscapePlaceholders extends PlaceholderExpansion {

    private final AntiEscape plugin;

    public AntiEscapePlaceholders(AntiEscape plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "antiescape";
    }

    @Override
    public String getAuthor() {
        return "xOrcun";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    private String yesNo(String key, String booleanKey) {
        String found = plugin.getMessageFileManager().hasLangMessage(key) ? key : booleanKey;
        return plugin.getMessageFileManager().getLangMessageNoPrefix(found);
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) return "";

        // YAML 1.1 reads the unquoted keys `yes:` / `no:` as true / false, so look those up too
        String yes = yesNo("no-prefix.yes", "no-prefix.true");
        String no = yesNo("no-prefix.no", "no-prefix.false");
        String name = player.getName();

        switch (params.toLowerCase(Locale.ROOT)) {
            case "controlled":
                return plugin.getAdvancedControlManager().isPlayerControlled(player.getUniqueId()) ? yes : no;
            case "whitelisted":
                return (name != null && plugin.getAdvancedSecurityManager().isWhitelisted(name)) ? yes : no;
            case "violations":
                return name == null ? "0" : String.valueOf(plugin.getAdvancedSecurityManager().getViolationCount(name));
            case "suspicious":
                return name == null ? "0" : String.valueOf(plugin.getAdvancedSecurityManager().getSuspiciousActivityCount(name));
            case "open_reports":
                return plugin.getReportManager() == null ? "0" : String.valueOf(plugin.getReportManager().getOpenReportCount());
            case "client": {
                org.bukkit.entity.Player online = player.getPlayer();
                String brand = (online == null || plugin.getClientInfoManager() == null)
                        ? null : plugin.getClientInfoManager().getBrand(online);
                return brand != null ? brand : plugin.getMessageFileManager().getLangMessageNoPrefix("client-unknown");
            }
            case "escape_attempts":
                return String.valueOf(plugin.getAdvancedControlManager().getEscapeAttempts(player.getUniqueId()));
            default:
                return null;
        }
    }
}
