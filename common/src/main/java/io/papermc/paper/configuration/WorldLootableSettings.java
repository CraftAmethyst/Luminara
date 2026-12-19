package io.papermc.paper.configuration;

import java.time.Duration;
import java.util.Optional;

/** Paper 196 world lootable settings used when its configuration loader is not present. */
public final class WorldLootableSettings {

    public boolean autoReplenish = false;
    public boolean restrictPlayerReloot = true;
    public Optional<Duration> restrictPlayerRelootTime = Optional.empty();
    public boolean resetSeedOnFill = true;
    public int maxRefills = -1;
    public Duration refreshMin = Duration.ofHours(12);
    public Duration refreshMax = Duration.ofDays(2);
}
