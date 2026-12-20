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

    private String deliveryKey(String profile, Channel channel, AlertPhase phase)
    {
        return profile + "." + channel.name() + (phase == AlertPhase.EARLY ? ".early" : "");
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
            for (AlertPhase phase : AlertPhase.values())
            {
                data.remove(deliveryKey(profile, channel, phase));
            }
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
        return delivered(profile, channel, AlertPhase.READY);
    }

    boolean delivered(String profile, Channel channel, AlertPhase phase)
    {
        return Boolean.parseBoolean(data.getProperty(deliveryKey(profile, channel, phase)))
            || (phase == AlertPhase.EARLY && delivered(profile, channel, AlertPhase.READY));
    }

    void markDelivered(String profile, Channel channel)
    {
        markDelivered(profile, channel, AlertPhase.READY);
    }

    void markDelivered(String profile, Channel channel, AlertPhase phase)
    {
        data.setProperty(deliveryKey(profile, channel, phase), "true");
    }

    private String birdReceiptKey(String profile, Channel channel, BirdHouseTimer.House house, AlertPhase phase)
    {
        return profile + ".birdhouse." + channel.name() + "." + house.location
            + (phase == AlertPhase.EARLY ? ".early" : "");
    }

    boolean birdhousesDelivered(String profile, Channel channel, BirdHouseTimer.Run run)
    {
        return birdhousesDelivered(profile, channel, run, AlertPhase.READY);
    }

    boolean birdhousesDelivered(String profile, Channel channel, BirdHouseTimer.Run run, AlertPhase phase)
    {
        return run.seeded.stream().allMatch(house -> house.cycle().equals(data.getProperty(birdReceiptKey(profile, channel, house, phase)))
            || (phase == AlertPhase.EARLY && house.cycle().equals(data.getProperty(birdReceiptKey(profile, channel, house, AlertPhase.READY)))));
    }

    void markBirdhousesDelivered(String profile, Channel channel, BirdHouseTimer.Run run)
    {
        markBirdhousesDelivered(profile, channel, run, AlertPhase.READY);
    }

    void markBirdhousesDelivered(String profile, Channel channel, BirdHouseTimer.Run run, AlertPhase phase)
    {
        for (BirdHouseTimer.House house : run.seeded)
        {
            data.setProperty(birdReceiptKey(profile, channel, house, phase), house.cycle());
        }
    }

    private String farmPrefix(String profile, String patch)
    {
        FarmType type = FarmPatchLocations.PATCHES.get(patch).type;
        // Retain original herb keys so upgrades don't re-notify existing runs.
        return profile + (type == FarmType.HERB ? ".herb" : ".farm." + type.name());
    }

    private String farmStateKey(String profile, String patch)
    {
        return farmPrefix(profile, patch) + ".state." + patch;
    }

    private String farmReceiptKey(String profile, Channel channel, String patch, AlertPhase phase)
    {
        return farmPrefix(profile, patch) + "." + channel.name() + "." + patch + (phase == AlertPhase.EARLY ? ".early" : "");
    }

    // Persist planting identity rather than the observation timestamp: Time Tracking
    // refreshes observations even when a patch has not changed.
    boolean observeHerb(String profile, FarmRunTimer.Observation patch)
    {
        return observeFarm(profile, patch);
    }

    boolean observeFarm(String profile, FarmRunTimer.Observation patch)
    {
        String key = farmStateKey(profile, patch.patch);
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
                for (AlertPhase phase : AlertPhase.values())
                {
                    data.remove(farmReceiptKey(profile, channel, patch.patch, phase));
                }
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

    private String farmCycle(String profile, FarmRunTimer.Observation patch)
    {
        String state = data.getProperty(farmStateKey(profile, patch.patch), "");
        String[] parts = state.split(":", -1);
        return parts.length == 4 ? parts[0] + ":" + parts[2] : null;
    }

    boolean herbsDelivered(String profile, Channel channel, FarmRunTimer.Run run)
    {
        return farmsDelivered(profile, channel, run, AlertPhase.READY);
    }

    boolean farmsDelivered(String profile, Channel channel, FarmRunTimer.Run run, AlertPhase phase)
    {
        return run.planted.stream().allMatch(patch -> {
            String cycle = farmCycle(profile, patch);
            return cycle != null && (cycle.equals(data.getProperty(farmReceiptKey(profile, channel, patch.patch, phase)))
                || (phase == AlertPhase.EARLY && cycle.equals(data.getProperty(farmReceiptKey(profile, channel, patch.patch, AlertPhase.READY)))));
        });
    }

    void markHerbsDelivered(String profile, Channel channel, FarmRunTimer.Run run)
    {
        markFarmsDelivered(profile, channel, run, AlertPhase.READY);
    }

    void markFarmsDelivered(String profile, Channel channel, FarmRunTimer.Run run, AlertPhase phase)
    {
        for (FarmRunTimer.Observation patch : run.planted)
        {
            String cycle = farmCycle(profile, patch);
            if (cycle != null)
            {
                data.setProperty(farmReceiptKey(profile, channel, patch.patch, phase), cycle);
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
