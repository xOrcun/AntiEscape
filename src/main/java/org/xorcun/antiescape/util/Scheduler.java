package org.xorcun.antiescape.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Runs tasks on Spigot, Paper and Folia. On Folia there is no main thread: work that touches a player
 * runs on that player's region ({@link #runForEntity}), the rest on the global region or async.
 * Folia's API is reached by reflection, so the plugin still builds against the 1.16.5 Spigot API.
 */
public final class Scheduler {

    /** A scheduled task that can be cancelled. */
    public interface Task {
        void cancel();
    }

    private static final Task NONE = () -> { };

    private static Plugin plugin;
    private static boolean folia;
    private static Method teleportAsync; // Paper and Folia; null on Spigot

    // Folia reflection
    private static Object globalScheduler, asyncScheduler;
    private static Method globalRun, globalRunDelayed, globalRunAtFixedRate, globalCancelTasks;
    private static Method asyncRunNow, asyncCancelTasks;
    private static Method entityGetScheduler, entityRun, entityRunDelayed, entityRunAtFixedRate;
    private static Method scheduledTaskCancel;

    private Scheduler() {
    }

    /** Call first thing in onEnable. */
    public static void init(Plugin owner) {
        plugin = owner;
        folia = classExists("io.papermc.paper.threadedregions.RegionizedServer");
        try {
            teleportAsync = Entity.class.getMethod("teleportAsync", Location.class);
        } catch (NoSuchMethodException e) {
            teleportAsync = null;
        }
        if (!folia) return;

        try {
            Class<?> global = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");
            Class<?> async = Class.forName("io.papermc.paper.threadedregions.scheduler.AsyncScheduler");
            Class<?> entity = Class.forName("io.papermc.paper.threadedregions.scheduler.EntityScheduler");
            Class<?> scheduled = Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");

            globalScheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
            asyncScheduler = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);

            globalRun = global.getMethod("run", Plugin.class, Consumer.class);
            globalRunDelayed = global.getMethod("runDelayed", Plugin.class, Consumer.class, long.class);
            globalRunAtFixedRate = global.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);
            globalCancelTasks = global.getMethod("cancelTasks", Plugin.class);
            asyncRunNow = async.getMethod("runNow", Plugin.class, Consumer.class);
            asyncCancelTasks = async.getMethod("cancelTasks", Plugin.class);
            entityGetScheduler = Entity.class.getMethod("getScheduler");
            entityRun = entity.getMethod("run", Plugin.class, Consumer.class, Runnable.class);
            entityRunDelayed = entity.getMethod("runDelayed", Plugin.class, Consumer.class, Runnable.class, long.class);
            entityRunAtFixedRate = entity.getMethod("runAtFixedRate", Plugin.class, Consumer.class, Runnable.class, long.class, long.class);
            scheduledTaskCancel = scheduled.getMethod("cancel");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Folia detected but its scheduler API could not be loaded", e);
        }
    }

    public static boolean isFolia() {
        return folia;
    }

    // ---------------------------------------------------------------- global (main thread on Spigot/Paper)

    public static Task runGlobal(Runnable task) {
        if (!folia) return wrap(Bukkit.getScheduler().runTask(plugin, task));
        return folia(globalRun, globalScheduler, plugin, consumer(task));
    }

    public static Task runGlobalLater(Runnable task, long delayTicks) {
        if (!folia) return wrap(Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks));
        return folia(globalRunDelayed, globalScheduler, plugin, consumer(task), Math.max(1L, delayTicks));
    }

    public static Task runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        if (!folia) return wrap(Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks));
        return folia(globalRunAtFixedRate, globalScheduler, plugin, consumer(task), Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    // ---------------------------------------------------------------- async

    public static Task runAsync(Runnable task) {
        if (!folia) return wrap(Bukkit.getScheduler().runTaskAsynchronously(plugin, task));
        return folia(asyncRunNow, asyncScheduler, plugin, consumer(task));
    }

    // ---------------------------------------------------------------- tied to an entity (its region on Folia)

    /** Runs on the entity's thread. On Folia nothing runs if the entity is gone (e.g. the player left). */
    public static Task runForEntity(Entity entity, Runnable task) {
        if (!folia) return wrap(Bukkit.getScheduler().runTask(plugin, task));
        return folia(entityRun, entityScheduler(entity), plugin, consumer(task), null);
    }

    public static Task runForEntityLater(Entity entity, Runnable task, long delayTicks) {
        if (!folia) return wrap(Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks));
        return folia(entityRunDelayed, entityScheduler(entity), plugin, consumer(task), null, Math.max(1L, delayTicks));
    }

    public static Task runForEntityTimer(Entity entity, Runnable task, long delayTicks, long periodTicks) {
        if (!folia) return wrap(Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks));
        return folia(entityRunAtFixedRate, entityScheduler(entity), plugin, consumer(task), null,
                Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    /**
     * Runs work that changes a player: right away on Spigot/Paper (same as before), on the player's
     * region on Folia, where another region's thread must not touch them.
     */
    public static void onEntity(Entity entity, Runnable task) {
        if (folia) runForEntity(entity, task);
        else task.run();
    }

    /** Runs world-wide work (e.g. console commands): right away on Spigot/Paper, on the global region on Folia. */
    public static void onGlobal(Runnable task) {
        if (folia) runGlobal(task);
        else task.run();
    }

    // ---------------------------------------------------------------- teleport

    /**
     * Teleports an entity. Spigot/Paper: the normal synchronous teleport (call from the main thread).
     * Folia: teleportAsync on the entity's own region, which Folia requires; safe from any thread.
     */
    public static void teleport(Entity entity, Location location) {
        if (folia) {
            runForEntity(entity, () -> teleportAsyncNow(entity, location));
        } else {
            entity.teleport(location);
        }
    }

    private static void teleportAsyncNow(Entity entity, Location location) {
        try {
            teleportAsync.invoke(entity, location);
        } catch (ReflectiveOperationException e) {
            entity.teleport(location);
        }
    }

    /** Cancels everything this plugin scheduled (Bukkit does this itself on disable; Folia's schedulers are cleared here). */
    public static void cancelAll() {
        if (plugin == null) return;
        if (!folia) {
            Bukkit.getScheduler().cancelTasks(plugin);
            return;
        }
        try {
            globalCancelTasks.invoke(globalScheduler, plugin);
            asyncCancelTasks.invoke(asyncScheduler, plugin);
        } catch (ReflectiveOperationException ignored) {
            // shutting down anyway
        }
    }

    // ---------------------------------------------------------------- helpers

    private static Task wrap(BukkitTask task) {
        return task::cancel;
    }

    private static Consumer<Object> consumer(Runnable task) {
        return scheduledTask -> task.run();
    }

    private static Object entityScheduler(Entity entity) {
        try {
            return entityGetScheduler.invoke(entity);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not get the Folia entity scheduler", e);
        }
    }

    private static Task folia(Method method, Object target, Object... args) {
        try {
            Object scheduled = method.invoke(target, args);
            if (scheduled == null) return NONE; // entity already removed
            return () -> {
                try {
                    scheduledTaskCancel.invoke(scheduled);
                } catch (ReflectiveOperationException ignored) {
                    // already finished
                }
            };
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Folia scheduler call failed: " + method.getName(), e);
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
