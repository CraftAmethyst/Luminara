package org.craftamethyst.luminara.common.mod.server;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import org.bukkit.plugin.Plugin;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PaperEntityTaskTracker {
    private static final ConcurrentHashMap<Plugin, Set<ScheduledTask>> TASKS =
            new ConcurrentHashMap<>();

    private PaperEntityTaskTracker() {}

    public static void track(ScheduledTask task) {
        TASKS.computeIfAbsent(task.getOwningPlugin(), ignored -> ConcurrentHashMap.newKeySet())
                .add(task);
    }

    public static void untrack(ScheduledTask task) {
        Plugin plugin = task.getOwningPlugin();
        Set<ScheduledTask> tasks = TASKS.get(plugin);
        if (tasks != null) tasks.remove(task);
    }

    public static void cancelTasks(Plugin plugin) {
        Set<ScheduledTask> tasks = TASKS.remove(plugin);
        if (tasks == null) return;
        for (ScheduledTask task : tasks) task.cancel();
    }
}
