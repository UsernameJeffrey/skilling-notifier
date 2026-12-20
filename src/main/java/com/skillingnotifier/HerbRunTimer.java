package com.skillingnotifier;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.runelite.api.gameval.VarbitID;

/** Standard herb patches in RuneLite's pinned Time Tracking FarmingWorld. */
final class HerbRunTimer
{
    private static final Map<String, String> PATCH_NAMES;
    static final List<String> PATCHES;
    private static final DateTimeFormatter LOCAL_TIME = DateTimeFormatter.ofPattern("dd-MM HH:mm");

    static
    {
        Map<String, String> names = new LinkedHashMap<>();
        names.put(key(10548, VarbitID.FARMING_TRANSMIT_D), "Ardougne");
        names.put(key(11062, VarbitID.FARMING_TRANSMIT_D), "Catherby");
        names.put(key(6192, VarbitID.FARMING_TRANSMIT_D), "Civitas illa Fortis");
        names.put(key(12083, VarbitID.FARMING_TRANSMIT_D), "Falador");
        names.put(key(15148, VarbitID.FARMING_TRANSMIT_B), "Harmony Island");
        names.put(key(6967, VarbitID.FARMING_TRANSMIT_D), "Kourend");
        names.put(key(14391, VarbitID.FARMING_TRANSMIT_D), "Morytania");
        names.put(key(11321, VarbitID.FARMING_TRANSMIT_A), "Troll Stronghold");
        names.put(key(11325, VarbitID.FARMING_TRANSMIT_A), "Weiss");
        names.put(key(4922, VarbitID.FARMING_TRANSMIT_E), "Farming Guild");
        PATCH_NAMES = Collections.unmodifiableMap(names);
        PATCHES = List.copyOf(names.keySet());
    }

    private static String readyText(long readyAt, long now, ZoneId zone)
    {
        return readyAt <= now ? "Estimated ready"
            : "Done at " + LOCAL_TIME.withZone(zone).format(Instant.ofEpochSecond(readyAt)) + " (estimated)";
    }

    private static String key(int region, int varbit)
    {
        return region + "." + varbit;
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
        final List<Observation> observations;
        final List<Observation> planted;
        final long readyAt;

        Run(List<Observation> observations)
        {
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
                result.append(PATCH_NAMES.get(patch.patch)).append(" > ").append(patch.crop);
            }
            return result.toString();
        }

        String status(long now, ZoneId zone)
        {
            if (planted.isEmpty())
            {
                return "Herb run: No healthy planted herbs recorded\n";
            }
            StringBuilder result = new StringBuilder("Herb run: ").append(readyText(readyAt, now, zone)).append('\n');
            for (Observation patch : planted)
            {
                result.append("  ").append(PATCH_NAMES.get(patch.patch)).append(" - ").append(patch.crop)
                    .append(": ").append(readyText(patch.readyAt, now, zone)).append('\n');
            }
            return result.toString();
        }
    }

    private final ContractCatalog catalog;
    private final ContractTimer timer;

    HerbRunTimer(ContractCatalog catalog, ContractTimer timer)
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
            ContractCatalog.State state = catalog.state("HERB", value);
            if (state == null || "DEAD".equals(state.phase) || "EMPTY".equals(state.phase))
            {
                return Optional.of(new Observation(patch, time, 0, 0, -1, null));
            }
            // Harvesting changes the number of lives, not the planting cycle.
            int progress = "HARVESTABLE".equals(state.phase) ? Integer.MAX_VALUE : state.stage;
            Optional<ContractTimer.Prediction> prediction = timer.predict(state.itemId, "HERB", saved, now, precision, offset);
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
        List<Observation> observations = new ArrayList<>();
        for (String patch : PATCHES)
        {
            parse(patch, read.apply(patch), now, precision, offset).ifPresent(observations::add);
        }
        return new Run(observations);
    }
}
