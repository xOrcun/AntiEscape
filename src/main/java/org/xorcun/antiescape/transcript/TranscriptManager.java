package org.xorcun.antiescape.transcript;

import java.util.Locale;
import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.api.event.ControlEndEvent;
import org.xorcun.antiescape.api.event.ControlStartEvent;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Records each control session (chat, questions, transfers, how it ended). When the control
 * ends the transcript is saved to transcripts/ and/or posted to the Discord webhook as a file.
 * Driven by AntiEscape's own ControlStartEvent / ControlEndEvent.
 */
public class TranscriptManager implements Listener {

    private final AntiEscape plugin;
    private final Map<UUID, ControlTranscript> active = new ConcurrentHashMap<>();

    public TranscriptManager(AntiEscape plugin) {
        this.plugin = plugin;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("advanced-control.transcripts.enabled", true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStart(ControlStartEvent event) {
        if (!enabled()) return;
        int maxLines = plugin.getConfig().getInt("advanced-control.transcripts.max-lines", 2000);
        long now = System.currentTimeMillis();
        ControlTranscript transcript = new ControlTranscript(event.getTarget().getName(), now, maxLines);
        transcript.add(now, msg("transcript-started")
                .replace("%target%", event.getTarget().getName())
                .replace("%staff%", event.getStaff().getName()));
        if (plugin.getClientInfoManager() != null && plugin.getConfig().getBoolean("client-detection.enabled", true)) {
            String brand = plugin.getClientInfoManager().getBrand(event.getTarget());
            java.util.List<String> channels = plugin.getClientInfoManager().getChannels(event.getTarget());
            transcript.add(now, msg("transcript-client")
                    .replace("%brand%", brand != null ? brand : msg("client-unknown"))
                    .replace("%channels%", channels.isEmpty() ? "-" : String.join(", ", channels)));
        }
        active.put(event.getTarget().getUniqueId(), transcript);
    }

    /** A control chat message. {@code sessionTarget} is the controlled player's UUID. Thread-safe. */
    public void chat(UUID sessionTarget, String sender, String message) {
        ControlTranscript transcript = active.get(sessionTarget);
        if (transcript != null) transcript.add(System.currentTimeMillis(), sender + ": " + message);
    }

    /** Any other event line (a question, a transfer). Ignored if the player has no transcript. */
    public void note(UUID sessionTarget, String text) {
        ControlTranscript transcript = active.get(sessionTarget);
        if (transcript != null) transcript.add(System.currentTimeMillis(), text);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEnd(ControlEndEvent event) {
        ControlTranscript transcript = active.remove(event.getTarget().getUniqueId());
        if (transcript == null) return;

        long now = System.currentTimeMillis();
        String reason = msg(reasonKey(event.getReason()));
        String duration = plugin.formatDuration(now - transcript.getStartedAt());
        transcript.add(now, msg("transcript-ended").replace("%reason%", reason).replace("%duration%", duration));

        String header = msg("transcript-header").replace("%target%", transcript.getTargetName());
        String text = transcript.render(header);
        String fileName = fileName(transcript);
        String discordMessage = ControlTranscript.clean(msg("transcript-discord-message"))
                .replace("%target%", transcript.getTargetName())
                .replace("%reason%", reason)
                .replace("%duration%", duration);

        boolean toFile = plugin.getConfig().getBoolean("advanced-control.transcripts.save-to-file", true);
        boolean toDiscord = plugin.getConfig().getBoolean("advanced-control.transcripts.send-to-discord", true);
        Scheduler.runAsync(() -> {
            if (toFile) save(fileName, text);
            if (toDiscord) plugin.getDiscordManager().sendFile(discordMessage, fileName, text.getBytes(StandardCharsets.UTF_8));
        });
    }

    /** Saves transcripts of controls still running when the plugin stops (no Discord: we're shutting down). */
    public void shutdown() {
        if (!plugin.getConfig().getBoolean("advanced-control.transcripts.save-to-file", true)) {
            active.clear();
            return;
        }
        long now = System.currentTimeMillis();
        for (ControlTranscript transcript : active.values()) {
            transcript.add(now, msg("transcript-ended")
                    .replace("%reason%", msg("transcript-reason-shutdown"))
                    .replace("%duration%", plugin.formatDuration(now - transcript.getStartedAt())));
            save(fileName(transcript), transcript.render(msg("transcript-header").replace("%target%", transcript.getTargetName())));
        }
        active.clear();
    }

    private void save(String fileName, String text) {
        File dir = new File(plugin.getDataFolder(), "transcripts");
        try {
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("could not create " + dir);
            Files.write(new File(dir, fileName).toPath(), text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save control transcript " + fileName + ": " + e.getMessage());
        }
    }

    private static String fileName(ControlTranscript transcript) {
        String safeName = transcript.getTargetName().replaceAll("[^A-Za-z0-9_]", "_");
        return safeName + "-" + new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date(transcript.getStartedAt())) + ".txt";
    }

    /** Language key for an end reason, e.g. TIME_LIMIT -> "transcript-reason-time-limit". */
    public static String reasonKey(ControlEndEvent.Reason reason) {
        return "transcript-reason-" + reason.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private String msg(String key) {
        return plugin.getMessageFileManager().getLangMessageNoPrefix(key);
    }
}
