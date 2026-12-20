package com.skillingnotifier;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Standard farming patches in RuneLite's pinned Time Tracking FarmingWorld. */
final class FarmRunTimer
{
    static final List<String> PATCHES = patches(FarmType.HERB);
    private static final DateTimeFormatter LOCAL_TIME = DateTimeFormatter.ofPattern("dd-MM HH:mm");

    static List<String> patches(FarmType type)
    {
        List<String> result = new ArrayList<>();
        FarmPatchLocations.PATCHES.forEach((key, patch) -> {
            if (patch.type == type)
            {
                result.add(key);
            }
        });
        return Collections.unmodifiableList(result);
    }

    private static String readyText(long readyAt, long now, ZoneId zone)
    {
        return readyAt <= now ? "Estimated ready"
            : "Done at " + LOCAL_TIME.withZone(zone).format(Instant.ofEpochSecond(readyAt)) + " (estimated)";
    }

    static final class Observation
    {
        final String patch;
        final long observedAt;
        final int item;
        final int progress;
        final String crop;
        final long readyAt;

        Observation(String patch, long observedAt, int item, int progress, long readyAt, String crop)
        {
            this.patch = patch;
            this.observedAt = observedAt;
            this.item = item;
            this.progress = progress;
            this.readyAt = readyAt;
            this.crop = crop;
        }

        boolean healthy()
        {
            return item > 0 && readyAt >= 0;
        }
    }

    static final class Run
    {
        final FarmType type;
        final List<Observation> observations;
        final List<Observation> planted;
        final long readyAt;

        Run(List<Observation> observations)
        {
            this(FarmType.HERB, observations);
        }

        Run(FarmType type, List<Observation> observations)
        {
            this.type = type;
            this.observations = Collections.unmodifiableList(observations);
            List<Observation> healthy = new ArrayList<>();
            long latest = 0;
            for (Observation observation : observations)
            {
                if (observation.healthy())
                {
                    healthy.add(observation);
                    latest = Math.max(latest, observation.readyAt);
                }
            }
            planted = Collections.unmodifiableList(healthy);
            readyAt = latest;
        }

        boolean ready(long now)
        {
            return !planted.isEmpty() && readyAt <= now;
        }

        String notificationPatches()
        {
            StringBuilder result = new StringBuilder();
            for (Observation patch : planted)
            {
                if (result.length() > 0)
                {
                    result.append('\n');
                }
                result.append(FarmPatchLocations.PATCHES.get(patch.patch).name).append(" (").append(patch.crop).append(')');
            }
            return result.toString();
        }

        String status(long now, ZoneId zone)
        {
            if (planted.isEmpty())
            {
                return type.label + ": No healthy planted " + type.subject + " recorded\n";
            }
            StringBuilder result = new StringBuilder(type.label + ": ").append(readyText(readyAt, now, zone)).append('\n');
            for (Observation patch : planted)
            {
                result.append("  ").append(FarmPatchLocations.PATCHES.get(patch.patch).name).append(" - ").append(patch.crop)
                    .append(": ").append(readyText(patch.readyAt, now, zone)).append('\n');
            }
            return result.toString();
        }
    }

    private final ContractCatalog catalog;
    private final ContractTimer timer;

    FarmRunTimer(ContractCatalog catalog, ContractTimer timer)
    {
        this.catalog = catalog;
        this.timer = timer;
    }

    Optional<Observation> parse(String patch, String saved, long now, Integer precision, Integer offset)
    {
        if (saved == null)
        {
            return Optional.empty();
        }
        String[] parts = saved.split(":", -1);
        if (parts.length != 2)
        {
            return Optional.empty();
        }
        try
        {
            int value = Integer.parseInt(parts[0]);
            long time = Long.parseLong(parts[1]);
            if (value < 0 || value > 255 || time <= 0 || time > now)
            {
                return Optional.empty();
            }
            FarmPatchLocations.Patch location = FarmPatchLocations.PATCHES.get(patch);
            if (location == null)
            {
                return Optional.empty();
            }
            String implementation = location.type.name();
            ContractCatalog.State state = catalog.state(implementation, value);
            if (state == null || "DEAD".equals(state.phase) || "EMPTY".equals(state.phase))
            {
                return Optional.of(new Observation(patch, time, 0, 0, -1, null));
            }
            // Harvesting changes the number of lives, not the planting cycle.
            int progress = "HARVESTABLE".equals(state.phase) ? Integer.MAX_VALUE : state.stage;
            Optional<ContractTimer.Prediction> prediction = timer.predict(state.itemId, implementation, saved, now, precision, offset);
            return Optional.of(new Observation(patch, time, state.itemId, progress,
                prediction.isPresent() ? prediction.get().readyAt : -1, state.name));
        }
        catch (NumberFormatException e)
        {
            return Optional.empty();
        }
    }

    Run run(Function<String, String> read, long now, Integer precision, Integer offset)
    {
        return run(FarmType.HERB, read, now, precision, offset);
    }

    Run run(FarmType type, Function<String, String> read, long now, Integer precision, Integer offset)
    {
        List<Observation> observations = new ArrayList<>();
        for (String patch : patches(type))
        {
            parse(patch, read.apply(patch), now, precision, offset).ifPresent(observations::add);
        }
        return new Run(type, observations);
    }
}
