package com.skillingnotifier;

import java.util.Properties;

/** Persists independent delivery receipts per RuneScape profile and active contract. */
final class DeliveryLedger
{
    enum Channel { DISCORD, TELEGRAM }

    private final Properties data;

    DeliveryLedger(Properties data)
    {
        this.data = data;
    }

    private String itemKey(String profile)
    {
        return profile + ".contract";
    }

    private String deliveryKey(String profile, Channel channel)
    {
        return profile + "." + channel.name();
    }

    boolean observe(String profile, int contract)
    {
        String previous = data.getProperty(itemKey(profile));
        if (contract <= 0 && previous == null)
        {
            return false;
        }
        String next = Integer.toString(contract);
        if (next.equals(previous))
        {
            return false;
        }
        for (Channel channel : Channel.values())
        {
            data.remove(deliveryKey(profile, channel));
        }
        if (contract > 0)
        {
            data.setProperty(itemKey(profile), next);
        }
        else
        {
            data.remove(itemKey(profile));
        }
        return true;
    }

    boolean delivered(String profile, Channel channel)
    {
        return Boolean.parseBoolean(data.getProperty(deliveryKey(profile, channel)));
    }

    void markDelivered(String profile, Channel channel)
    {
        data.setProperty(deliveryKey(profile, channel), "true");
    }

    boolean birdhousesDelivered(String profile, Channel channel, BirdHouseTimer.Run run)
    {
        return run.seeded.stream().allMatch(house -> house.cycle().equals(data.getProperty(
            profile + ".birdhouse." + channel.name() + "." + house.location)));
    }

    void markBirdhousesDelivered(String profile, Channel channel, BirdHouseTimer.Run run)
    {
        for (BirdHouseTimer.House house : run.seeded)
        {
            data.setProperty(profile + ".birdhouse." + channel.name() + "." + house.location,
                house.cycle());
        }
    }

    private String herbStateKey(String profile, String patch)
    {
        return profile + ".herb.state." + patch;
    }

    private String herbReceiptKey(String profile, Channel channel, String patch)
    {
        return profile + ".herb." + channel.name() + "." + patch;
    }

    // Persist planting identity rather than the observation timestamp: Time Tracking
    // refreshes observations even when a patch has not changed.
    boolean observeHerb(String profile, HerbRunTimer.Observation patch)
    {
        String key = herbStateKey(profile, patch.patch);
        String previous = data.getProperty(key);
        String[] parts = previous == null ? new String[0] : previous.split(":", -1);
        long cycle = patch.observedAt;
        boolean newCycle = true;
        if (parts.length == 4)
        {
            try
            {
                long lastSeen = Long.parseLong(parts[3]);
                if (patch.observedAt < lastSeen)
                {
                    return false;
                }
                int previousItem = Integer.parseInt(parts[0]);
                int previousProgress = Integer.parseInt(parts[1]);
                if (patch.item == previousItem && patch.progress >= previousProgress)
                {
                    cycle = Long.parseLong(parts[2]);
                    newCycle = false;
                }
            }
            catch (NumberFormatException ignored)
            {
                // Recover a malformed local record as a new cycle.
            }
        }
        if (newCycle)
        {
            for (Channel channel : Channel.values())
            {
                data.remove(herbReceiptKey(profile, channel, patch.patch));
            }
        }
        String next = patch.item + ":" + patch.progress + ":" + cycle + ":" + patch.observedAt;
        if (next.equals(previous) && !newCycle)
        {
            return false;
        }
        data.setProperty(key, next);
        return true;
    }

    private String herbCycle(String profile, HerbRunTimer.Observation patch)
    {
        String state = data.getProperty(herbStateKey(profile, patch.patch), "");
        String[] parts = state.split(":", -1);
        return parts.length == 4 ? parts[0] + ":" + parts[2] : null;
    }

    boolean herbsDelivered(String profile, Channel channel, HerbRunTimer.Run run)
    {
        return run.planted.stream().allMatch(patch -> {
            String cycle = herbCycle(profile, patch);
            return cycle != null && cycle.equals(data.getProperty(herbReceiptKey(profile, channel, patch.patch)));
        });
    }

    void markHerbsDelivered(String profile, Channel channel, HerbRunTimer.Run run)
    {
        for (HerbRunTimer.Observation patch : run.planted)
        {
            String cycle = herbCycle(profile, patch);
            if (cycle != null)
            {
                data.setProperty(herbReceiptKey(profile, channel, patch.patch), cycle);
            }
        }
    }

    String trackedProfile()
    {
        return data.getProperty("trackedProfile");
    }

    boolean rememberProfile(String key)
    {
        if (key == null || key.isEmpty() || key.equals(trackedProfile()))
        {
            return false;
        }
        data.setProperty("trackedProfile", key);
        return true;
    }

    Properties snapshot()
    {
        Properties copy = new Properties();
        copy.putAll(data);
        return copy;
    }
}
