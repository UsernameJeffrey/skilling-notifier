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

    String profileLabel(String profile)
    {
        String key = profile + ".label";
        String existing = data.getProperty(key);
        if (existing != null)
        {
            return existing;
        }
        int next = Integer.parseInt(data.getProperty("nextProfile", "1"));
        String label = "Profile " + next;
        data.setProperty(key, label);
        data.setProperty("nextProfile", Integer.toString(next + 1));
        return label;
    }

    Properties snapshot()
    {
        Properties copy = new Properties();
        copy.putAll(data);
        return copy;
    }
}
