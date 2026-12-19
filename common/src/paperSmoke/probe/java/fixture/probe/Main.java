package fixture.probe;

import com.destroystokyo.paper.event.player.PlayerAdvancementCriterionGrantEvent;
import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;

import fixture.base.SharedBase;
import fixture.lib.Marker;

import io.papermc.paper.entity.TeleportFlag;
import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.advancement.Advancement;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class Main extends JavaPlugin implements Listener {
    private static final String SCENARIO = "paper-native-probe-v1";
    private static final String ASYNC_WORLD = "paperprobe-api-probe-v2";
    private final Map<String, Integer> steps = new HashMap<>();
    private final boolean bootstrapComplete;
    private volatile boolean disabledObserved;
    private boolean cancelAdvancement;
    private boolean criterionEventObserved;
    private NamespacedKey advancementKey;
    private Advancement advancement;
    private Set<TeleportFlag.Relative> flagsObserved = Set.of();
    private final Map<UUID, Location> cancelledTeleportFrom = new ConcurrentHashMap<>();
    private final Map<UUID, AtomicInteger> crossWorldTeleportCounts = new ConcurrentHashMap<>();
    private final Map<UUID, Location> crossWorldTeleportDestinations = new ConcurrentHashMap<>();
    private BukkitTask repeating;
    private UUID pickupTarget;
    private boolean pickupObservationScheduled;
    private Path report;

    public Main(boolean bootstrapComplete) {
        this.bootstrapComplete = bootstrapComplete;
    }

    @Override
    public void onLoad() {
        report = StartupLog.reportPath();
        getDataFolder().mkdirs();
        StartupLog.record("onLoad");
        emit("lifecycle", "phase", "onLoad");
    }

    @Override
    public void onEnable() {
        if (report == null) report = StartupLog.reportPath();
        getDataFolder().mkdirs();
        StartupLog.record("onEnable");
        emit("lifecycle", "phase", "onEnable");
        emit("lifecycle", "bootstrapComplete", Boolean.toString(bootstrapComplete));
        String minecraftVersion = Bukkit.getMinecraftVersion();
        assertObserved(
                "lifecycle",
                "minecraftVersion=1.20.1",
                minecraftVersion,
                "1.20.1".equals(minecraftVersion));
        boolean mainThread = Bukkit.isPrimaryThread();
        assertObserved(
                "lifecycle",
                "onEnable on primary thread",
                Boolean.toString(mainThread),
                mainThread);
        getServer().getPluginManager().registerEvents(this, this);
        String classpathValues = SharedBase.value() + "," + Marker.value();
        assertObserved(
                "classpath",
                "base and library classes visible",
                classpathValues,
                classpathValues.equals("base-visible,library-visible"));
        observeComponentRoundTrip();
        observeLibraryResolver();
        Bukkit.getAsyncScheduler()
                .runNow(
                        this,
                        task ->
                                assertObserved(
                                        "scheduler",
                                        "async expects worker",
                                        threadKind(),
                                        !Bukkit.isPrimaryThread()));
        Bukkit.getGlobalRegionScheduler()
                .run(
                        this,
                        task ->
                                assertObserved(
                                        "scheduler",
                                        "global expects primary",
                                        threadKind(),
                                        Bukkit.isPrimaryThread()));
        repeating =
                Bukkit.getScheduler()
                        .runTaskTimer(
                                this,
                                new Runnable() {
                                    private Long previous;

                                    @Override
                                    public void run() {
                                        long now = Bukkit.getCurrentTick();
                                        if (previous != null) {
                                            boolean advanced = now > previous;
                                            assertObserved(
                                                    "ticks",
                                                    "counter advances across scheduled ticks",
                                                    Boolean.toString(advanced),
                                                    advanced);
                                            repeating.cancel();
                                        } else {
                                            previous = now;
                                        }
                                    }
                                },
                                1L,
                                20L);
        advancementKey = new NamespacedKey(this, "paperprobe_criterion");
        advancement = Bukkit.getAdvancement(advancementKey);
        if (advancement == null) {
            advancement =
                    Bukkit.getUnsafe()
                            .loadAdvancement(
                                    advancementKey,
                                    "{\"criteria\":{\"probe\":{\"trigger\":\"minecraft:impossible\"},\"second\":{\"trigger\":\"minecraft:impossible\"}}}");
        }
        assertObserved(
                "lifecycle",
                "probe advancement registered",
                Boolean.toString(advancement != null),
                advancement != null);
        emit(
                "manual",
                "command",
                "paperprobe"
                    + " prepare|pickup|criterion|teleport-cancel|teleport|teleport-cross-world|flags|vehicle|chunks|retired|disable;"
                    + " request tab help, then enter /paperpro and press Tab");
    }

    @Override
    public void onDisable() {
        if (repeating != null) repeating.cancel();
        StartupLog.record("onDisable");
        disabledObserved = true;
        emit("disable-check", "observedOnDisable", "true");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        emit("join", "player", player.getName());
        player.getScheduler()
                .run(
                        this,
                        task ->
                                assertObserved(
                                        "scheduler",
                                        "entity expects primary",
                                        threadKind(),
                                        Bukkit.isPrimaryThread()),
                        () -> assertObserved("scheduler", "entityRetired", "true", true));
        Bukkit.getRegionScheduler()
                .run(
                        this,
                        player.getLocation(),
                        task ->
                                assertObserved(
                                        "scheduler",
                                        "region expects primary",
                                        threadKind(),
                                        Bukkit.isPrimaryThread()));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (text.equals("paper-cancel")) {
            event.setCancelled(true);
            assertObserved(
                    "chat-cancel",
                    text,
                    Boolean.toString(event.isCancelled()),
                    event.isCancelled());
        } else if (text.equals("paper-edit")) {
            Player recipient =
                    Bukkit.getOnlinePlayers().stream()
                            .filter(
                                    candidate ->
                                            !candidate
                                                    .getUniqueId()
                                                    .equals(event.getPlayer().getUniqueId()))
                            .findFirst()
                            .orElseThrow(
                                    () ->
                                            new IllegalStateException(
                                                    "paper-edit requires two online players"));
            event.message(Component.text("edited"));
            event.viewers().clear();
            event.viewers().add(recipient);
            emit("chat-edit", "inputSender", event.getPlayer().getName());
            emit("chat-edit", "input", text);
            emit(
                    "chat-edit",
                    "observedMessage",
                    PlainTextComponentSerializer.plainText().serialize(event.message()));
            emit("chat-edit", "observedRecipient", recipient.getName());
            emit("chat-edit", "observedViewerCount", Integer.toString(event.viewers().size()));
            assertObserved(
                    "chat-edit",
                    "recipient=" + recipient.getName(),
                    "message="
                            + PlainTextComponentSerializer.plainText().serialize(event.message())
                            + ";viewerCount="
                            + event.viewers().size()
                            + ";recipientPresent="
                            + event.viewers().contains(recipient),
                    PlainTextComponentSerializer.plainText()
                                    .serialize(event.message())
                                    .equals("edited")
                            && event.viewers().size() == 1
                            && event.viewers().contains(recipient));
        }
        if (text.startsWith("paperprobe ")) {
            event.setCancelled(true);
            String[] parts = text.split(" ", 2);
            String action = parts.length == 2 ? parts[1] : "";
            Bukkit.getGlobalRegionScheduler()
                    .run(this, task -> dispatchManual(event.getPlayer(), action));
        }
        if (text.equals("paperprobe-tab-request")) {
            event.setCancelled(true);
            Player requester = event.getPlayer();
            Bukkit.getGlobalRegionScheduler()
                    .run(
                            this,
                            task -> {
                                requester.sendMessage(
                                        Component.text(
                                                "Enter /paperpro and press Tab; PaperProbe records"
                                                    + " the returned suggestion and tooltip."));
                                emit(
                                        "tab-completion-paperpro",
                                        "input",
                                        "player pressed Tab for buffer paperpro");
                            });
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTabComplete(AsyncTabCompleteEvent event) {
        String buffer = event.getBuffer();
        if (!buffer.equals("paperpro") && !buffer.equals("/paperpro")) return;
        Component tooltip = Component.text("PaperProbe scenario command");
        event.completions().clear();
        event.completions().add(AsyncTabCompleteEvent.Completion.completion("paperprobe", tooltip));
        event.setHandled(true);
        AsyncTabCompleteEvent.Completion observed = event.completions().get(0);
        emit("tab-completion-paperpro", "input", buffer);
        emit("tab-completion-paperpro", "observedReturnedSuggestion", observed.suggestion());
        emit(
                "tab-completion-paperpro",
                "observedReturnedTooltip",
                PlainTextComponentSerializer.plainText().serialize(observed.tooltip()));
        emit("tab-completion-paperpro", "observedHandled", Boolean.toString(event.isHandled()));
        String tooltipText = PlainTextComponentSerializer.plainText().serialize(observed.tooltip());
        assertObserved(
                "tab-completion-paperpro",
                "suggestion=paperprobe;tooltip=PaperProbe scenario command;handled=true",
                "suggestion="
                        + observed.suggestion()
                        + ";tooltip="
                        + tooltipText
                        + ";handled="
                        + event.isHandled(),
                observed.suggestion().equals("paperprobe")
                        && tooltipText.equals("PaperProbe scenario command")
                        && event.isHandled());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAdvancementCriterion(PlayerAdvancementCriterionGrantEvent event) {
        if (!cancelAdvancement
                || advancement == null
                || !event.getAdvancement().equals(advancement)) return;
        event.setCancelled(true);
        criterionEventObserved = true;
        emit("cancel-criterion-grant", "inputCriterion", event.getCriterion());
        assertObserved(
                "cancel-criterion-grant",
                event.getCriterion(),
                Boolean.toString(event.isCancelled()),
                event.isCancelled());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.PLUGIN) {
            Set<TeleportFlag.Relative> observed = Set.copyOf(event.getRelativeTeleportationFlags());
            if (!observed.isEmpty()) {
                flagsObserved = observed;
                emit("legal-relative-flags", "inputTarget", location(event.getTo()));
                emit("legal-relative-flags", "observedRelativeFlags", observed.toString());
            }
        }
        if (event.getPlayer().hasPermission("paperprobe.edit-cross-world")
                && !event.getFrom().getWorld().equals(event.getTo().getWorld())) {
            UUID playerId = event.getPlayer().getUniqueId();
            AtomicInteger count =
                    crossWorldTeleportCounts.computeIfAbsent(
                            playerId, ignored -> new AtomicInteger());
            int observedEvents = count.incrementAndGet();
            Location edited = event.getTo().clone().add(2.0, 0.0, 0.0);
            event.setTo(edited);
            crossWorldTeleportDestinations.put(playerId, edited);
            emit("cross-world-teleport", "eventTarget", location(edited));
            emit("cross-world-teleport", "eventCount", Integer.toString(observedEvents));
        }
        if (event.getPlayer().hasPermission("paperprobe.cancel-teleport")) {
            Location eventFrom = event.getFrom().clone();
            cancelledTeleportFrom.put(event.getPlayer().getUniqueId(), eventFrom);
            emit("cancel-teleport-async", "eventFrom", location(eventFrom));
            event.setCancelled(true);
            emit("cancel-teleport-async", "inputTarget", location(event.getTo()));
            assertObserved(
                    "cancel-teleport-async",
                    "event cancellation",
                    Boolean.toString(event.isCancelled()),
                    event.isCancelled());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPickup(PlayerAttemptPickupItemEvent event) {
        Item item = event.getItem();
        if (!item.getUniqueId().equals(pickupTarget)) return;
        emit(
                "cancel-item-pickup",
                "inputItem",
                item.getItemStack().getType() + ":" + item.getItemStack().getAmount());
        event.setCancelled(true);
        assertObserved(
                "cancel-item-pickup",
                "event cancellation",
                Boolean.toString(event.isCancelled()),
                event.isCancelled());
        if (pickupObservationScheduled) return;
        pickupObservationScheduled = true;
        Bukkit.getScheduler()
                .runTask(
                        this,
                        () -> {
                            boolean retained =
                                    item.isValid()
                                            && item.getItemStack().getType() == Material.DIAMOND
                                            && item.getItemStack().getAmount() == 1;
                            emit(
                                    "cancel-item-pickup",
                                    "observedItemAfter",
                                    item.isValid()
                                            ? item.getItemStack().getType()
                                                    + ":"
                                                    + item.getItemStack().getAmount()
                                            : "consumed");
                            assertObserved(
                                    "cancel-item-pickup",
                                    "diamond remains unconsumed",
                                    Boolean.toString(retained),
                                    retained);
                            pickupTarget = null;
                            pickupObservationScheduled = false;
                        });
    }

    private void dispatchManual(Player player, String action) {
        switch (action) {
            case "pickup" -> {
                Item dropped =
                        player.getWorld()
                                .dropItem(
                                        player.getLocation().clone().add(0, 1, 0),
                                        new ItemStack(Material.DIAMOND));
                pickupTarget = dropped.getUniqueId();
                emit(
                        "cancel-item-pickup",
                        "inputItem",
                        dropped.getItemStack().getType()
                                + ":"
                                + dropped.getItemStack().getAmount());
            }
            case "criterion" -> {
                cancelAdvancement = true;
                criterionEventObserved = false;
                player.getAdvancementProgress(advancement).revokeCriteria("probe");
                Set<String> before =
                        Set.copyOf(player.getAdvancementProgress(advancement).getAwardedCriteria());
                emit("cancel-criterion-grant", "inputCriterion", advancementKey + ":probe");
                emit("cancel-criterion-grant", "inputProgress", before.toString());
                boolean returned =
                        player.getAdvancementProgress(advancement).awardCriteria("probe");
                Set<String> after =
                        Set.copyOf(player.getAdvancementProgress(advancement).getAwardedCriteria());
                boolean unchanged = before.equals(after) && !after.contains("probe");
                boolean incomplete = !player.getAdvancementProgress(advancement).isDone();
                emit("cancel-criterion-grant", "observedAwardReturn", Boolean.toString(returned));
                emit("cancel-criterion-grant", "observedProgress", after.toString());
                emit("cancel-criterion-grant", "observedUnchanged", Boolean.toString(unchanged));
                emit("cancel-criterion-grant", "observedIncomplete", Boolean.toString(incomplete));
                cancelAdvancement = false;
                assertObserved(
                        "cancel-criterion-grant",
                        "criterion=probe;advancement incomplete",
                        "eventObserved="
                                + criterionEventObserved
                                + ";awardReturned="
                                + returned
                                + ";progressUnchanged="
                                + unchanged
                                + ";incomplete="
                                + incomplete,
                        criterionEventObserved && !returned && unchanged && incomplete);
            }
            case "teleport-cancel" -> {
                Location before = player.getLocation().clone();
                Location target = before.clone().add(16, 0, 0);
                var attachment = player.addAttachment(this, "paperprobe.cancel-teleport", true);
                emit("cancel-teleport-async", "inputBefore", location(before));
                emit("cancel-teleport-async", "inputTarget", location(target));
                player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.PLUGIN)
                        .whenComplete(
                                (result, error) ->
                                        runObservationTask(
                                                () -> {
                                                    player.removeAttachment(attachment);
                                                    Location eventFrom =
                                                            cancelledTeleportFrom.remove(
                                                                    player.getUniqueId());
                                                    Location observed = player.getLocation();
                                                    emit(
                                                            "cancel-teleport-async",
                                                            "observedEventFrom",
                                                            location(eventFrom));
                                                    emit(
                                                            "cancel-teleport-async",
                                                            "observedFuture",
                                                            error == null
                                                                    ? String.valueOf(result)
                                                                    : error.getClass().getName());
                                                    emit(
                                                            "cancel-teleport-async",
                                                            "observedLocation",
                                                            location(observed));
                                                    boolean unchanged =
                                                            eventFrom != null
                                                                    && observed.equals(eventFrom);
                                                    assertObserved(
                                                            "cancel-teleport-async",
                                                            "future=false and location unchanged",
                                                            "eventFrom="
                                                                    + location(eventFrom)
                                                                    + ";future="
                                                                    + (error == null
                                                                            ? String.valueOf(result)
                                                                            : error.getClass()
                                                                                    .getName())
                                                                    + ";location="
                                                                    + location(observed),
                                                            error == null
                                                                    && Boolean.FALSE.equals(result)
                                                                    && unchanged);
                                                }));
            }
            case "teleport-cross-world" -> {
                UUID playerId = player.getUniqueId();
                Location before = player.getLocation().clone();
                World primaryWorld = Bukkit.getWorld("world");
                World targetWorld =
                        primaryWorld != null && !primaryWorld.equals(before.getWorld())
                                ? primaryWorld
                                : Bukkit.getWorld(ASYNC_WORLD);
                if (targetWorld == null) {
                    targetWorld = new org.bukkit.WorldCreator(ASYNC_WORLD).createWorld();
                }
                if (targetWorld == null || targetWorld.equals(before.getWorld())) {
                    assertObserved(
                            "cross-world-teleport",
                            "destination world differs from source",
                            "no other safe world available",
                            false);
                    return;
                }
                prepareSafePlatform(targetWorld);
                Location requested = new Location(targetWorld, 0.5, 80.0, 0.5);
                Location expected = requested.clone().add(2.0, 0.0, 0.0);
                AtomicInteger eventCount = new AtomicInteger();
                crossWorldTeleportCounts.put(playerId, eventCount);
                crossWorldTeleportDestinations.remove(playerId);
                var attachment = player.addAttachment(this, "paperprobe.edit-cross-world", true);
                emit("cross-world-teleport", "inputSource", before.getWorld().getName());
                emit("cross-world-teleport", "inputRequestedTarget", location(requested));
                player.teleportAsync(requested, PlayerTeleportEvent.TeleportCause.PLUGIN)
                        .whenComplete(
                                (result, error) ->
                                        runObservationTask(
                                                () -> {
                                                    if (error != null) {
                                                        var stack = new java.io.StringWriter();
                                                        error.printStackTrace(
                                                                new java.io.PrintWriter(stack));
                                                        emit(
                                                                "cross-world-teleport",
                                                                "observedFailureStack",
                                                                stack.toString());
                                                    }
                                                    player.removeAttachment(attachment);
                                                    int observedEvents = eventCount.get();
                                                    Location eventTarget =
                                                            crossWorldTeleportDestinations.remove(
                                                                    playerId);
                                                    crossWorldTeleportCounts.remove(playerId);
                                                    Location observed = player.getLocation();
                                                    boolean targetWasEdited =
                                                            eventTarget != null
                                                                    && eventTarget
                                                                            .getWorld()
                                                                            .equals(
                                                                                    expected
                                                                                            .getWorld())
                                                                    && eventTarget.distanceSquared(
                                                                                    expected)
                                                                            < 0.01;
                                                    boolean atEditedTarget =
                                                            targetWasEdited
                                                                    && observed.getWorld()
                                                                            .equals(
                                                                                    expected
                                                                                            .getWorld())
                                                                    && observed.distanceSquared(
                                                                                    expected)
                                                                            < 0.01;
                                                    assertObserved(
                                                            "cross-world-teleport",
                                                            "one event;edited destination="
                                                                    + location(expected),
                                                            "events="
                                                                    + observedEvents
                                                                    + ";eventTarget="
                                                                    + location(eventTarget)
                                                                    + ";future="
                                                                    + (error == null
                                                                            ? String.valueOf(result)
                                                                            : error.getClass()
                                                                                    .getName())
                                                                    + ";location="
                                                                    + location(observed),
                                                            error == null
                                                                    && Boolean.TRUE.equals(result)
                                                                    && observedEvents == 1
                                                                    && targetWasEdited
                                                                    && atEditedTarget
                                                                    && !observed.getWorld()
                                                                            .equals(
                                                                                    before
                                                                                            .getWorld()));
                                                }));
            }
            case "teleport" -> {
                Location target = player.getLocation().clone().add(2, 0, 0);
                emit("allowed-teleport-async", "inputTarget", location(target));
                player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.PLUGIN)
                        .whenComplete(
                                (result, error) ->
                                        runObservationTask(
                                                () -> {
                                                    Location observed = player.getLocation();
                                                    emit(
                                                            "allowed-teleport-async",
                                                            "observedFuture",
                                                            error == null
                                                                    ? String.valueOf(result)
                                                                    : error.getClass().getName());
                                                    emit(
                                                            "allowed-teleport-async",
                                                            "observedLocation",
                                                            location(observed));
                                                    boolean atTarget =
                                                            error == null
                                                                    && Boolean.TRUE.equals(result)
                                                                    && observed.getWorld()
                                                                            .equals(
                                                                                    target
                                                                                            .getWorld())
                                                                    && observed.distanceSquared(
                                                                                    target)
                                                                            < 0.01;
                                                    assertObserved(
                                                            "allowed-teleport-async",
                                                            "target=" + location(target),
                                                            "future="
                                                                    + (error == null
                                                                            ? String.valueOf(result)
                                                                            : error.getClass()
                                                                                    .getName())
                                                                    + ";location="
                                                                    + location(observed),
                                                            atTarget);
                                                }));
            }
            case "flags" -> {
                Location before = player.getLocation().clone();
                Location target = before.clone();
                target.setX(2.0);
                Location expected = target.clone();
                flagsObserved = Set.of();
                emit("legal-relative-flags", "inputBefore", location(before));
                emit("legal-relative-flags", "inputAbsoluteTarget", location(target));
                emit("legal-relative-flags", "inputExpected", location(expected));
                emit("legal-relative-flags", "inputFlags", "[X]");
                boolean returned =
                        player.teleport(
                                target,
                                PlayerTeleportEvent.TeleportCause.PLUGIN,
                                TeleportFlag.Relative.X);
                Location observed = player.getLocation();
                boolean flagsMatch = flagsObserved.equals(Set.of(TeleportFlag.Relative.X));
                boolean atExpected =
                        observed.getWorld().equals(expected.getWorld())
                                && observed.distanceSquared(expected) < 0.01;
                emit("legal-relative-flags", "observedTeleportReturn", Boolean.toString(returned));
                emit("legal-relative-flags", "observedAppliedFlags", flagsObserved.toString());
                emit("legal-relative-flags", "observedFlagsMatch", Boolean.toString(flagsMatch));
                emit("legal-relative-flags", "observedLocation", location(observed));
                assertObserved(
                        "legal-relative-flags",
                        "clientRelativeFlags=[X];absoluteTarget=" + location(expected),
                        "flags=" + flagsObserved + ";serverLocation=" + location(observed),
                        returned && flagsMatch && atExpected);
            }
            case "vehicle" -> {
                Entity vehicle =
                        player.getWorld()
                                .spawnEntity(
                                        player.getLocation().clone().add(0, 0, 2), EntityType.BOAT);
                vehicle.addPassenger(player);
                boolean before = player.getVehicle() == vehicle;
                Location target = player.getLocation().clone().add(2, 0, 0);
                emit("vehicle-preservation", "inputTarget", location(target));
                emit("vehicle-preservation", "inputFlags", "[RETAIN_VEHICLE]");
                emit("vehicle-preservation", "inputPassengerBefore", Boolean.toString(before));
                boolean returned =
                        player.teleport(
                                target,
                                PlayerTeleportEvent.TeleportCause.PLUGIN,
                                TeleportFlag.EntityState.RETAIN_VEHICLE);
                boolean after = player.getVehicle() == vehicle;
                emit("vehicle-preservation", "observedTeleportReturn", Boolean.toString(returned));
                emit("vehicle-preservation", "observedLocation", location(player.getLocation()));
                emit(
                        "vehicle-preservation",
                        "observedAtTarget",
                        Boolean.toString(
                                player.getLocation().getWorld().equals(target.getWorld())
                                        && player.getLocation().distanceSquared(target) < 0.01));
                emit("vehicle-preservation", "observedPassengerAfter", Boolean.toString(after));
                emit(
                        "vehicle-preservation",
                        "observedVehicleValid",
                        Boolean.toString(vehicle.isValid()));
                assertObserved(
                        "vehicle-preservation",
                        "RETAIN_VEHICLE;target=" + location(target),
                        "returned="
                                + returned
                                + ";passengerAfter="
                                + after
                                + ";vehicleValid="
                                + vehicle.isValid(),
                        before
                                && returned
                                && after
                                && vehicle.isValid()
                                && player.getLocation().getWorld().equals(target.getWorld())
                                && player.getLocation().distanceSquared(target) < 0.01);
                vehicle.remove();
            }
            case "retired" -> {
                Entity retiring =
                        player.getWorld()
                                .spawnEntity(
                                        player.getLocation().clone().add(0, 1, 0),
                                        EntityType.ARMOR_STAND);
                AtomicInteger retiredCallbacks = new AtomicInteger();
                emit("scheduler", "entityRetiredInput", retiring.getUniqueId().toString());
                var scheduled =
                        retiring.getScheduler()
                                .runDelayed(
                                        this,
                                        task ->
                                                assertObserved(
                                                        "scheduler",
                                                        "entity task skipped after retirement",
                                                        "executed",
                                                        false),
                                        () -> {
                                            int count = retiredCallbacks.incrementAndGet();
                                            emit(
                                                    "scheduler",
                                                    "entityRetiredCallback",
                                                    "count=" + count);
                                            assertObserved(
                                                    "scheduler",
                                                    "retired callback count=1",
                                                    Integer.toString(count),
                                                    count == 1);
                                        },
                                        40L);
                assertObserved(
                        "scheduler",
                        "retirement callback scheduled",
                        Boolean.toString(scheduled != null),
                        scheduled != null);
                retiring.remove();
                assertObserved(
                        "scheduler",
                        "entity removal",
                        Boolean.toString(!retiring.isValid()),
                        !retiring.isValid());
                Bukkit.getScheduler()
                        .runTaskLater(
                                this,
                                () -> {
                                    int count = retiredCallbacks.get();
                                    assertObserved(
                                            "scheduler",
                                            "retired callback count remains 1",
                                            Integer.toString(count),
                                            count == 1);
                                },
                                2L);
            }
            case "disable" -> {
                emit(
                        "disable-check",
                        "input",
                        "disable PaperProbe while global and async tasks are pending");
                AtomicInteger callbackCount = new AtomicInteger();
                Bukkit.getScheduler()
                        .runTaskLater(
                                this,
                                () -> {
                                    callbackCount.incrementAndGet();
                                    assertObserved(
                                            "disable-check",
                                            "Bukkit task executed after disable",
                                            "executed",
                                            false);
                                },
                                40L);
                player.getScheduler()
                        .runDelayed(
                                this,
                                task -> {
                                    callbackCount.incrementAndGet();
                                    assertObserved(
                                            "disable-check",
                                            "entity task executed after disable",
                                            "executed",
                                            false);
                                },
                                () -> {
                                    callbackCount.incrementAndGet();
                                    assertObserved(
                                            "disable-check",
                                            "entity retired callback executed after disable",
                                            "executed",
                                            false);
                                },
                                40L);
                Bukkit.getGlobalRegionScheduler()
                        .runDelayed(
                                this,
                                task -> {
                                    callbackCount.incrementAndGet();
                                    assertObserved(
                                            "disable-check",
                                            "global task executed after disable",
                                            "executed",
                                            false);
                                },
                                40L);
                Bukkit.getAsyncScheduler()
                        .runDelayed(
                                this,
                                task -> {
                                    callbackCount.incrementAndGet();
                                    assertObserved(
                                            "disable-check",
                                            "async task executed after disable",
                                            "executed",
                                            false);
                                },
                                5L,
                                TimeUnit.SECONDS);
                java.util.concurrent.CompletableFuture.delayedExecutor(8L, TimeUnit.SECONDS)
                        .execute(
                                () -> {
                                    int callbacks = callbackCount.get();
                                    String observed =
                                            "disabled="
                                                    + disabledObserved
                                                    + ";callbackCount="
                                                    + callbacks;
                                    assertObserved(
                                            "disable-check",
                                            "plugin disabled with zero later scheduler callbacks",
                                            observed,
                                            disabledObserved && callbacks == 0);
                                });
                Bukkit.getGlobalRegionScheduler()
                        .run(this, task -> Bukkit.getPluginManager().disablePlugin(this));
            }
            case "prepare" -> {
                World world = Bukkit.getWorld(ASYNC_WORLD);
                if (world == null) world = new org.bukkit.WorldCreator(ASYNC_WORLD).createWorld();
                if (world == null) {
                    assertObserved("probe-setup", "probe world exists", "creation-failed", false);
                    return;
                }
                prepareSafePlatform(world);
                Location target = new Location(world, 0.5, 80.0, 0.5);
                boolean returned =
                        player.teleport(target, PlayerTeleportEvent.TeleportCause.PLUGIN);
                Location observed = player.getLocation();
                boolean atTarget =
                        observed.getWorld().equals(world)
                                && observed.distanceSquared(target) < 0.01;
                assertObserved(
                        "probe-setup",
                        "player starts at fixed safe location " + location(target),
                        "returned=" + returned + ";location=" + location(observed),
                        returned && atTarget);
            }
            case "chunks" -> probeChunks();
            default ->
                    player.sendMessage(
                            Component.text(
                                    "Use paperprobe"
                                        + " prepare|pickup|criterion|teleport-cancel|teleport|teleport-cross-world|flags|vehicle|chunks|retired|disable;"
                                        + " ask two clients to try paper-cancel and paper-edit"));
        }
    }

    private void prepareSafePlatform(World world) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 4; z++) {
                world.getBlockAt(x, 79, z).setType(org.bukkit.Material.STONE, false);
                world.getBlockAt(x, 80, z).setType(org.bukkit.Material.AIR, false);
                world.getBlockAt(x, 81, z).setType(org.bukkit.Material.AIR, false);
            }
        }
    }

    private void probeChunks() {
        final int chunkX = 12000;
        final int chunkZ = 12000;
        org.bukkit.World world = Bukkit.getWorld(ASYNC_WORLD);
        boolean created = world == null;
        if (created) world = new org.bukkit.WorldCreator(ASYNC_WORLD).createWorld();
        if (world == null) {
            assertObserved(
                    "async-chunks", "world=" + ASYNC_WORLD + " exists", "creation-failed", false);
            return;
        }
        final org.bukkit.World probeWorld = world;
        String input =
                "world="
                        + probeWorld.getName()
                        + " chunk="
                        + chunkX
                        + ","
                        + chunkZ
                        + " created="
                        + created;
        emit("async-chunks", "input", input);
        emit(
                "async-chunks",
                "inputInitiallyGenerated",
                Boolean.toString(probeWorld.isChunkGenerated(chunkX, chunkZ)));

        probeWorld
                .getChunkAtAsync(chunkX, chunkZ, false, false)
                .thenCompose(
                        ordinary -> {
                            boolean absent = ordinary == null;
                            boolean ungenerated = !probeWorld.isChunkGenerated(chunkX, chunkZ);
                            assertObserved(
                                    "async-chunks",
                                    "ordinary generate=false",
                                    Boolean.toString(absent && ungenerated),
                                    absent && ungenerated);
                            return probeWorld.getChunkAtAsync(chunkX, chunkZ, false, true);
                        })
                .thenCompose(
                        urgent -> {
                            boolean absent = urgent == null;
                            boolean ungenerated = !probeWorld.isChunkGenerated(chunkX, chunkZ);
                            assertObserved(
                                    "async-chunks",
                                    "urgent generate=false",
                                    Boolean.toString(absent && ungenerated),
                                    absent && ungenerated);
                            return probeWorld.getChunkAtAsync(chunkX, chunkZ, true, false);
                        })
                .thenCompose(
                        generated -> {
                            boolean sameCoordinates =
                                    generated != null
                                            && generated.getX() == chunkX
                                            && generated.getZ() == chunkZ;
                            boolean mainThread = Bukkit.isPrimaryThread();
                            emit(
                                    "async-chunks",
                                    "observedGeneratedCoordinates",
                                    generated == null
                                            ? "null"
                                            : generated.getX() + "," + generated.getZ());
                            emit(
                                    "async-chunks",
                                    "observedGenerationCallbackOnMain",
                                    Boolean.toString(mainThread));
                            assertObserved(
                                    "async-chunks",
                                    "generated coordinates and primary-thread callback",
                                    "coordinates="
                                            + (generated == null
                                                    ? "null"
                                                    : generated.getX() + "," + generated.getZ())
                                            + ";mainThread="
                                            + mainThread,
                                    sameCoordinates && mainThread);
                            return probeWorld.getChunkAtAsync(chunkX, chunkZ, true, true);
                        })
                .whenComplete(
                        (urgentChunk, error) -> {
                            if (error != null) {
                                assertObserved(
                                        "async-chunks",
                                        "urgent load succeeds",
                                        error.getClass().getName() + ":" + error.getMessage(),
                                        false);
                                return;
                            }
                            boolean urgentCoordinates =
                                    urgentChunk != null
                                            && urgentChunk.getX() == chunkX
                                            && urgentChunk.getZ() == chunkZ;
                            emit(
                                    "async-chunks",
                                    "observedUrgentGeneratedCoordinates",
                                    urgentChunk == null
                                            ? "null"
                                            : urgentChunk.getX() + "," + urgentChunk.getZ());
                            emit(
                                    "async-chunks",
                                    "observedUrgentGenerationCallbackOnMain",
                                    Boolean.toString(Bukkit.isPrimaryThread()));
                            assertObserved(
                                    "async-chunks",
                                    "urgent coordinates and primary-thread callback",
                                    "coordinates="
                                            + (urgentChunk == null
                                                    ? "null"
                                                    : urgentChunk.getX() + "," + urgentChunk.getZ())
                                            + ";mainThread="
                                            + Bukkit.isPrimaryThread(),
                                    urgentCoordinates && Bukkit.isPrimaryThread());
                            probeWorld.save();
                            boolean unloadedImmediately =
                                    probeWorld.unloadChunk(chunkX, chunkZ, true);
                            emit(
                                    "async-chunks",
                                    "observedImmediateUnload",
                                    Boolean.toString(unloadedImmediately));
                            Bukkit.getScheduler()
                                    .runTaskLater(
                                            this,
                                            () -> {
                                                boolean unloaded =
                                                        !probeWorld.isChunkLoaded(chunkX, chunkZ);
                                                assertObserved(
                                                        "async-chunks",
                                                        "generated chunk unloaded",
                                                        Boolean.toString(unloaded),
                                                        unloaded);
                                                probeWorld
                                                        .getChunkAtAsync(
                                                                chunkX, chunkZ, false, false)
                                                        .whenComplete(
                                                                (diskChunk, diskError) -> {
                                                                    boolean readable =
                                                                            diskError == null
                                                                                    && diskChunk
                                                                                            != null
                                                                                    && diskChunk
                                                                                                    .getX()
                                                                                            == chunkX
                                                                                    && diskChunk
                                                                                                    .getZ()
                                                                                            == chunkZ
                                                                                    && probeWorld
                                                                                            .isChunkGenerated(
                                                                                                    chunkX,
                                                                                                    chunkZ);
                                                                    assertObserved(
                                                                            "async-chunks",
                                                                            "generated chunk"
                                                                                + " readable after"
                                                                                + " unload without"
                                                                                + " generation",
                                                                            "readable="
                                                                                    + readable
                                                                                    + ";failure="
                                                                                    + (diskError
                                                                                                    == null
                                                                                            ? "none"
                                                                                            : diskError
                                                                                                            .getClass()
                                                                                                            .getName()
                                                                                                    + ":"
                                                                                                    + diskError
                                                                                                            .getMessage()),
                                                                            readable);
                                                                });
                                            },
                                            20L);
                        });
    }

    private void observeComponentRoundTrip() {
        Component original =
                Component.text("probe-name", NamedTextColor.GOLD)
                        .clickEvent(ClickEvent.runCommand("/paperprobe pickup"))
                        .hoverEvent(HoverEvent.showText(Component.text("probe-hover")));
        Component originalLore =
                Component.text("probe-lore", NamedTextColor.AQUA)
                        .clickEvent(ClickEvent.suggestCommand("paperprobe pickup"))
                        .hoverEvent(HoverEvent.showText(Component.text("lore-hover")));
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(original);
        meta.lore(List.of(originalLore));
        item.setItemMeta(meta);
        ItemMeta roundTrip = item.getItemMeta();
        emit("components", "input", "displayName and lore with style click and hover");
        boolean roundTripMatches =
                original.equals(roundTrip.displayName())
                        && roundTrip.lore() != null
                        && roundTrip.lore().equals(List.of(originalLore));
        assertObserved(
                "components",
                "displayName and lore preserve style click and hover",
                Boolean.toString(roundTripMatches),
                roundTripMatches);
    }

    private void observeLibraryResolver() {
        try (CSVParser parser = CSVFormat.DEFAULT.parse(new StringReader("a,b"))) {
            CSVRecord record = parser.iterator().next();
            emit("plugin-library", "input", "a,b");
            emit("plugin-library", "observedColumns", Integer.toString(record.size()));
            assertObserved(
                    "plugin-library",
                    "CSV columns=2",
                    Integer.toString(record.size()),
                    record.size() == 2);
        } catch (IOException exception) {
            assertObserved(
                    "plugin-library",
                    "MavenLibraryResolver loads commons-csv",
                    exception.getClass().getName() + ":" + exception.getMessage(),
                    false);
        }
    }

    private String threadKind() {
        return Bukkit.isPrimaryThread() ? "primary" : "worker";
    }

    private void runObservationTask(Runnable action) {
        if (Bukkit.isPrimaryThread()) action.run();
        else Bukkit.getScheduler().runTask(this, action);
    }

    private String location(Location location) {
        return location == null
                ? "null"
                : location.getWorld().getName()
                        + ","
                        + location.getX()
                        + ","
                        + location.getY()
                        + ","
                        + location.getZ();
    }

    private void assertObserved(String scenarioId, String input, String observed, boolean passed) {
        emit(scenarioId, input, observed);
        emit(scenarioId, "assertion", Boolean.toString(passed));
        if (!passed) {
            String message =
                    "PAPER_PROBE_ASSERTION_FAILED scenario="
                            + scenarioId
                            + " input="
                            + input
                            + " observed="
                            + observed;
            getLogger().severe(message);
            throw new IllegalStateException(message);
        }
    }

    private void emit(String scenarioId, String input, String observed) {
        synchronized (steps) {
            int step = steps.merge(scenarioId, 1, Integer::sum);
            String json =
                    "{\"scenario\":\""
                            + escape(SCENARIO)
                            + "\",\"step\":\""
                            + step
                            + "\",\"id\":\""
                            + escape(scenarioId)
                            + "\",\"input\":\""
                            + escape(input)
                            + "\",\"observed\":\""
                            + escape(observed)
                            + "\"}"
                            + System.lineSeparator();
            try {
                Files.createDirectories(report.getParent());
                Files.writeString(
                        report,
                        json,
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE,
                        StandardOpenOption.APPEND);
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot write probe observation", exception);
            }
        }
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) escaped.append(String.format("\\u%04x", (int) character));
                    else escaped.append(character);
                }
            }
        }
        return escaped.toString();
    }
}
