package com.skillingnotifier;

import java.util.List;
import java.util.Optional;
import net.runelite.client.config.RuneScapeProfile;
import net.runelite.client.config.RuneScapeProfileType;

/** Only the current or most recently observed account is eligible for notifications. */
final class TrackedAccount
{
    private volatile String observedKey;

    /** Logout does not clear the last account. Switching to any other save does. */
    synchronized boolean observe(String key)
    {
        if (key == null || key.isEmpty() || key.equals(observedKey))
        {
            return false;
        }
        observedKey = key;
        return true;
    }

    String key(DeliveryLedger ledger)
    {
        String observed = observedKey;
        return observed == null ? ledger.trackedProfile() : observed;
    }

    boolean remember(DeliveryLedger ledger)
    {
        return ledger.rememberProfile(observedKey);
    }

    boolean matches(DeliveryLedger ledger, String profile)
    {
        return profile != null && profile.equals(key(ledger));
    }

    Optional<RuneScapeProfile> standardProfile(DeliveryLedger ledger, List<RuneScapeProfile> profiles)
    {
        String selected = key(ledger);
        if (selected == null)
        {
            return Optional.empty();
        }
        // Metadata lookup only: never choose an arbitrary saved profile or read its timers.
        return profiles.stream().filter(p -> selected.equals(p.getKey()) && p.getType() == RuneScapeProfileType.STANDARD)
            .findFirst();
    }
}
