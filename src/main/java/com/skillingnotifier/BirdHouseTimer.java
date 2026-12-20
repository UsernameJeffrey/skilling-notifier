package com.skillingnotifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Time Tracking stores each Fossil Island location as varp:observation time. */
final class BirdHouseTimer
{
    static final long DURATION_SECONDS = 50 * 60L;
    private static final int MAX_VARP = 27; // Nine house types, three varp states each.

    static final class House
    {
        final int location;
        final int varp;
        final long observedAt;

        House(int location, int varp, long observedAt)
        {
            this.location = location;
            this.varp = varp;
            this.observedAt = observedAt;
        }

        boolean seeded()
        {
            return varp > 0 && varp % 3 == 0;
        }

        String cycle()
        {
            return varp + ":" + observedAt;
        }
    }

    static final class Run
    {
        final List<House> seeded;
        final long readyAt;

        Run(List<House> seeded, long readyAt)
        {
            this.seeded = Collections.unmodifiableList(seeded);
            this.readyAt = readyAt;
        }

        boolean ready(long now)
        {
            return !seeded.isEmpty() && readyAt <= now;
        }
    }

    static Optional<House> parse(int location, String saved, long now)
    {
        if (saved == null)
        {
            return Optional.empty();
        }
        try
        {
            String[] parts = saved.split(":", -1);
            if (parts.length != 2)
            {
                return Optional.empty();
            }
            int value = Integer.parseInt(parts[0]);
            long time = Long.parseLong(parts[1]);
            if (value < 0 || value > MAX_VARP || time <= 0 || time > now)
            {
                return Optional.empty();
            }
            return Optional.of(new House(location, value, time));
        }
        catch (NumberFormatException e)
        {
            return Optional.empty();
        }
    }

    static Optional<Run> run(String[] records, int[] locations, long now)
    {
        if (records.length != 4 || locations.length != 4)
        {
            return Optional.empty();
        }
        List<House> seeded = new ArrayList<>();
        long latest = 0;
        for (int i = 0; i < records.length; i++)
        {
            Optional<House> parsed = parse(locations[i], records[i], now);
            if (!parsed.isPresent())
            {
                // Do not announce a complete run when part of the tracker is unknown.
                return Optional.empty();
            }
            House house = parsed.get();
            if (house.seeded())
            {
                seeded.add(house);
                latest = Math.max(latest, house.observedAt + DURATION_SECONDS);
            }
        }
        return Optional.of(new Run(seeded, latest));
    }
}
